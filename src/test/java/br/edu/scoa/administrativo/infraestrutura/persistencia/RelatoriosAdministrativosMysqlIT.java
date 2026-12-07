package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.*;
import br.edu.scoa.administrativo.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RelatoriosAdministrativosMysqlIT {
    private static final Object SESSAO = new Object();
    private static final Instant AGORA = Instant.parse("2026-11-20T12:30:00Z");
    private static ConfiguracaoBanco banco;
    private GestaoAdministrativa cadastros;
    private GestaoDistribuicaoRecursos distribuicoes;
    private GestaoFolha folha;
    private GestaoRelatoriosAdministrativos relatorios;
    private long centroId;
    private long destinoId;
    private long centroVazioId;
    private long funcionarioAtivoId;

    @BeforeAll
    static void migrar() {
        var env = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(env.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(env.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(env.get("SCOA_TEST_USER")))
            throw new IllegalStateException("Exige banco descartável scoa_test.");
        banco = ConfiguracaoBanco.doAmbiente(env, "SCOA_TEST_");
        MigracoesAdministrativo.configurar(banco).migrate();
    }

    @BeforeEach
    void preparar() throws Exception {
        limpar();
        var identidade = new IdentidadeFalsa();
        var repoAdmin = new RepositorioAdministrativoMysql(banco);
        var repoDistribuicoes = new RepositorioDistribuicaoRecursosMysql(banco);
        cadastros = new GestaoAdministrativa(identidade, repoAdmin);
        var setor = cadastros.cadastrarSetor(SESSAO, codigo("S"), "Setor ADM-04", "Dados sintéticos de relatório.");
        var centro = cadastros.cadastrarCentroCusto(SESSAO, codigo("C"), "Centro origem", setor.id());
        var destino = cadastros.cadastrarCentroCusto(SESSAO, codigo("D"), "Centro destino", setor.id());
        var vazio = cadastros.cadastrarCentroCusto(SESSAO, codigo("V"), "Centro sem movimento", setor.id());
        centroId = centro.id(); destinoId = destino.id(); centroVazioId = vazio.id();
        var ativo = cadastros.cadastrarFuncionario(SESSAO, 940001, centroId, TipoVinculoFuncionario.EFETIVO);
        funcionarioAtivoId = ativo.id();
        var inativo = cadastros.cadastrarFuncionario(SESSAO, 940002, centroId, TipoVinculoFuncionario.EFETIVO);
        cadastros.alterarAtivoFuncionario(SESSAO, inativo.id(), false);

        distribuicoes = new GestaoDistribuicaoRecursos(identidade, repoDistribuicoes, Clock.fixed(AGORA, ZoneOffset.UTC));
        relatorios = new GestaoRelatoriosAdministrativos(identidade, new RepositorioRelatoriosAdministrativosMysql(banco));
        folha = new GestaoFolha(identidade, (sessao, pessoaId) -> true, new RepositorioFolhaMysql(banco),
                repoAdmin, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    void funcionariosDistribuicoesFolhaValidadaECentroSemDadosConferemComFontes() throws Exception {
        var funcionarios = relatorios.funcionarios(SESSAO, centroId, null);
        assertEquals(2, funcionarios.funcionarios().size());
        assertEquals(1, funcionarios.totalAtivos());
        assertEquals(1, funcionarios.totalInativos());
        assertEquals(1, relatorios.funcionarios(SESSAO, centroId, true).funcionarios().size());
        assertEquals(1, relatorios.funcionarios(SESSAO, centroId, false).funcionarios().size());

        var equipamento = cadastros.cadastrarRecurso(SESSAO, codigo("R"), "Projetor", "Equipamento");
        distribuicoes.definirLimite(SESSAO, equipamento.id(), 8, "limite-adm04");
        var solicitada = distribuicoes.solicitar(SESSAO, equipamento.id(), centroId, destinoId, 1, "solicitada-adm04");
        var aprovada = distribuicoes.solicitar(SESSAO, equipamento.id(), centroId, destinoId, 2, "aprovada-adm04");
        distribuicoes.aprovar(SESSAO, aprovada.id(), "Aprovada", "decisao-aprovada-adm04");
        var executada = distribuicoes.solicitar(SESSAO, equipamento.id(), centroId, destinoId, 3, "executada-adm04");
        distribuicoes.aprovar(SESSAO, executada.id(), "Aprovada", "decisao-executada-adm04");
        distribuicoes.executar(SESSAO, executada.id(), "execucao-adm04");
        var recusada = distribuicoes.solicitar(SESSAO, equipamento.id(), centroId, destinoId, 4, "recusada-adm04");
        distribuicoes.recusar(SESSAO, recusada.id(), "Recusada", "decisao-recusada-adm04");

        var relatorioDistribuicoes = relatorios.distribuicoes(SESSAO, centroId, null, "Equipamento",
                LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20));
        assertEquals(4, relatorioDistribuicoes.totalSolicitacoes());
        assertEquals(1, relatorioDistribuicoes.totaisPorEstado().get(EstadoDistribuicaoRecurso.SOLICITADA).solicitacoes());
        assertEquals(1, relatorioDistribuicoes.totaisPorEstado().get(EstadoDistribuicaoRecurso.APROVADA).solicitacoes());
        assertEquals(1, relatorioDistribuicoes.totaisPorEstado().get(EstadoDistribuicaoRecurso.RECUSADA).solicitacoes());
        assertEquals(1, relatorioDistribuicoes.totaisPorEstado().get(EstadoDistribuicaoRecurso.EXECUTADA).solicitacoes());
        assertEquals(3, relatorioDistribuicoes.quantidadeEfetivamenteDistribuida());
        assertEquals(3, relatorioDistribuicoes.totaisPorEstado().get(EstadoDistribuicaoRecurso.EXECUTADA).quantidadeSolicitada());
        assertEquals(0, relatorios.distribuicoes(SESSAO, centroVazioId, null, null, null, null).totalSolicitacoes());
        assertEquals(3, relatorios.distribuicoes(SESSAO, destinoId, EstadoDistribuicaoRecurso.EXECUTADA,
                null, null, null).quantidadeEfetivamenteDistribuida());

        prepararParametro(funcionarioAtivoId, "1000.00", "parametro-primeiro-adm04");
        var primeira = folha.calcular(SESSAO, competencia(11), "Fechamento", "calculo-primeiro-adm04");
        folha.registrarRubrica(SESSAO, funcionarioAtivoId, RubricaRemuneratoria.TipoRubrica.ACRESCIMO,
                "ADICIONAL", "Adicional", new BigDecimal("100.10"), LocalDate.of(2026, 11, 1), null,
                "Ato demonstrativo", "rubrica-adm04");
        prepararParametro(inativoFuncionarioId(), "800.00", "parametro-inativo-adm04");
        var ativa = folha.calcular(SESSAO, competencia(11), "Reprocessamento", "calculo-ativo-adm04");
        assertEquals(1, primeira.versao());
        assertEquals(2, ativa.versao());
        assertEquals(1, scalar("SELECT COUNT(*) FROM calculo_folha WHERE competencia='2026-11-01' AND ativo=TRUE"));
        folha.validar(SESSAO, competencia(11), "Validação", "validacao-adm04");

        var folhaCentro = relatorios.folha(SESSAO, competencia(11), centroId);
        assertEquals(ativa.id(), folhaCentro.calculoId());
        assertEquals(2, folhaCentro.versaoAtiva());
        assertEquals(1, folhaCentro.funcionarios().size());
        assertEquals(new BigDecimal("1100.10"), folhaCentro.totalBruto());
        assertEquals(new BigDecimal("0.00"), folhaCentro.totalDescontos());
        assertEquals(new BigDecimal("1100.10"), folhaCentro.totalLiquido());
        assertEquals(new BigDecimal("1100.10"), scalarDecimal("SELECT SUM(r.bruto) FROM resultado_folha_funcionario r JOIN funcionario f ON f.id=r.funcionario_id WHERE r.calculo_id=" + ativa.id() + " AND r.elegivel=TRUE AND f.centro_custo_id=" + centroId));
        var folhaSemDados = relatorios.folha(SESSAO, competencia(11), centroVazioId);
        assertTrue(folhaSemDados.funcionarios().isEmpty());
        assertEquals(new BigDecimal("0.00"), folhaSemDados.totalLiquido());

        folha.calcular(SESSAO, competencia(12), "Competência aberta", "calculo-nao-validado-adm04");
        assertThrows(IllegalArgumentException.class, () -> relatorios.folha(SESSAO, competencia(12), centroId));
        assertEquals(0, scalar("SELECT COUNT(*) FROM validacao_folha WHERE competencia='2026-12-01'"));
        assertEquals(0, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE centro_origem_id=" + centroVazioId + " OR centro_destino_id=" + centroVazioId));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE estado='EXECUTADA' AND id=" + executada.id()));
        assertEquals(1, scalar("SELECT COUNT(*) FROM distribuicao_recurso WHERE id=" + solicitada.id() + " AND estado='SOLICITADA'"));
    }

    @Test
    void filtroDePeriodoSemCorrespondenciaRetornaZerosESomenteCoordenadorConsulta() {
        var vazio = relatorios.distribuicoes(SESSAO, centroId, null, null,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));
        assertEquals(0, vazio.totalSolicitacoes());
        assertEquals(0, vazio.quantidadeEfetivamenteDistribuida());
        var semAcesso = new GestaoRelatoriosAdministrativos(new IdentidadeFalsa(false),
                new RepositorioRelatoriosAdministrativosMysql(banco));
        assertThrows(SecurityException.class, () -> semAcesso.funcionarios(SESSAO, centroId, null));
        assertThrows(SecurityException.class, () -> semAcesso.distribuicoes(SESSAO, centroId, null, null, null, null));
        assertThrows(SecurityException.class, () -> semAcesso.folha(SESSAO, competencia(11), centroId));
    }

    private void prepararParametro(long funcionarioId, String valor, String operacao) {
        folha.definirParametro(SESSAO, funcionarioId, new BigDecimal(valor), LocalDate.of(2026, 1, 1), null,
                "Parâmetro demonstrativo", operacao);
    }

    private long inativoFuncionarioId() {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id FROM funcionario WHERE pessoa_id=940002")) {
            try (var r = q.executeQuery()) { assertTrue(r.next()); return r.getLong(1); }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private void limpar() throws Exception {
        try (var c = banco.abrir(); var q = c.createStatement()) {
            assertEquals("scoa_test", c.getCatalog());
            q.executeUpdate("DELETE FROM operacao_distribuicao");
            q.executeUpdate("DELETE FROM distribuicao_recurso");
            q.executeUpdate("DELETE FROM limite_recurso");
            q.executeUpdate("DELETE FROM emissao_folha");
            q.executeUpdate("DELETE FROM validacao_folha");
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
    }

    private int scalar(String sql) {
        try (var c = banco.abrir(); var q = c.createStatement(); var r = q.executeQuery(sql)) {
            assertTrue(r.next()); return r.getInt(1);
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private BigDecimal scalarDecimal(String sql) {
        try (var c = banco.abrir(); var q = c.createStatement(); var r = q.executeQuery(sql)) {
            assertTrue(r.next()); return r.getBigDecimal(1);
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private static CompetenciaFolha competencia(int mes) { return new CompetenciaFolha(YearMonth.of(2026, mes)); }
    private static String codigo(String prefixo) { return prefixo + UUID.randomUUID().toString().replace("-", ""); }

    private static final class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        private final boolean coordenador;
        private IdentidadeFalsa() { this(true); }
        private IdentidadeFalsa(boolean coordenador) { this.coordenador = coordenador; }
        @Override public SessaoAdministrativa exigirContaAtiva(Object sessao) { return new SessaoAdministrativa(700, 940001); }
        @Override public SessaoAdministrativa exigirCoordenadorAtivo(Object sessao) {
            if (!coordenador) throw new SecurityException("Somente coordenador ativo.");
            return new SessaoAdministrativa(700, 940001);
        }
        @Override public boolean pessoaExiste(Object sessao, long pessoaId) { return true; }
    }
}
