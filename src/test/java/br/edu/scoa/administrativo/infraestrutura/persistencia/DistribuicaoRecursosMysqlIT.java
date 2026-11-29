package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.GestaoAdministrativa;
import br.edu.scoa.administrativo.aplicacao.GestaoDistribuicaoRecursos;
import br.edu.scoa.administrativo.aplicacao.IdentidadeParaAdministrativo;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.LimiteRecurso;
import br.edu.scoa.administrativo.infraestrutura.persistencia.MigracoesAdministrativo;
import br.edu.scoa.administrativo.infraestrutura.persistencia.RepositorioAdministrativoMysql;
import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.apresentacao.AdaptadorIdentidadeParaAdministrativo;
import br.edu.scoa.academico.dominio.alunos.SituacaoCadastral;
import br.edu.scoa.academico.dominio.identidade.Perfil;
import br.edu.scoa.academico.infraestrutura.identidade.RepositorioIdentidadeMysql;
import br.edu.scoa.academico.infraestrutura.identidade.SenhasPbkdf2;
import br.edu.scoa.academico.infraestrutura.persistencia.MigracoesAcademico;
import br.edu.scoa.academico.infraestrutura.persistencia.MigracoesAplicacao;
import br.edu.scoa.academico.infraestrutura.persistencia.MigracoesIdentidade;
import br.edu.scoa.academico.infraestrutura.persistencia.RepositorioAlunosMysql;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class DistribuicaoRecursosMysqlIT {
    private static final Object SESSAO = new Object();
    private static final Instant AGORA = Instant.parse("2026-11-28T18:30:00Z");
    private static ConfiguracaoBanco banco;
    private GestaoAdministrativa cadastros;
    private RepositorioAdministrativoMysql catalogos;
    private GestaoDistribuicaoRecursos gestao;
    private long recursoId;
    private long centroOrigemId;
    private long centroDestinoId;

    @BeforeAll
    static void migrarBancoDescartavel() {
        var ambiente = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(ambiente.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(ambiente.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(ambiente.get("SCOA_TEST_USER"))) {
            throw new IllegalStateException("Exige banco descartável scoa_test.");
        }
        banco = ConfiguracaoBanco.doAmbiente(ambiente, "SCOA_TEST_");
        MigracoesAdministrativo.configurar(banco).migrate();
    }

    @BeforeEach
    void preparar() throws Exception {
        try (var c = banco.abrir(); var q = c.createStatement()) {
            assertEquals("scoa_test", c.getCatalog());
            q.executeUpdate("DELETE FROM operacao_distribuicao");
            q.executeUpdate("DELETE FROM distribuicao_recurso");
            q.executeUpdate("DELETE FROM limite_recurso");
            q.executeUpdate("DELETE FROM operacao_folha");
            q.executeUpdate("DELETE FROM resultado_folha_rubrica");
            q.executeUpdate("DELETE FROM resultado_folha_funcionario");
            q.executeUpdate("DELETE FROM calculo_folha");
            q.executeUpdate("DELETE FROM parametro_remuneratorio");
            q.executeUpdate("DELETE FROM rubrica_remuneratoria");
            q.executeUpdate("DELETE FROM competencia_folha");
            q.executeUpdate("DELETE FROM funcionario");
            q.executeUpdate("DELETE FROM centro_custo");
            q.executeUpdate("DELETE FROM recurso");
            q.executeUpdate("DELETE FROM setor");
        }
        var identidade = new IdentidadeFalsa(true);
        catalogos = new RepositorioAdministrativoMysql(banco);
        cadastros = new GestaoAdministrativa(identidade, catalogos);
        var setor = cadastros.cadastrarSetor(SESSAO, codigo("S"), "Setor de distribuição", "Teste ADM-02.");
        var origem = cadastros.cadastrarCentroCusto(SESSAO, codigo("O"), "Origem", setor.id());
        var destino = cadastros.cadastrarCentroCusto(SESSAO, codigo("D"), "Destino", setor.id());
        var recurso = cadastros.cadastrarRecurso(SESSAO, codigo("R"), "Projetor", "Audiovisual");
        recursoId = recurso.id(); centroOrigemId = origem.id(); centroDestinoId = destino.id();
        gestao = new GestaoDistribuicaoRecursos(identidade, new RepositorioDistribuicaoRecursosMysql(banco),
                Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    void instalaV003EmBancoLimpoEAtualizaBancoExistenteEmV002() throws Exception {
        assertTrue(aplicada("002"));
        assertTrue(aplicada("003"));
        assertTrue(MigracoesAdministrativo.configurar(banco).info().applied().length >= 3);
        assertEquals(1, scalar("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='limite_recurso'"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='distribuicao_recurso'"));

        var raiz = bancoDeRaizDoTeste();
        String schema = "scoa_adm02_" + UUID.randomUUID().toString().replace("-", "");
        try {
            criarSchema(raiz, schema);
            ConfiguracaoBanco isolado = new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/" + schema,
                    raiz.usuario(), raiz.senha());
            MigracoesAdministrativo.configurar(isolado).migrate();
            assertTrue(MigracoesAdministrativo.configurar(isolado).info().applied().length >= 3,
                    "Instalação limpa deve aplicar V001, V002 e V003.");
        } finally {
            removerSchema(raiz, schema);
        }

        String schemaUpgrade = "scoa_adm02_up_" + UUID.randomUUID().toString().replace("-", "");
        try {
            criarSchema(raiz, schemaUpgrade);
            ConfiguracaoBanco isolado = new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/" + schemaUpgrade,
                    raiz.usuario(), raiz.senha());
            Flyway.configure().dataSource(isolado.url(), isolado.usuario(), isolado.senha())
                    .locations("classpath:db/administrativo").table("flyway_administrativo_schema_history")
                    .baselineVersion("0").baselineOnMigrate(true).cleanDisabled(true)
                    .target(MigrationVersion.fromVersion("2")).load().migrate();
            assertEquals(2, MigracoesAdministrativo.configurar(isolado).info().applied().length);
            assertEquals(0, contarTabela(isolado, "distribuicao_recurso"));
            MigracoesAdministrativo.configurar(isolado).migrate();
            assertTrue(MigracoesAdministrativo.configurar(isolado).info().applied().length >= 4);
            MigracoesAdministrativo.configurar(isolado).migrate();
            assertTrue(MigracoesAdministrativo.configurar(isolado).info().applied().length >= 4,
                    "Reexecução da migração deve ser idempotente.");
        } finally {
            removerSchema(raiz, schemaUpgrade);
        }

        assertEquals(0, scalar("SELECT COUNT(*) FROM information_schema.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('limite_recurso','distribuicao_recurso','operacao_distribuicao') " +
                "AND REFERENCED_TABLE_NAME IN ('pessoa','conta','sessao','usuario')"));
    }

    @Test
    void fluxoSolicitarAprovarExecutarAuditaTodasAsEtapasSemExecutarNaAprovacao() throws Exception {
        gestao.definirLimite(SESSAO, recursoId, 6, "limite-fluxo");
        var solicitada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 4, "sol-fluxo");
        assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, solicitada.estado());
        var aprovada = gestao.aprovar(SESSAO, solicitada.id(), "Aprovada para demonstração", "apv-fluxo");
        assertEquals(EstadoDistribuicaoRecurso.APROVADA, aprovada.estado());
        assertEquals(0, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id() + " AND acao='EXECUCAO'"));
        var executada = gestao.executar(SESSAO, solicitada.id(), "exe-fluxo");

        assertEquals(EstadoDistribuicaoRecurso.EXECUTADA, executada.estado());
        assertEquals(centroOrigemId, executada.centroOrigemId());
        assertEquals(centroDestinoId, executada.centroDestinoId());
        assertEquals(4, executada.quantidade());
        assertEquals(770, executada.solicitanteId());
        assertEquals(770, executada.decisorId());
        assertEquals(770, executada.executorId());
        assertEquals(AGORA, executada.instanteSolicitacaoUtc());
        assertEquals(AGORA, executada.instanteDecisaoUtc());
        assertEquals(AGORA, executada.instanteExecucaoUtc());
        assertEquals(3, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id()));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE estado='EXECUTADA'"));
    }

    @Test
    void recusaEImutavelEExecucaoAntesDeAprovacaoOuAposRecusaFalha() throws Exception {
        gestao.definirLimite(SESSAO, recursoId, 3, "limite-recusa");
        var solicitada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 2, "sol-recusa");
        var recusada = gestao.recusar(SESSAO, solicitada.id(), "Prioridade institucional diferente", "rec-recusa");
        assertEquals(EstadoDistribuicaoRecurso.RECUSADA, recusada.estado());
        assertEquals("Prioridade institucional diferente", recusada.justificativaDecisao());
        assertThrows(IllegalStateException.class, () -> gestao.executar(SESSAO, solicitada.id(), "exec-antes-aprovacao"));
        assertThrows(IllegalStateException.class, () -> gestao.aprovar(SESSAO, solicitada.id(), "", "apv-depois-recusa"));
        assertEquals(0, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE acao='EXECUCAO'"));
    }

    @Test
    void idempotenciaRetornaResultadoEConflitoNaoDuplicaOperacoes() throws Exception {
        var limite = gestao.definirLimite(SESSAO, recursoId, 5, "limite-idem");
        assertEquals(limite, gestao.definirLimite(SESSAO, recursoId, 5, "limite-idem"));
        assertThrows(IllegalStateException.class, () -> gestao.definirLimite(SESSAO, recursoId, 4, "limite-idem"));

        var criada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 3, "sol-idem");
        assertEquals(criada, gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 3, "sol-idem"));
        assertThrows(IllegalStateException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 2, "sol-idem"));
        var aprovada = gestao.aprovar(SESSAO, criada.id(), "Ok", "apv-idem");
        assertEquals(aprovada, gestao.aprovar(SESSAO, criada.id(), "Ok", "apv-idem"));
        assertThrows(IllegalStateException.class, () -> gestao.recusar(SESSAO, criada.id(), "Não", "apv-idem"));
        var executada = gestao.executar(SESSAO, criada.id(), "exec-idem");
        assertEquals(executada, gestao.executar(SESSAO, criada.id(), "exec-idem"));
        assertThrows(IllegalStateException.class, () -> gestao.executar(SESSAO, criada.id(), "limite-idem"));
        assertEquals(4, scalar("SELECT COUNT(*) FROM operacao_distribuicao"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso"));
    }

    @Test
    void solicitacoesConcorrentesComMesmoOperacaoIdRetornamRegistroVencedor() throws Exception {
        gestao.definirLimite(SESSAO, recursoId, 5, "limite-solicitacao-concorrente");
        var barreira = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var primeira = pool.submit(() -> solicitarAposBarreira(barreira, 3, "sol-concorrente-idem"));
            var segunda = pool.submit(() -> solicitarAposBarreira(barreira, 3, "sol-concorrente-idem"));
            barreira.countDown();
            assertEquals(primeira.get(), segunda.get());
        } finally { pool.shutdownNow(); }
        assertEquals(1, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='sol-concorrente-idem'"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE operacao_solicitacao_id='sol-concorrente-idem'"));
    }

    @Test
    void decisoesConcorrentesComMesmoOperacaoIdRetornamResultadoAposCommit() throws Exception {
        gestao.definirLimite(SESSAO, recursoId, 5, "limite-decisao-concorrente");
        var solicitada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 2, "sol-decisao-concorrente");
        var barreira = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var primeira = pool.submit(() -> aprovarAposBarreira(barreira, solicitada.id(), "apv-concorrente-idem"));
            var segunda = pool.submit(() -> aprovarAposBarreira(barreira, solicitada.id(), "apv-concorrente-idem"));
            barreira.countDown();
            assertEquals(primeira.get(), segunda.get());
            assertEquals(EstadoDistribuicaoRecurso.APROVADA, primeira.get().estado());
        } finally { pool.shutdownNow(); }
        assertEquals(1, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='apv-concorrente-idem'"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE id=" + solicitada.id() + " AND estado='APROVADA'"));
    }

    @Test
    void operacaoIdReutilizadoEntreAcoesConflitaSemDuplicarRegistro() throws Exception {
        gestao.definirLimite(SESSAO, recursoId, 5, "operacao-cruzada");
        assertThrows(IllegalStateException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 1, "operacao-cruzada"));

        var solicitada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 2, "sol-cruzada");
        assertThrows(IllegalStateException.class,
                () -> gestao.aprovar(SESSAO, solicitada.id(), "Aprovada", "sol-cruzada"));
        var aprovada = gestao.aprovar(SESSAO, solicitada.id(), "Aprovada", "apv-cruzada");
        assertEquals(EstadoDistribuicaoRecurso.APROVADA, aprovada.estado());
        assertThrows(IllegalStateException.class,
                () -> gestao.executar(SESSAO, solicitada.id(), "sol-cruzada"));

        assertEquals(1, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='operacao-cruzada'"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='sol-cruzada'"));
        assertEquals(0, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='sol-cruzada' AND acao<>'SOLICITACAO'"));
        assertEquals(EstadoDistribuicaoRecurso.APROVADA, gestao.consultar(SESSAO, solicitada.id()).estado());
    }

    @Test
    void validaLimiteRecursoCentrosAtivosEOrigemDestinoDistintos() {
        assertThrows(IllegalArgumentException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 1, "sem-limite"));
        gestao.definirLimite(SESSAO, recursoId, 2, "limite-validacao");
        assertThrows(IllegalArgumentException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 3, "acima-limite"));
        assertThrows(IllegalArgumentException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroOrigemId, 1, "centros-iguais"));
        cadastros.alterarAtivoCentroCusto(SESSAO, centroDestinoId, false);
        assertThrows(IllegalArgumentException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 1, "centro-inativo"));
        cadastros.alterarAtivoRecurso(SESSAO, recursoId, false);
        assertThrows(IllegalArgumentException.class,
                () -> gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 1, "recurso-inativo"));
    }

    @Test
    void somenteCoordenadorAtivoDefineLimiteDecideExecutaEConsultaSemGravarAcoesNegadas() throws SQLException {
        var semCoordenacao = new GestaoDistribuicaoRecursos(new IdentidadeFalsa(false),
                new RepositorioDistribuicaoRecursosMysql(banco), Clock.fixed(AGORA, ZoneOffset.UTC));
        assertThrows(SecurityException.class,
                () -> semCoordenacao.definirLimite(SESSAO, recursoId, 4, "limite-negado-qa03"));
        assertThrows(SecurityException.class,
                () -> semCoordenacao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 1, "sol-negada-qa03"));
        assertEquals(0, scalar("SELECT COUNT(*) FROM limite_recurso WHERE recurso_id=" + recursoId));
        assertEquals(0, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id IN ('limite-negado-qa03','sol-negada-qa03')"));

        gestao.definirLimite(SESSAO, recursoId, 4, "limite-autorizado-qa03");
        var solicitada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 2, "sol-autorizada-qa03");
        assertThrows(SecurityException.class,
                () -> semCoordenacao.aprovar(SESSAO, solicitada.id(), "Aprovação negada", "aprovacao-negada-qa03"));
        assertThrows(SecurityException.class,
                () -> semCoordenacao.recusar(SESSAO, solicitada.id(), "Recusa negada", "recusa-negada-qa03"));
        assertThrows(SecurityException.class,
                () -> semCoordenacao.executar(SESSAO, solicitada.id(), "execucao-negada-qa03"));
        assertThrows(SecurityException.class,
                () -> semCoordenacao.consultar(SESSAO, solicitada.id()));

        assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, gestao.consultar(SESSAO, solicitada.id()).estado());
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE id=" + solicitada.id()));
        assertEquals(2, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id IN ('limite-autorizado-qa03','sol-autorizada-qa03')"));
        assertEquals(0, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id() + " AND acao IN ('APROVACAO','RECUSA','EXECUCAO')"));

        var aprovada = gestao.aprovar(SESSAO, solicitada.id(), "Aprovada por coordenador", "aprovacao-autorizada-qa03");
        var executada = gestao.executar(SESSAO, solicitada.id(), "execucao-autorizada-qa03");
        assertEquals(EstadoDistribuicaoRecurso.APROVADA, aprovada.estado());
        assertEquals(EstadoDistribuicaoRecurso.EXECUTADA, executada.estado());
        assertEquals(3, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id()));
    }

    @Test
    void identidadeRealAutorizaSomenteCoordenadorNaDistribuicaoMySql() throws Exception {
        var raiz = bancoDeRaizDoTeste();
        String schema = "scoa_qa03_auth_" + UUID.randomUUID().toString().replace("-", "");
        try {
            criarSchema(raiz, schema);
            var bancoIntegrado = new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/" + schema,
                    raiz.usuario(), raiz.senha());
            MigracoesIdentidade.executar(bancoIntegrado);
            MigracoesAplicacao.inicializarHistoricoAcademico(bancoIntegrado);
            MigracoesAcademico.configurar(bancoIntegrado).migrate();
            MigracoesAdministrativo.configurar(bancoIntegrado).migrate();

            var senhas = new SenhasPbkdf2();
            var repositorioIdentidade = new RepositorioIdentidadeMysql(bancoIntegrado, senhas);
            var servicoIdentidade = new ServicoIdentidade(repositorioIdentidade, senhas,
                    Clock.fixed(AGORA, ZoneOffset.UTC));
            var coordenadorConta = repositorioIdentidade.inicializar("52998224725", "Coordenador QA03",
                    "coordenador.qa03@example.invalid", "coord-qa03", senhas.gerar("CoordTeste123!".toCharArray()));
            var sessaoCoordenador = servicoIdentidade.entrar("coord-qa03", "CoordTeste123!".toCharArray());

            var pessoaComum = servicoIdentidade.criarPessoa(sessaoCoordenador, "93541134780", "Pessoa QA03",
                    "pessoa.qa03@example.invalid", "");
            new RepositorioAlunosMysql(bancoIntegrado).cadastrar(pessoaComum.pessoaId(),
                    SituacaoCadastral.ATIVO, coordenadorConta.id());
            servicoIdentidade.criarConta(sessaoCoordenador, pessoaComum.pessoaId(), "aluno-qa03",
                    "PessoaTeste123!".toCharArray(), Perfil.ALUNO);
            var sessaoComum = servicoIdentidade.entrar("aluno-qa03", "PessoaTeste123!".toCharArray());

            var adaptadorReal = new AdaptadorIdentidadeParaAdministrativo(servicoIdentidade);
            var repositorioAdministrativo = new RepositorioAdministrativoMysql(bancoIntegrado);
            var gestaoAdministrativa = new GestaoAdministrativa(adaptadorReal, repositorioAdministrativo);
            var setor = gestaoAdministrativa.cadastrarSetor(sessaoCoordenador, codigo("QA03S"),
                    "Setor QA03", "Fixture sintética do teste integrado.");
            var origem = gestaoAdministrativa.cadastrarCentroCusto(sessaoCoordenador, codigo("QA03O"),
                    "Origem QA03", setor.id());
            var destino = gestaoAdministrativa.cadastrarCentroCusto(sessaoCoordenador, codigo("QA03D"),
                    "Destino QA03", setor.id());
            var recurso = gestaoAdministrativa.cadastrarRecurso(sessaoCoordenador, codigo("QA03R"),
                    "Recurso QA03", "Teste de integração");
            var distribuicoes = new GestaoDistribuicaoRecursos(adaptadorReal,
                    new RepositorioDistribuicaoRecursosMysql(bancoIntegrado), Clock.fixed(AGORA, ZoneOffset.UTC));

            var negada = assertThrows(FalhaIdentidade.class,
                    () -> distribuicoes.definirLimite(sessaoComum, recurso.id(), 4, "qa03-negada-limite"));
            assertEquals(FalhaIdentidade.Codigo.NAO_AUTORIZADO, negada.codigo());
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM limite_recurso WHERE recurso_id=" + recurso.id()));
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='qa03-negada-limite'"));

            var solicitacaoNegada = assertThrows(FalhaIdentidade.class,
                    () -> distribuicoes.solicitar(sessaoComum, recurso.id(), origem.id(), destino.id(),
                            1, "qa04-negada-solicitacao"));
            assertEquals(FalhaIdentidade.Codigo.NAO_AUTORIZADO, solicitacaoNegada.codigo());
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM distribuicao_recurso WHERE operacao_solicitacao_id='qa04-negada-solicitacao'"));
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='qa04-negada-solicitacao'"));

            var limite = distribuicoes.definirLimite(sessaoCoordenador, recurso.id(), 4, "qa03-limite-real");
            var solicitada = distribuicoes.solicitar(sessaoCoordenador, recurso.id(), origem.id(), destino.id(),
                    2, "qa03-solicitacao-real");
            var aprovacaoNegada = assertThrows(FalhaIdentidade.class,
                    () -> distribuicoes.aprovar(sessaoComum, solicitada.id(), "não autorizado", "qa04-negada-aprovacao"));
            assertEquals(FalhaIdentidade.Codigo.NAO_AUTORIZADO, aprovacaoNegada.codigo());
            assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, distribuicoes.consultar(sessaoCoordenador, solicitada.id()).estado());
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='qa04-negada-aprovacao'"));
            var recusaNegada = assertThrows(FalhaIdentidade.class,
                    () -> distribuicoes.recusar(sessaoComum, solicitada.id(), "não autorizado", "qa04-negada-recusa"));
            assertEquals(FalhaIdentidade.Codigo.NAO_AUTORIZADO, recusaNegada.codigo());
            assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, distribuicoes.consultar(sessaoCoordenador, solicitada.id()).estado());
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='qa04-negada-recusa'"));
            var execucaoNegada = assertThrows(FalhaIdentidade.class,
                    () -> distribuicoes.executar(sessaoComum, solicitada.id(), "qa04-negada-execucao"));
            assertEquals(FalhaIdentidade.Codigo.NAO_AUTORIZADO, execucaoNegada.codigo());
            assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, distribuicoes.consultar(sessaoCoordenador, solicitada.id()).estado());
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='qa04-negada-execucao'"));
            assertEquals(1, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id()
                            + " AND acao='SOLICITACAO'"),
                    "As recusas não acrescentam eventos; permanece apenas a solicitação autorizada já registrada.");

            var aprovada = distribuicoes.aprovar(sessaoCoordenador, solicitada.id(), "Aprovada no teste integrado.",
                    "qa03-aprovacao-real");
            var executada = distribuicoes.executar(sessaoCoordenador, solicitada.id(), "qa03-execucao-real");

            assertEquals(4, limite.quantidadeMaxima());
            assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, solicitada.estado());
            assertEquals(EstadoDistribuicaoRecurso.APROVADA, aprovada.estado());
            assertEquals(EstadoDistribuicaoRecurso.EXECUTADA, executada.estado());
            assertEquals(coordenadorConta.id(), executada.solicitanteId());
            assertEquals(coordenadorConta.id(), executada.decisorId());
            assertEquals(coordenadorConta.id(), executada.executorId());
            assertEquals(0, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='qa03-negada-limite'"));
            assertEquals(3, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id()));
            assertEquals(3, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM operacao_distribuicao WHERE distribuicao_id=" + solicitada.id()
                            + " AND usuario_id=" + coordenadorConta.id()
                            + " AND acao IN ('SOLICITACAO','APROVACAO','EXECUCAO')"));
            assertEquals(1, scalar(bancoIntegrado,
                    "SELECT COUNT(*) FROM limite_recurso WHERE recurso_id=" + recurso.id()
                            + " AND usuario_autor_id=" + coordenadorConta.id()));
        } finally {
            removerSchema(raiz, schema);
        }
    }

    @Test
    void execucoesConcorrentesComMesmoOperacaoIdRegistramUmaUnicaExecucao() throws Exception {
        gestao.definirLimite(SESSAO, recursoId, 5, "limite-concorrencia");
        var solicitada = gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, 2, "sol-concorrencia");
        gestao.aprovar(SESSAO, solicitada.id(), "Aprovada", "apv-concorrencia");
        var barreira = new CountDownLatch(1);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var primeira = pool.submit(() -> executarAposBarreira(barreira, solicitada.id()));
            var segunda = pool.submit(() -> executarAposBarreira(barreira, solicitada.id()));
            barreira.countDown();
            assertEquals(primeira.get(), segunda.get());
            assertEquals(EstadoDistribuicaoRecurso.EXECUTADA, primeira.get().estado());
        } finally { pool.shutdownNow(); }
        assertEquals(1, scalar("SELECT COUNT(*) FROM operacao_distribuicao WHERE operacao_id='exec-concorrente'"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE id=" + solicitada.id() + " AND estado='EXECUTADA'"));
    }

    private br.edu.scoa.administrativo.dominio.DistribuicaoRecurso executarAposBarreira(CountDownLatch barreira, long id) {
        try {
            barreira.await();
            return gestao.executar(SESSAO, id, "exec-concorrente");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private br.edu.scoa.administrativo.dominio.DistribuicaoRecurso solicitarAposBarreira(
            CountDownLatch barreira, int quantidade, String operacaoId) {
        aguardar(barreira);
        return gestao.solicitar(SESSAO, recursoId, centroOrigemId, centroDestinoId, quantidade, operacaoId);
    }

    private br.edu.scoa.administrativo.dominio.DistribuicaoRecurso aprovarAposBarreira(
            CountDownLatch barreira, long id, String operacaoId) {
        aguardar(barreira);
        return gestao.aprovar(SESSAO, id, "Aprovada", operacaoId);
    }

    private static void aguardar(CountDownLatch barreira) {
        try { barreira.await(); }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private static String codigo(String prefixo) { return prefixo + UUID.randomUUID().toString().replace("-", ""); }
    private boolean aplicada(String versao) {
        return java.util.Arrays.stream(MigracoesAdministrativo.configurar(banco).info().applied())
                .anyMatch(m -> versao.equals(m.getVersion().getVersion()));
    }
    private int scalar(String sql) throws SQLException {
        try (var c = banco.abrir(); var q = c.createStatement(); var r = q.executeQuery(sql)) {
            assertTrue(r.next()); return r.getInt(1);
        }
    }

    private static int scalar(ConfiguracaoBanco bancoConsulta, String sql) throws SQLException {
        try (var c = bancoConsulta.abrir(); var s = c.createStatement(); var r = s.executeQuery(sql)) {
            assertTrue(r.next());
            return r.getInt(1);
        }
    }
    private static int contarTabela(ConfiguracaoBanco banco, String tabela) throws SQLException {
        try (var c = banco.abrir(); var q = c.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name=?")) {
            q.setString(1, tabela);
            try (var r = q.executeQuery()) { assertTrue(r.next()); return r.getInt(1); }
        }
    }

    private static ConfiguracaoBanco bancoDeRaizDoTeste() {
        String senha = System.getenv("SCOA_TEST_ROOT_PASSWORD");
        if (senha == null || senha.isBlank()) throw new IllegalStateException("SCOA_TEST_ROOT_PASSWORD é necessária para validar schema limpo.");
        return new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/", "root", senha);
    }
    private static void criarSchema(ConfiguracaoBanco raiz, String schema) throws SQLException {
        try (var c = raiz.abrir(); var q = c.createStatement()) {
            q.execute("CREATE DATABASE `" + schema + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");
        }
    }
    private static void removerSchema(ConfiguracaoBanco raiz, String schema) throws SQLException {
        try (var c = raiz.abrir(); var q = c.createStatement()) { q.execute("DROP DATABASE IF EXISTS `" + schema + "`"); }
    }

    private static final class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        private final boolean coordenador;
        private IdentidadeFalsa(boolean coordenador) { this.coordenador = coordenador; }
        @Override public br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa exigirContaAtiva(Object sessao) {
            return new br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa(770, 880001);
        }
        @Override public br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa exigirCoordenadorAtivo(Object sessao) {
            if (!coordenador) throw new SecurityException("Somente coordenador ativo.");
            return new br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa(770, 880001);
        }
        @Override public boolean pessoaExiste(Object sessao, long pessoaId) { return false; }
    }
}
