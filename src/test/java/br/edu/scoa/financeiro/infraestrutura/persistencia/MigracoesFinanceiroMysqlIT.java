package br.edu.scoa.financeiro.infraestrutura.persistencia;

import com.mysql.cj.jdbc.MysqlDataSource;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoGerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarCobrancas;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarDocumentosCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.GerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.academico.InscricaoValidaFinanceira;
import br.edu.scoa.financeiro.aplicacao.academico.ConsultaInscricoesAcademicas;
import br.edu.scoa.financeiro.aplicacao.academico.SituacaoInscricaoFinanceira;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancas;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoContratosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.RegistrarContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.FormaPagamento;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import br.edu.scoa.financeiro.dominio.NaturezaDocumento;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import br.edu.scoa.financeiro.dominio.TipoBeneficio;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MigracoesFinanceiroMysqlIT {
    private static MysqlDataSource fonte;

    @BeforeAll
    static void prepararEsquema() throws Exception {
        var ambiente = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(ambiente.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(ambiente.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(ambiente.get("SCOA_TEST_USER"))) {
            throw new IllegalStateException("Integração requer banco descartável local exclusivo na porta 3308.");
        }
        fonte = new MysqlDataSource();
        fonte.setURL(ambiente.get("SCOA_TEST_URL"));
        fonte.setUser(ambiente.get("SCOA_TEST_USER"));
        fonte.setPassword(ambiente.get("SCOA_TEST_PASSWORD"));
        try (var conexao = fonte.getConnection()) {
            assertEquals("scoa_test", conexao.getCatalog());
        }
        MigracoesFinanceiro.executar(fonte);
    }

    @BeforeEach
    void limparDados() throws Exception {
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("DROP TRIGGER IF EXISTS teste_falha_financeiro_auditoria");
            comando.execute("DROP TRIGGER IF EXISTS teste_falha_memoria_calculo");
            comando.executeUpdate("DELETE FROM financeiro_auditoria");
            comando.executeUpdate("DELETE FROM documento_cobranca");
            comando.executeUpdate("DELETE FROM pagamento");
            comando.executeUpdate("DELETE FROM memoria_calculo_inscricao");
            comando.executeUpdate("DELETE FROM memoria_calculo_mensalidade");
            comando.executeUpdate("DELETE FROM beneficio_financeiro");
            comando.executeUpdate("DELETE FROM cobranca");
            comando.executeUpdate("DELETE FROM modalidade_cobranca");
            comando.executeUpdate("DELETE FROM contrato_financeiro");
        }
    }

    @Test
    void instalaTabelasFinanceirasEReexecutaSemAlteracoes() throws Exception {
        assertEquals(0, MigracoesFinanceiro.configurar(fonte).migrate().migrationsExecuted);
        try (var conexao = fonte.getConnection(); var consulta = conexao.createStatement();
             var resultado = consulta.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name IN ('contrato_financeiro', 'modalidade_cobranca', 'cobranca', 'pagamento', 'documento_cobranca', 'memoria_calculo_mensalidade', 'memoria_calculo_inscricao', 'beneficio_financeiro')")) {
            resultado.next();
            assertEquals(8, resultado.getInt(1));
        }
    }

    @Test
    void rejeitaModalidadeComValorIncompativel() throws Exception {
        try (var conexao = fonte.getConnection(); var consulta = conexao.createStatement()) {
            var pessoaId = 900_000_000 + Math.floorMod((int) System.nanoTime(), 900_000_000);
            assertThrows(SQLException.class, () -> consulta.executeUpdate("INSERT INTO contrato_financeiro(pessoa_id, data_inicio, data_fim) VALUES (" + pessoaId + ", '2026-01-01', '2025-12-31')"));
            consulta.executeUpdate("INSERT INTO contrato_financeiro(pessoa_id, data_inicio) VALUES (" + pessoaId + ", '2026-01-01')");
            var id = 0;
            try (var resultado = consulta.executeQuery("SELECT id FROM contrato_financeiro WHERE pessoa_id = " + pessoaId)) {
                resultado.next();
                id = resultado.getInt(1);
            }
            var contratoId = id;
            assertThrows(SQLException.class, () -> consulta.executeUpdate("INSERT INTO modalidade_cobranca(contrato_id, tipo, valor) VALUES (" + contratoId + ", 'CARGA_HORARIA', 0)"));
        }
    }

    @Test
    void validaDocumentoDeCobrancaEUnicidadeDoCodigo() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        inserirDocumento(cobranca.id(), "DEMO-FIN-001", "DEMONSTRATIVO", "2026-12-01", "2026-12-20");

        assertThrows(SQLException.class, () -> inserirDocumento(cobranca.id(), "DEMO-FIN-001",
                "DEMONSTRATIVO", "2026-12-01", "2026-12-20"));
        assertThrows(SQLException.class, () -> inserirDocumento(cobranca.id(), "DEMO-FIN-002",
                "DEMONSTRATIVO", "2026-12-20", "2026-12-01"));
        assertThrows(SQLException.class, () -> inserirDocumento(cobranca.id(), "DEMO-FIN-003",
                "SIMULADO", "2026-12-01", "2026-12-20"));
        assertEquals(1, contar("SELECT COUNT(*) FROM documento_cobranca"));
    }

    @Test
    void salvaDocumentoDeFormaIdempotenteEListaPorEmissao() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var repositorio = new RepositorioDocumentosCobrancaMysql(fonte);
        var primeiro = new DocumentoCobranca(0, cobranca.id(), "DEMO-PERSIST-001",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20),
                new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO);
        var segundo = new DocumentoCobranca(0, cobranca.id(), "DEMO-PERSIST-002",
                LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 20),
                new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO);

        var salvo = repositorio.salvar(7, primeiro);
        var repetido = repositorio.salvar(7, primeiro);
        repositorio.salvar(7, segundo);
        var alterado = new DocumentoCobranca(0, cobranca.id(), "DEMO-PERSIST-001",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20),
                new BigDecimal("90.00"), NaturezaDocumento.DEMONSTRATIVO);
        var falha = assertThrows(FalhaFinanceiro.class, () -> repositorio.salvar(7, alterado));
        var documentos = repositorio.listarPorCobranca(cobranca.id());

        assertEquals(salvo.id(), repetido.id());
        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falha.codigo());
        assertEquals(2, documentos.size());
        assertEquals("DEMO-PERSIST-001", documentos.getFirst().codigoBarras());
        assertEquals(2, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'DOCUMENTO_COBRANCA'"));
    }

    @Test
    void reverteDocumentoQuandoAuditoriaFalha() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TRIGGER teste_falha_financeiro_auditoria BEFORE INSERT ON financeiro_auditoria FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falha de teste'");
        }
        var documento = new DocumentoCobranca(0, cobranca.id(), "DEMO-PERSIST-ROLLBACK",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20),
                new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new RepositorioDocumentosCobrancaMysql(fonte).salvar(7, documento));

        assertEquals(FalhaFinanceiro.Codigo.INDISPONIVEL, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM documento_cobranca"));
    }

    @Test
    void consultaDocumentosComAutorizacaoERepositorioMysql() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var documentos = new RepositorioDocumentosCobrancaMysql(fonte);
        documentos.salvar(7, new DocumentoCobranca(0, cobranca.id(), "DEMO-CONSULTA-MYSQL",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20),
                new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO));
        var cobrancas = new RepositorioCobrancasMysql(fonte);
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> usuarioId == 7 && pessoaId == 42;
        var consultar = new ConsultarDocumentosCobranca(cobrancas, documentos, acesso);

        var resultado = consultar.executar(7, cobranca.id());
        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(8, cobranca.id()));

        assertEquals(1, resultado.size());
        assertEquals("DEMO-CONSULTA-MYSQL", resultado.getFirst().codigoBarras());
        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
    }

    @Test
    void registraDocumentoComAutorizacaoERepositorioMysql() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        AcessoRegistrarDocumentoCobranca acesso = (usuarioId, pessoaId) -> usuarioId == 7 && pessoaId == 42;
        var registrar = new RegistrarDocumentoCobranca(new RepositorioCobrancasMysql(fonte),
                new RepositorioDocumentosCobrancaMysql(fonte), acesso);
        var documento = new DocumentoCobranca(0, cobranca.id(), "DEMO-REGISTRO-MYSQL",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 20),
                new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO);

        var salvo = registrar.executar(7, documento);

        assertTrue(salvo.id() > 0);
        assertEquals(1, contar("SELECT COUNT(*) FROM documento_cobranca"));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'DOCUMENTO_COBRANCA' AND entidade_id = " + salvo.id()));
    }

    @Test
    void impedeComprovanteDuplicadoEValorDePagamentoInvalido() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        inserirPagamento(cobranca.id(), "PIX", "transacao-2099-1", new BigDecimal("25.00"));

        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(
                "INSERT INTO pagamento(cobranca_id, data_pagamento, valor, forma, comprovante, responsavel_id) VALUES (?, '2026-03-10', ?, ?, ?, 7)")) {
            comando.setLong(1, cobranca.id());
            comando.setBigDecimal(2, new BigDecimal("25.00"));
            comando.setString(3, "PIX");
            comando.setString(4, "transacao-2099-1");
            assertThrows(SQLException.class, () -> comando.executeUpdate());
            comando.setBigDecimal(2, BigDecimal.ZERO);
            comando.setString(4, "transacao-2099-2");
            assertThrows(SQLException.class, () -> comando.executeUpdate());
        }
    }

    @Test
    void registraPagamentoParcialAtualizaSaldoEReexecutaSemDuplicar() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("35.00"), FormaPagamento.PIX, "pix-fin-01", 7);
        var repositorio = new RepositorioPagamentosMysql(fonte);

        var salvo = repositorio.salvar(7, pagamento);
        var repetido = repositorio.salvar(7, pagamento);
        var alterado = new Pagamento(0, cobranca.id(), pagamento.data(), new BigDecimal("36.00"),
                FormaPagamento.PIX, pagamento.comprovante(), 7);

        assertTrue(salvo.id() > 0);
        assertEquals(salvo.id(), repetido.id());
        var falha = assertThrows(FalhaFinanceiro.class, () -> repositorio.salvar(7, alterado));
        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falha.codigo());
        assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE comprovante = 'pix-fin-01'"));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'PAGAMENTO' AND entidade_id = " + salvo.id()));
        assertEquals(0, new BigDecimal("65.00").compareTo(new RepositorioCobrancasMysql(fonte)
                .listarPorPessoa(42).getFirst().saldo()));
        assertEquals(SituacaoCobranca.PARCIALMENTE_PAGA,
                new RepositorioCobrancasMysql(fonte).listarPorPessoa(42).getFirst().situacao());
    }

    @Test
    void recusaPagamentoComResponsavelDiferenteDoAuditor() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("35.00"), FormaPagamento.PIX, "pix-responsavel-invalido", 8);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new RepositorioPagamentosMysql(fonte).salvar(7, pagamento));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM pagamento"));
        assertEquals(0, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'PAGAMENTO'"));
    }

    @Test
    void fluxoAutorizadoRegistraPagamentoERecusaOutroEscopo() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var repositorio = new RepositorioPagamentosMysql(fonte);
        AcessoRegistrarPagamento acesso = (usuarioId, pessoaId) -> usuarioId == 7 && pessoaId == 42;
        var registrar = new RegistrarPagamento(repositorio, acesso);
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("40.00"), FormaPagamento.PIX, "pix-fin-04", 7);

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(8, pagamento));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM pagamento"));
        var salvo = registrar.executar(7, pagamento);

        assertTrue(salvo.id() > 0);
        assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE cobranca_id = " + cobranca.id()));
        assertEquals(0, new BigDecimal("60.00").compareTo(new RepositorioCobrancasMysql(fonte)
                .listarPorPessoa(42).getFirst().saldo()));
    }

    @Test
    void recebimentosConcorrentesNaoUltrapassamSaldo() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var repositorio = new RepositorioPagamentosMysql(fonte);
        var inicio = new CountDownLatch(1);
        var preparados = new CountDownLatch(2);
        var executor = Executors.newFixedThreadPool(2);
        var primeiro = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("80.00"), FormaPagamento.PIX, "pix-concorrente-1", 7);
        var segundo = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("80.00"), FormaPagamento.PIX, "pix-concorrente-2", 7);
        var tarefaUm = executor.submit(() -> tentarReceber(preparados, inicio, repositorio, primeiro));
        var tarefaDois = executor.submit(() -> tentarReceber(preparados, inicio, repositorio, segundo));

        try {
            assertTrue(preparados.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            var resultadoUm = tarefaUm.get(20, TimeUnit.SECONDS);
            var resultadoDois = tarefaDois.get(20, TimeUnit.SECONDS);

            assertTrue((resultadoUm == null && resultadoDois == FalhaFinanceiro.Codigo.DADOS_INVALIDOS)
                    || (resultadoDois == null && resultadoUm == FalhaFinanceiro.Codigo.DADOS_INVALIDOS));
            assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE cobranca_id = " + cobranca.id()));
            assertEquals(0, new BigDecimal("20.00").compareTo(new RepositorioCobrancasMysql(fonte)
                    .listarPorPessoa(42).getFirst().saldo()));
        } finally {
            inicio.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void pagamentosConcorrentesComMesmoComprovanteRetornamMesmoRegistro() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var repositorio = new RepositorioPagamentosMysql(fonte);
        var inicio = new CountDownLatch(1);
        var preparados = new CountDownLatch(2);
        var executor = Executors.newFixedThreadPool(2);
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("35.00"), FormaPagamento.PIX, "pix-repetido-concorrente", 7);
        var tarefaUm = executor.submit(() -> registrarAoMesmoTempo(preparados, inicio, repositorio, pagamento));
        var tarefaDois = executor.submit(() -> registrarAoMesmoTempo(preparados, inicio, repositorio, pagamento));

        try {
            assertTrue(preparados.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            var resultadoUm = tarefaUm.get(20, TimeUnit.SECONDS);
            var resultadoDois = tarefaDois.get(20, TimeUnit.SECONDS);

            assertEquals(resultadoUm.id(), resultadoDois.id());
            assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE comprovante = 'pix-repetido-concorrente'"));
            assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'PAGAMENTO' AND entidade_id = " + resultadoUm.id()));
            assertEquals(0, new BigDecimal("65.00").compareTo(new RepositorioCobrancasMysql(fonte)
                    .listarPorPessoa(42).getFirst().saldo()));
        } finally {
            inicio.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void reexecutaPagamentoDepoisDaQuitacaoSemAbaterSaldoDuasVezes() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var repositorio = new RepositorioPagamentosMysql(fonte);
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("100.00"), FormaPagamento.PIX, "pix-quita-reexecutado", 7);

        var primeiro = repositorio.salvar(7, pagamento);
        var repetido = repositorio.salvar(7, pagamento);

        assertEquals(primeiro.id(), repetido.id());
        assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE cobranca_id = " + cobranca.id()));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'PAGAMENTO' AND entidade_id = " + primeiro.id()));
        var atual = new RepositorioCobrancasMysql(fonte).listarPorPessoa(42).getFirst();
        assertEquals(BigDecimal.ZERO.setScale(2), atual.saldo());
        assertEquals(SituacaoCobranca.QUITADA, atual.situacao());
    }

    @Test
    void listaHistoricoDePagamentosEmOrdemDeData() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var repositorio = new RepositorioPagamentosMysql(fonte);
        repositorio.salvar(7, new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 12),
                new BigDecimal("20.00"), FormaPagamento.PIX, "pix-historico-2", 7));
        repositorio.salvar(7, new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("30.00"), FormaPagamento.BOLETO, "boleto-historico-1", 7));

        var pagamentos = repositorio.listarPorCobranca(cobranca.id());

        assertEquals(2, pagamentos.size());
        assertEquals(LocalDate.of(2026, 12, 10), pagamentos.getFirst().data());
        assertEquals(LocalDate.of(2026, 12, 12), pagamentos.getLast().data());
        assertEquals("boleto-historico-1", pagamentos.getFirst().comprovante());
    }

    @Test
    void revertePagamentoQuandoValorExcedeSaldo() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("101.00"), FormaPagamento.PIX, "pix-fin-02", 7);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new RepositorioPagamentosMysql(fonte).salvar(7, pagamento));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM pagamento"));
        assertEquals(0, new BigDecimal("100.00").compareTo(new RepositorioCobrancasMysql(fonte)
                .listarPorPessoa(42).getFirst().saldo()));
    }

    @Test
    void reverteRecebimentoEAtualizacaoQuandoAuditoriaFalha() throws Exception {
        var contrato = salvarContrato();
        var cobranca = new RepositorioCobrancasMysql(fonte).salvar(7,
                mensalidade(contrato.id(), new BigDecimal("100.00")));
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TRIGGER teste_falha_financeiro_auditoria BEFORE INSERT ON financeiro_auditoria FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falha de teste'");
        }
        var pagamento = new Pagamento(0, cobranca.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("25.00"), FormaPagamento.PIX, "pix-fin-03", 7);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new RepositorioPagamentosMysql(fonte).salvar(7, pagamento));

        assertEquals(FalhaFinanceiro.Codigo.INDISPONIVEL, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM pagamento"));
        assertEquals(0, new BigDecimal("100.00").compareTo(new RepositorioCobrancasMysql(fonte)
                .listarPorPessoa(42).getFirst().saldo()));
    }

    @Test
    void listaApenasCobrancasDaPessoaInformada() throws Exception {
        int multaPessoaUm = (int) (900_000_000L + Math.floorMod(System.nanoTime(), 900_000_000L));
        int multaPessoaDois = multaPessoaUm == 1_800_000_000 ? multaPessoaUm - 1 : multaPessoaUm + 1;
        inserirMulta(42, multaPessoaUm);
        inserirMulta(43, multaPessoaDois);

        var cobrancas = new RepositorioCobrancasMysql(fonte).listarPorPessoa(42);

        assertEquals(1, cobrancas.size());
        assertEquals(42, cobrancas.getFirst().pessoaId());
        assertEquals((long) multaPessoaUm, cobrancas.getFirst().multaId());
        assertEquals(0, new RepositorioCobrancasMysql(fonte).listarPorPessoa(44).size());
    }

    @Test
    void consultaAutorizadaCombinaPermissaoERepositorioMysql() throws Exception {
        int multaId = (int) (900_000_000L + Math.floorMod(System.nanoTime(), 900_000_000L));
        inserirMulta(42, multaId);
        var repositorioMysql = new RepositorioCobrancasMysql(fonte);
        var consultas = new AtomicInteger();
        RepositorioCobrancas repositorio = pessoaId -> {
            consultas.incrementAndGet();
            return repositorioMysql.listarPorPessoa(pessoaId);
        };
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> usuarioId == 7 && pessoaId == 42;
        var consultar = new ConsultarCobrancas(repositorio, acesso);

        var cobrancas = consultar.executar(7, 42);

        assertEquals(1, cobrancas.size());
        assertEquals(42, cobrancas.getFirst().pessoaId());
        assertNull(cobrancas.getFirst().contratoId());
        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 43));
        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertEquals(1, consultas.get());
    }

    @Test
    void registraContratoAutorizadoComAuditoriaERecusaOutroEscopo() throws Exception {
        var modalidade = ModalidadeCobranca.cargaHoraria(new BigDecimal("12.50"));
        var contrato = new ContratoFinanceiro(0, 42, 104L,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), true, modalidade);
        AcessoContratosFinanceiros acesso = (usuarioId, pessoaId) -> usuarioId == 7 && pessoaId == 42;
        var registrar = new RegistrarContratoFinanceiro(acesso, new RepositorioContratosFinanceirosMysql(fonte));

        var salvo = registrar.executar(7, contrato);

        assertTrue(salvo.id() > 0);
        assertEquals(42, salvo.pessoaId());
        assertEquals(104L, salvo.alunoId());
        assertEquals(LocalDate.of(2026, 12, 31), salvo.fim());
        assertEquals(modalidade.valor(), salvo.modalidade().valor());
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(
                "SELECT COUNT(*) FROM financeiro_auditoria WHERE usuario_id = 7 AND operacao = 'CADASTRO' AND entidade_id = ?")) {
            comando.setLong(1, salvo.id());
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                assertEquals(1, resultado.getInt(1));
            }
        }
        var contratoDeOutraPessoa = new ContratoFinanceiro(0, 43, 105L,
                LocalDate.of(2026, 1, 1), null, true, modalidade);
        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7, contratoDeOutraPessoa));
        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(
                "SELECT COUNT(*) FROM contrato_financeiro WHERE pessoa_id = 43")) {
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                assertEquals(0, resultado.getInt(1));
            }
        }
    }

    @Test
    void consultaContratoEDevolveModalidadePersistida() {
        var salvo = salvarContrato();
        var repositorio = new RepositorioContratosFinanceirosMysql(fonte);

        var consultado = repositorio.consultar(salvo.id()).orElseThrow();

        assertEquals(salvo.id(), consultado.id());
        assertEquals(salvo.pessoaId(), consultado.pessoaId());
        assertEquals(salvo.alunoId(), consultado.alunoId());
        assertEquals(salvo.inicio(), consultado.inicio());
        assertEquals(salvo.fim(), consultado.fim());
        assertEquals(salvo.ativo(), consultado.ativo());
        assertEquals(salvo.modalidade().tipo(), consultado.modalidade().tipo());
        assertEquals(0, salvo.modalidade().valor().compareTo(consultado.modalidade().valor()));
        assertTrue(repositorio.consultar(salvo.id() + 1).isEmpty());
        var falha = assertThrows(FalhaFinanceiro.class, () -> repositorio.consultar(0));
        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    @Test
    void consultaContratoFixoSemAlunoEComCriterioPersistido() {
        var contrato = new ContratoFinanceiro(0, 42, null,
                LocalDate.of(2026, 2, 10), LocalDate.of(2026, 3, 25), true,
                ModalidadeCobranca.fixa(new BigDecimal("315.00"), "Valor integral"));
        var repositorio = new RepositorioContratosFinanceirosMysql(fonte);
        var salvo = repositorio.salvar(7, contrato);

        var consultado = repositorio.consultar(salvo.id()).orElseThrow();

        assertNull(consultado.alunoId());
        assertEquals(LocalDate.of(2026, 2, 10), consultado.inicio());
        assertEquals(LocalDate.of(2026, 3, 25), consultado.fim());
        assertEquals(TipoModalidade.FIXA, consultado.modalidade().tipo());
        assertEquals(0, new BigDecimal("315.00").compareTo(consultado.modalidade().valor()));
        assertEquals("Valor integral", consultado.modalidade().criterio());
    }

    @Test
    void reverteContratoQuandoAuditoriaFalha() throws Exception {
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TRIGGER teste_falha_financeiro_auditoria BEFORE INSERT ON financeiro_auditoria FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falha de teste'");
        }
        var contrato = new ContratoFinanceiro(0, 42, 104L,
                LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("100.00"), null));

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new RepositorioContratosFinanceirosMysql(fonte).salvar(7, contrato));

        assertEquals(FalhaFinanceiro.Codigo.INDISPONIVEL, falha.codigo());
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement();
             var resultado = comando.executeQuery("SELECT COUNT(*) FROM contrato_financeiro WHERE pessoa_id = 42")) {
            resultado.next();
            assertEquals(0, resultado.getInt(1));
        }
    }

    @Test
    void reexecutaMensalidadeComOsMesmosDadosSemDuplicar() throws Exception {
        var contrato = salvarContrato();
        var mensalidade = mensalidade(contrato.id(), new BigDecimal("100.00"));
        var repositorio = new RepositorioCobrancasMysql(fonte);

        var primeira = repositorio.salvar(7, mensalidade);
        var repetida = repositorio.salvar(7, mensalidade);

        assertEquals(primeira.id(), repetida.id());
        assertEquals(1, contar("SELECT COUNT(*) FROM cobranca WHERE contrato_id = " + contrato.id()));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'COBRANCA' AND entidade_id = " + primeira.id()));
    }

    @Test
    void reexecutaMensalidadeParcialmentePagaSemAlterarSaldo() throws Exception {
        var contrato = salvarContrato();
        var mensalidades = new RepositorioCobrancasMysql(fonte);
        var primeira = mensalidades.salvar(7, mensalidade(contrato.id(), new BigDecimal("100.00")));
        var pagamento = new Pagamento(0, primeira.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("30.00"), FormaPagamento.PIX, "PIX-REEXECUCAO-MENSALIDADE", 7);

        new RepositorioPagamentosMysql(fonte).salvar(7, pagamento);
        var repetida = mensalidades.salvar(7, mensalidade(contrato.id(), new BigDecimal("100.00")));

        assertEquals(primeira.id(), repetida.id());
        assertEquals(0, new BigDecimal("70.00").compareTo(repetida.saldo()));
        assertEquals(SituacaoCobranca.PARCIALMENTE_PAGA, repetida.situacao());
        assertEquals(1, contar("SELECT COUNT(*) FROM cobranca WHERE contrato_id = " + contrato.id()));
        assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE cobranca_id = " + primeira.id()));
    }

    @Test
    void geraMensalidadePersistidaComMemoriaDeCargaEReexecutaSemDuplicar() throws Exception {
        var contrato = salvarContrato();
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> usuarioId == 7 && pessoaId == 42;
        ConsultaInscricoesAcademicas inscricoes = (matriculaId, periodoId) -> java.util.List.of(
                new InscricaoValidaFinanceira(
                        1, matriculaId, periodoId, 104, 22, 8, SituacaoInscricaoFinanceira.ATIVA, 3));
        var gerar = new GerarCobrancaMensal(new RepositorioContratosFinanceirosMysql(fonte),
                new RepositorioCobrancasMysql(fonte), acesso, inscricoes);

        var primeira = gerar.executar(7, contrato.id(), java.time.YearMonth.of(2026, 12),
                LocalDate.of(2026, 12, 20), 10L, 2026L);
        var repetida = gerar.executar(7, contrato.id(), java.time.YearMonth.of(2026, 12),
                LocalDate.of(2026, 12, 20), 10L, 2026L);

        assertEquals(primeira.id(), repetida.id());
        assertEquals(0, new BigDecimal("100.00").compareTo(repetida.valorLiquido()));
        assertEquals(8, repetida.cargaHoraria());
        assertEquals(SituacaoCobranca.ABERTA, repetida.situacao());
        assertEquals(1, contar("SELECT COUNT(*) FROM cobranca WHERE contrato_id = " + contrato.id()
                + " AND competencia = '2026-12' AND origem = 'MENSALIDADE'"));
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(
                "SELECT modalidade, tarifa, valor_base, carga_horaria FROM memoria_calculo_mensalidade WHERE cobranca_id = ?")) {
            comando.setLong(1, primeira.id());
            try (var resultado = comando.executeQuery()) {
                assertTrue(resultado.next());
                assertEquals(TipoModalidade.CARGA_HORARIA.name(), resultado.getString("modalidade"));
                assertEquals(0, new BigDecimal("12.50").compareTo(resultado.getBigDecimal("tarifa")));
                assertEquals(0, new BigDecimal("100.00").compareTo(resultado.getBigDecimal("valor_base")));
                assertEquals(8, resultado.getInt("carga_horaria"));
            }
        }
        assertEquals(1, contar("SELECT COUNT(*) FROM memoria_calculo_inscricao WHERE cobranca_id = "
                + primeira.id() + " AND inscricao_id = 1 AND versao = 3"));
    }

    @Test
    void guardaMemoriaDeContratoFixoSemInscricoesAcademicas() throws Exception {
        var contrato = new RepositorioContratosFinanceirosMysql(fonte).salvar(7,
                new ContratoFinanceiro(0, 42, null, LocalDate.of(2026, 1, 1), null, true,
                        ModalidadeCobranca.fixa(new BigDecimal("250.00"), "Valor mensal")));
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> true;
        ConsultaInscricoesAcademicas inscricoes = (matriculaId, periodoId) -> java.util.List.of();
        var gerar = new GerarCobrancaMensal(new RepositorioContratosFinanceirosMysql(fonte),
                new RepositorioCobrancasMysql(fonte), acesso, inscricoes);

        var cobranca = gerar.executar(7, contrato.id(), java.time.YearMonth.of(2026, 12),
                LocalDate.of(2026, 12, 20), null, null);

        assertEquals(1, contar("SELECT COUNT(*) FROM memoria_calculo_mensalidade WHERE cobranca_id = "
                + cobranca.id() + " AND modalidade = 'FIXA' AND tarifa = 250.00 AND valor_base = 250.00"));
        assertEquals(0, contar("SELECT COUNT(*) FROM memoria_calculo_inscricao WHERE cobranca_id = "
                + cobranca.id()));
    }

    @Test
    void recusaReexecucaoQuandoInscricoesUsadasNoCalculoMudaram() throws Exception {
        var contrato = salvarContrato();
        var inscricaoId = new java.util.concurrent.atomic.AtomicLong(1);
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> true;
        ConsultaInscricoesAcademicas inscricoes = (matriculaId, periodoId) -> java.util.List.of(
                new InscricaoValidaFinanceira(inscricaoId.get(), matriculaId, periodoId, 104, 22, 8,
                        SituacaoInscricaoFinanceira.ATIVA, 3));
        var gerar = new GerarCobrancaMensal(new RepositorioContratosFinanceirosMysql(fonte),
                new RepositorioCobrancasMysql(fonte), acesso, inscricoes);
        var primeira = gerar.executar(7, contrato.id(), java.time.YearMonth.of(2026, 12),
                LocalDate.of(2026, 12, 20), 10L, 2026L);
        inscricaoId.set(2);

        var falha = assertThrows(FalhaFinanceiro.class, () -> gerar.executar(7, contrato.id(),
                java.time.YearMonth.of(2026, 12), LocalDate.of(2026, 12, 20), 10L, 2026L));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falha.codigo());
        assertEquals(1, contar("SELECT COUNT(*) FROM cobranca WHERE id = " + primeira.id()));
        assertEquals(1, contar("SELECT COUNT(*) FROM memoria_calculo_inscricao WHERE cobranca_id = "
                + primeira.id()));
    }

    @Test
    void reverteCobrancaSeMemoriaNaoForPersistida() throws Exception {
        var contrato = salvarContrato();
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TRIGGER teste_falha_memoria_calculo BEFORE INSERT ON memoria_calculo_mensalidade FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falha de teste'");
        }
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> true;
        ConsultaInscricoesAcademicas inscricoes = (matriculaId, periodoId) -> java.util.List.of(
                new InscricaoValidaFinanceira(1, matriculaId, periodoId, 104, 22, 8,
                        SituacaoInscricaoFinanceira.ATIVA, 3));
        var gerar = new GerarCobrancaMensal(new RepositorioContratosFinanceirosMysql(fonte),
                new RepositorioCobrancasMysql(fonte), acesso, inscricoes);

        var falha = assertThrows(FalhaFinanceiro.class, () -> gerar.executar(7, contrato.id(),
                java.time.YearMonth.of(2026, 12), LocalDate.of(2026, 12, 20), 10L, 2026L));

        assertEquals(FalhaFinanceiro.Codigo.INDISPONIVEL, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM cobranca WHERE contrato_id = " + contrato.id()));
        assertEquals(0, contar("SELECT COUNT(*) FROM memoria_calculo_mensalidade"));
        assertEquals(0, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'COBRANCA'"));
    }

    @Test
    void reexecutaMensalidadeQuitadaSemReabrirSaldo() throws Exception {
        var contrato = salvarContrato();
        var mensalidades = new RepositorioCobrancasMysql(fonte);
        var primeira = mensalidades.salvar(7, mensalidade(contrato.id(), new BigDecimal("100.00")));
        var pagamento = new Pagamento(0, primeira.id(), LocalDate.of(2026, 12, 10),
                new BigDecimal("100.00"), FormaPagamento.PIX, "PIX-REEXECUCAO-QUITACAO", 7);

        new RepositorioPagamentosMysql(fonte).salvar(7, pagamento);
        var repetida = mensalidades.salvar(7, mensalidade(contrato.id(), new BigDecimal("100.00")));

        assertEquals(primeira.id(), repetida.id());
        assertEquals(0, BigDecimal.ZERO.compareTo(repetida.saldo()));
        assertEquals(SituacaoCobranca.QUITADA, repetida.situacao());
        assertEquals(1, contar("SELECT COUNT(*) FROM cobranca WHERE contrato_id = " + contrato.id()));
        assertEquals(1, contar("SELECT COUNT(*) FROM pagamento WHERE cobranca_id = " + primeira.id()));
    }

    @Test
    void calculaTotaisDoRelatorioComIntervalosDeVencimentoERecebimento() throws Exception {
        var contrato = salvarContrato();
        var mensalidades = new RepositorioCobrancasMysql(fonte);
        var novembro = mensalidades.salvar(7, new Cobranca(0, 42, contrato.id(), OrigemCobranca.MENSALIDADE,
                "2026-11", LocalDate.of(2026, 11, 20), new BigDecimal("100.00"),
                new BigDecimal("100.00"), new BigDecimal("100.00"), SituacaoCobranca.ABERTA,
                8, new BigDecimal("12.50"), null));
        var dezembro = mensalidades.salvar(7, mensalidade(contrato.id(), new BigDecimal("200.00")));
        var pagamentos = new RepositorioPagamentosMysql(fonte);
        pagamentos.salvar(7, new Pagamento(0, novembro.id(), LocalDate.of(2026, 11, 30),
                new BigDecimal("30.00"), FormaPagamento.PIX, "RELATORIO-NOV-30", 7));
        pagamentos.salvar(7, new Pagamento(0, dezembro.id(), LocalDate.of(2026, 12, 1),
                new BigDecimal("50.00"), FormaPagamento.PIX, "RELATORIO-DEZ-50", 7));
        var repositorio = new RepositorioRelatorioFinanceiroMysql(fonte);

        var novembroResumo = repositorio.consultar(42, LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        var dezembroResumo = repositorio.consultar(42, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        assertEquals(0, new BigDecimal("70.00").compareTo(novembroResumo.saldoEmAberto()));
        assertEquals(0, new BigDecimal("30.00").compareTo(novembroResumo.totalRecebido()));
        assertEquals(0, new BigDecimal("150.00").compareTo(dezembroResumo.saldoEmAberto()));
        assertEquals(0, new BigDecimal("50.00").compareTo(dezembroResumo.totalRecebido()));
    }

    @Test
    void recusaReexecucaoComValorDiferenteSemAlterarCobrancaExistente() throws Exception {
        var contrato = salvarContrato();
        var repositorio = new RepositorioCobrancasMysql(fonte);
        var primeira = repositorio.salvar(7, mensalidade(contrato.id(), new BigDecimal("100.00")));

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> repositorio.salvar(7, mensalidade(contrato.id(), new BigDecimal("120.00"))));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falha.codigo());
        assertEquals(1, contar("SELECT COUNT(*) FROM cobranca WHERE contrato_id = " + contrato.id()));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'COBRANCA' AND entidade_id = " + primeira.id()));
        assertEquals(0, new BigDecimal("100.00").compareTo(
                new RepositorioCobrancasMysql(fonte).listarPorPessoa(42).getFirst().valorBruto()));
    }

    @Test
    void persisteBeneficioComChaveIdempotenteEAuditoria() throws Exception {
        var contrato = salvarContrato();
        var beneficio = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_INSTITUCIONAL, "Bolsa social",
                new BigDecimal("40.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                "Renda familiar", null, null, null, null, false);
        var repositorio = new RepositorioBeneficiosFinanceirosMysql(fonte);

        var salvo = repositorio.salvar(7, "BEN-OP-001", beneficio);
        var repetido = repositorio.salvar(7, "BEN-OP-001", beneficio);

        assertTrue(salvo.id() > 0);
        assertEquals(salvo.id(), repetido.id());
        assertEquals(1, contar("SELECT COUNT(*) FROM beneficio_financeiro WHERE operacao_id = 'BEN-OP-001'"));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'BENEFICIO' AND entidade_id = " + salvo.id()));
        assertEquals(0, new BigDecimal("40.00").compareTo(repetido.percentual()));
        assertEquals(LocalDate.of(2026, 12, 31), repetido.fim());
    }

    @Test
    void listaBeneficiosDoContratoPorInicioMaisRecente() throws Exception {
        var contrato = salvarContrato();
        var repositorio = new RepositorioBeneficiosFinanceirosMysql(fonte);
        var anterior = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_PROUNI, "Bolsa antiga",
                new BigDecimal("30.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30),
                null, "ProUni", null, "ProUni", null, false);
        var atual = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_INSTITUCIONAL, "Bolsa atual",
                new BigDecimal("40.00"), LocalDate.of(2026, 7, 1), LocalDate.of(2026, 12, 31),
                "Renda familiar", null, null, null, null, true);
        repositorio.salvar(7, "BEN-LISTA-001", anterior);
        repositorio.salvar(7, "BEN-LISTA-002", atual);

        var lista = repositorio.consultarPorContrato(contrato.id());

        assertEquals(2, lista.size());
        assertEquals("Bolsa atual", lista.getFirst().descricao());
        assertEquals("Bolsa antiga", lista.getLast().descricao());
    }

    @Test
    void conflitoQuandoChaveDeBeneficioReutilizadaComOutrosDados() throws Exception {
        var contrato = salvarContrato();
        var repositorio = new RepositorioBeneficiosFinanceirosMysql(fonte);
        var beneficio = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_PROUNI, "Bolsa", new BigDecimal("50.00"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null, "ProUni", null,
                "ProUni", null, false);
        repositorio.salvar(7, "BEN-OP-002", beneficio);
        var alterado = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_PROUNI, "Bolsa", new BigDecimal("60.00"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null, "ProUni", null,
                "ProUni", null, false);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> repositorio.salvar(7, "BEN-OP-002", alterado));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falha.codigo());
        assertEquals(1, contar("SELECT COUNT(*) FROM beneficio_financeiro WHERE operacao_id = 'BEN-OP-002'"));
        assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'BENEFICIO'"));
    }

    @Test
    void beneficiosConcorrentesComMesmaOperacaoRetornamMesmoRegistro() throws Exception {
        var contrato = salvarContrato();
        var beneficio = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_PROUNI, "Bolsa", new BigDecimal("50.00"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null, "ProUni", null,
                "ProUni", null, false);
        var repositorio = new RepositorioBeneficiosFinanceirosMysql(fonte);
        var inicio = new CountDownLatch(1);
        var preparados = new CountDownLatch(2);
        var executor = Executors.newFixedThreadPool(2);
        var tarefaUm = executor.submit(() -> registrarBeneficioAoMesmoTempo(preparados, inicio,
                repositorio, beneficio));
        var tarefaDois = executor.submit(() -> registrarBeneficioAoMesmoTempo(preparados, inicio,
                repositorio, beneficio));

        try {
            assertTrue(preparados.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            var resultadoUm = tarefaUm.get(20, TimeUnit.SECONDS);
            var resultadoDois = tarefaDois.get(20, TimeUnit.SECONDS);

            assertEquals(resultadoUm.id(), resultadoDois.id());
            assertEquals(1, contar("SELECT COUNT(*) FROM beneficio_financeiro WHERE operacao_id = 'BEN-OP-RACE'"));
            assertEquals(1, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'BENEFICIO' AND entidade_id = " + resultadoUm.id()));
        } finally {
            inicio.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void reverteBeneficioQuandoAuditoriaFalha() throws Exception {
        var contrato = salvarContrato();
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TRIGGER teste_falha_financeiro_auditoria BEFORE INSERT ON financeiro_auditoria FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Falha de teste'");
        }
        var beneficio = new Beneficio(0, contrato.id(), TipoBeneficio.BOLSA_PROUNI, "Bolsa",
                new BigDecimal("50.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                null, "ProUni", null, "ProUni", null, false);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new RepositorioBeneficiosFinanceirosMysql(fonte).salvar(7, "BEN-OP-AUD", beneficio));

        assertEquals(FalhaFinanceiro.Codigo.INDISPONIVEL, falha.codigo());
        assertEquals(0, contar("SELECT COUNT(*) FROM beneficio_financeiro WHERE operacao_id = 'BEN-OP-AUD'"));
        assertEquals(0, contar("SELECT COUNT(*) FROM financeiro_auditoria WHERE entidade = 'BENEFICIO'"));
    }

    private void inserirMulta(long pessoaId, int multaId) throws Exception {
        String sql = "INSERT INTO cobranca(pessoa_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao) VALUES (?, ?, 'MULTA_BIBLIOTECA', '2026-12', '2026-12-20', 30.00, 30.00, 30.00, 'ABERTA')";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, pessoaId);
            comando.setInt(2, multaId);
            comando.executeUpdate();
        }
    }

    private void inserirPagamento(long cobrancaId, String forma, String comprovante, BigDecimal valor)
            throws Exception {
        String sql = "INSERT INTO pagamento(cobranca_id, data_pagamento, valor, forma, comprovante, responsavel_id) VALUES (?, '2026-03-10', ?, ?, ?, 7)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            comando.setBigDecimal(2, valor);
            comando.setString(3, forma);
            comando.setString(4, comprovante);
            comando.executeUpdate();
        }
    }

    private void inserirDocumento(long cobrancaId, String codigoBarras, String natureza,
            String emissao, String vencimento) throws Exception {
        String sql = "INSERT INTO documento_cobranca(cobranca_id, codigo_barras, data_emissao, data_vencimento, valor, natureza) VALUES (?, ?, ?, ?, 100.00, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            comando.setString(2, codigoBarras);
            comando.setString(3, emissao);
            comando.setString(4, vencimento);
            comando.setString(5, natureza);
            comando.executeUpdate();
        }
    }

    private FalhaFinanceiro.Codigo tentarReceber(CountDownLatch preparados, CountDownLatch inicio,
            RepositorioPagamentosMysql repositorio, Pagamento pagamento) {
        try {
            preparados.countDown();
            inicio.await();
            repositorio.salvar(7, pagamento);
            return null;
        } catch (FalhaFinanceiro erro) {
            return erro.codigo();
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            return FalhaFinanceiro.Codigo.INDISPONIVEL;
        }
    }

    private Pagamento registrarAoMesmoTempo(CountDownLatch preparados, CountDownLatch inicio,
            RepositorioPagamentosMysql repositorio, Pagamento pagamento) throws InterruptedException {
        preparados.countDown();
        inicio.await();
        return repositorio.salvar(7, pagamento);
    }

    private Beneficio registrarBeneficioAoMesmoTempo(CountDownLatch preparados, CountDownLatch inicio,
            RepositorioBeneficiosFinanceirosMysql repositorio, Beneficio beneficio) throws InterruptedException {
        preparados.countDown();
        inicio.await();
        return repositorio.salvar(7, "BEN-OP-RACE", beneficio);
    }

    private ContratoFinanceiro salvarContrato() {
        var contrato = new ContratoFinanceiro(0, 42, 104L, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.cargaHoraria(new BigDecimal("12.50")));
        return new RepositorioContratosFinanceirosMysql(fonte).salvar(7, contrato);
    }

    private Cobranca mensalidade(long contratoId, BigDecimal valor) {
        return new Cobranca(0, 42, contratoId, OrigemCobranca.MENSALIDADE, "2026-12",
                LocalDate.of(2026, 12, 20), valor, valor, valor, SituacaoCobranca.ABERTA,
                8, new BigDecimal("12.50"), null);
    }

    private int contar(String sql) throws Exception {
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement();
             var resultado = comando.executeQuery(sql)) {
            resultado.next();
            return resultado.getInt(1);
        }
    }
}
