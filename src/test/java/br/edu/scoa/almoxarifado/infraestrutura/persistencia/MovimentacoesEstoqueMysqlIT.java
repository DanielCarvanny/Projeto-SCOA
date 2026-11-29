package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.almoxarifado.aplicacao.*;
import br.edu.scoa.almoxarifado.dominio.*;
import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.dominio.alunos.SituacaoCadastral;
import br.edu.scoa.academico.dominio.identidade.Perfil;
import br.edu.scoa.academico.infraestrutura.identidade.RepositorioIdentidadeMysql;
import br.edu.scoa.academico.infraestrutura.identidade.SenhasPbkdf2;
import br.edu.scoa.academico.infraestrutura.persistencia.MigracoesAcademico;
import br.edu.scoa.academico.infraestrutura.persistencia.MigracoesAplicacao;
import br.edu.scoa.academico.infraestrutura.persistencia.MigracoesIdentidade;
import br.edu.scoa.academico.infraestrutura.persistencia.RepositorioAlunosMysql;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.junit.jupiter.api.*;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class MovimentacoesEstoqueMysqlIT {
    private static ConfiguracaoBanco banco;
    private GestaoEstoque gestao;
    private long produtoId;

    @BeforeAll static void configurar() {
        var env = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(env.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(env.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(env.get("SCOA_TEST_USER"))) throw new IllegalStateException("Exige banco exclusivo de teste");
        banco = ConfiguracaoBanco.doAmbiente(env, "SCOA_TEST_");
        MigracoesAlmoxarifado.configurar(banco).migrate();
    }

    @BeforeEach void preparar() throws Exception {
        try (var c=banco.abrir(); var s=c.createStatement()) {
            assertEquals("scoa_test", c.getCatalog());
            s.executeUpdate("DELETE FROM baixa_bem"); s.executeUpdate("DELETE FROM transferencia_bem"); s.executeUpdate("DELETE FROM bem_patrimonial");
            s.executeUpdate("DELETE FROM devolucao_material"); s.executeUpdate("DELETE FROM retirada_material");
            s.executeUpdate("DELETE FROM movimentacao_estoque"); s.executeUpdate("DELETE FROM produto"); s.executeUpdate("DELETE FROM localizacao");
        }
        var cadastros = new GestaoAlmoxarifado(new RepositorioAlmoxarifadoMysql(banco));
        var local = cadastros.cadastrarLocalizacao("Local", "");
        var produto = cadastros.cadastrarProduto("Item", TipoProduto.MATERIAL_CONSUMO, "UN", null, local.id(), 2, 5);
        produtoId = produto.id();
        gestao = new GestaoEstoque(new IdentidadeParaMovimentacao() {
            public long exigirCoordenadorAtivo(Object sessao) { return 77; }
        }, new RepositorioMovimentacoesEstoqueMysql(banco),
        Clock.tick(Clock.systemUTC(), java.time.Duration.ofNanos(1000)));
    }

    @Test void entradaSaidaIdempotenciaAuditoriaESaldo() throws Exception {
        var entrada=gestao.entrada(new Object(), produtoId, 5, "recebimento", "op-entrada");
        assertEquals(5, entrada.saldoResultante());
        assertEquals(entrada, gestao.entrada(new Object(), produtoId, 5, "recebimento", "op-entrada"));
        var saida=gestao.saida(new Object(), produtoId, 2, "consumo", "op-saida");
        assertEquals(3, saida.saldoResultante());
        assertEquals(AlertaEstoque.NORMAL, gestao.consultarSituacao(produtoId).alerta());
        assertThrows(IllegalStateException.class, () -> gestao.entrada(new Object(), produtoId, 4, "outro", "op-entrada"));
        try (var c=banco.abrir(); var s=c.createStatement(); var r=s.executeQuery("SELECT usuario_autor_id, origem, instante_utc FROM movimentacao_estoque WHERE operacao_id='op-entrada'")) {
            assertTrue(r.next()); assertEquals(77,r.getLong(1)); assertEquals("recebimento",r.getString(2)); assertNotNull(r.getTimestamp(3));
        }
    }

    @Test void duasSaidasConcorrentesNaoGeramSaldoNegativo() throws Exception {
        gestao.entrada(new Object(), produtoId, 5, "recebimento", "conc-entrada");
        var inicio = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->saidaConcorrente(inicio,"conc-saida-a"));
            var b=pool.submit(()->saidaConcorrente(inicio,"conc-saida-b"));
            inicio.countDown();
            int sucesso=(a.get()+b.get());
            assertEquals(1,sucesso);
            assertEquals(1,gestao.consultarSituacao(produtoId).saldo());
            try(var c=banco.abrir();var s=c.createStatement();var r=s.executeQuery("SELECT saldo FROM produto WHERE id="+produtoId)) { r.next(); assertEquals(1,r.getInt(1)); }
            assertEquals(1, scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE produto_id="+produtoId+" AND tipo='SAIDA'"),
                    "A saída vencedora deve manter um único evento no histórico.");
            assertEquals(1, scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE produto_id="+produtoId+" AND operacao_id IN ('conc-saida-a','conc-saida-b')"),
                    "A operação concorrente que confirmou deve possuir um evento auditável.");
            assertEquals(saldoProduto(), saldoPelasMovimentacoes(),
                    "O saldo persistido deve corresponder às entradas e saídas registradas.");
        } finally { pool.shutdownNow(); }
    }

    @Test void identidadeRealRecusaUsuarioComumSemGravarEAuditaCoordenador() throws Exception {
        var raiz = bancoRaizDoTeste();
        String schema = "scoa_qa04_almox_" + UUID.randomUUID().toString().replace("-", "");
        try {
            criarSchema(raiz, schema);
            var integrado = new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/" + schema,
                    raiz.usuario(), raiz.senha());
            MigracoesIdentidade.executar(integrado);
            MigracoesAplicacao.inicializarHistoricoAcademico(integrado);
            MigracoesAcademico.configurar(integrado).migrate();
            MigracoesAlmoxarifado.configurar(integrado).migrate();

            var senhas = new SenhasPbkdf2();
            var repoIdentidade = new RepositorioIdentidadeMysql(integrado, senhas);
            var relogio = Clock.fixed(Instant.parse("2026-11-29T15:45:00Z"), ZoneOffset.UTC);
            var identidade = new ServicoIdentidade(repoIdentidade, senhas, relogio);
            var coordenador = repoIdentidade.inicializar("52998224725", "Coord QA04",
                    "coord.qa04@example.invalid", "coord-qa04", senhas.gerar("CoordTeste123!".toCharArray()));
            Sessao sessaoCoordenador = identidade.entrar("coord-qa04", "CoordTeste123!".toCharArray());
            var pessoaComum = identidade.criarPessoa(sessaoCoordenador, "93541134780", "Comum QA04",
                    "comum.qa04@example.invalid", "");
            new RepositorioAlunosMysql(integrado).cadastrar(pessoaComum.pessoaId(),
                    SituacaoCadastral.ATIVO, coordenador.id());
            identidade.criarConta(sessaoCoordenador, pessoaComum.pessoaId(), "comum-qa04",
                    "PessoaTeste123!".toCharArray(), Perfil.ALUNO);
            Sessao sessaoComum = identidade.entrar("comum-qa04", "PessoaTeste123!".toCharArray());

            IdentidadeParaMovimentacao portaReal = sessao -> {
                var conta = identidade.verificar((Sessao) sessao);
                if (conta.perfil() != Perfil.COORDENADOR)
                    throw new FalhaIdentidade(FalhaIdentidade.Codigo.NAO_AUTORIZADO);
                return conta.id();
            };
            var cadastros = new GestaoAlmoxarifado(new RepositorioAlmoxarifadoMysql(integrado));
            var local = cadastros.cadastrarLocalizacao("Local QA04", "Fixture sintética");
            var produto = cadastros.cadastrarProduto("Material QA04", TipoProduto.MATERIAL_CONSUMO,
                    "UN", null, local.id(), 0, 10);
            var movimentos = new GestaoEstoque(portaReal, new RepositorioMovimentacoesEstoqueMysql(integrado), relogio);

            assertEquals(FalhaIdentidade.Codigo.NAO_AUTORIZADO,
                    assertThrows(FalhaIdentidade.class, () -> movimentos.entrada(sessaoComum,
                            produto.id(), 2, "qa04-negado", "qa04-almox-negada")).codigo());
            assertEquals(0, scalar(integrado, "SELECT saldo FROM produto WHERE id=" + produto.id()));
            assertEquals(0, scalar(integrado, "SELECT COUNT(*) FROM movimentacao_estoque WHERE produto_id=" + produto.id()));

            var movimento = movimentos.entrada(sessaoCoordenador, produto.id(), 2,
                    "qa04-coordenador", "qa04-almox-autorizada");
            assertEquals(coordenador.id(), movimento.usuarioAutorId());
            assertEquals(Instant.parse("2026-11-29T15:45:00Z"), movimento.instanteUtc());
            assertEquals("qa04-almox-autorizada", movimento.operacaoId());
            assertEquals(2, scalar(integrado, "SELECT saldo FROM produto WHERE id=" + produto.id()));
            assertEquals(1, scalar(integrado, "SELECT COUNT(*) FROM movimentacao_estoque WHERE produto_id=" + produto.id()));
            assertEquals(1, scalar(integrado, "SELECT COUNT(*) FROM movimentacao_estoque WHERE produto_id=" + produto.id()
                    + " AND usuario_autor_id=" + coordenador.id() + " AND origem='qa04-coordenador'"
                    + " AND operacao_id='qa04-almox-autorizada' AND instante_utc='2026-11-29 15:45:00.000000'"));
        } finally { removerSchema(raiz, schema); }
    }

    private int saldoProduto() throws Exception {
        return scalar("SELECT saldo FROM produto WHERE id="+produtoId);
    }

    private int saldoPelasMovimentacoes() throws Exception {
        return scalar("SELECT COALESCE(SUM(CASE WHEN tipo='ENTRADA' THEN quantidade ELSE -quantidade END),0) " +
                "FROM movimentacao_estoque WHERE produto_id="+produtoId);
    }

    private int scalar(String sql) throws Exception {
        try(var c=banco.abrir();var s=c.createStatement();var r=s.executeQuery(sql)) {
            assertTrue(r.next());
            return r.getInt(1);
        }
    }

    private static int scalar(ConfiguracaoBanco bancoConsulta, String sql) throws Exception {
        try (var c=bancoConsulta.abrir(); var s=c.createStatement(); var r=s.executeQuery(sql)) {
            assertTrue(r.next()); return r.getInt(1);
        }
    }

    private static ConfiguracaoBanco bancoRaizDoTeste() {
        String senha = System.getenv("SCOA_TEST_ROOT_PASSWORD");
        if (senha == null || senha.isBlank()) throw new IllegalStateException("SCOA_TEST_ROOT_PASSWORD é necessária para schema isolado.");
        return new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/", "root", senha);
    }
    private static void criarSchema(ConfiguracaoBanco raiz, String schema) throws Exception {
        try (var c=raiz.abrir(); var s=c.createStatement()) {
            s.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
    }
    private static void removerSchema(ConfiguracaoBanco raiz, String schema) throws Exception {
        try (var c=raiz.abrir(); var s=c.createStatement()) { s.execute("DROP DATABASE IF EXISTS `" + schema + "`"); }
    }

    private int saidaConcorrente(CountDownLatch inicio,String operacao) {
        try { inicio.await(); gestao.saida(new Object(),produtoId,4,"consumo",operacao); return 1; }
        catch (IllegalStateException e) { return 0; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); }
    }
}
