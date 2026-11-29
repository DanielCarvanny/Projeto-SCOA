package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.CompetenciaFolha;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.Funcionario;
import br.edu.scoa.administrativo.dominio.TipoVinculoFuncionario;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GestaoRelatoriosAdministrativosTest {
    private static final Object SESSAO = new Object();

    @Test
    void filtrosDeFuncionarioEAutorizacaoDeCoordenador() {
        var repositorio = new RepositorioFalso();
        var gestao = new GestaoRelatoriosAdministrativos(new IdentidadeFalsa(true), repositorio);

        var relatorio = gestao.funcionarios(SESSAO, 7, false);
        assertEquals(7, relatorio.centroCustoId());
        assertEquals(1, relatorio.totalInativos());
        assertEquals(Boolean.FALSE, repositorio.filtroAtivo);
        var bloqueado = new GestaoRelatoriosAdministrativos(new IdentidadeFalsa(false), repositorio);
        assertThrows(SecurityException.class, () -> bloqueado.funcionarios(SESSAO, 7, null));
        assertThrows(SecurityException.class, () -> bloqueado.distribuicoes(SESSAO, 7, null, null, null, null));
        assertThrows(SecurityException.class, () -> bloqueado.folha(SESSAO,
                new CompetenciaFolha(YearMonth.of(2026, 11)), 7));
    }

    @Test
    void filtrosDeDistribuicaoValidamPeriodoECentroSemMovimentoRetornaZeros() {
        var repositorio = new RepositorioFalso();
        var gestao = new GestaoRelatoriosAdministrativos(new IdentidadeFalsa(true), repositorio);
        var desde = LocalDate.of(2026, 11, 1);
        var ate = LocalDate.of(2026, 11, 30);
        var vazio = gestao.distribuicoes(SESSAO, 7, null, null, desde, ate);
        assertEquals(0, vazio.totalSolicitacoes());
        assertEquals(0, vazio.quantidadeEfetivamenteDistribuida());
        assertEquals(4, vazio.totaisPorEstado().size());
        assertTrue(vazio.totaisPorEstado().values().stream().allMatch(t -> t.solicitacoes() == 0));
        assertThrows(IllegalArgumentException.class,
                () -> gestao.distribuicoes(SESSAO, 7, null, null, ate, desde));
        assertThrows(IllegalArgumentException.class,
                () -> gestao.distribuicoes(SESSAO, 700, null, null, null, null));
    }

    @Test
    void filtrosDeDistribuicaoSaoEncaminhadosESeparadosPorEstado() {
        var repositorio = new RepositorioFalso();
        repositorio.comDistribuicoes = true;
        var gestao = new GestaoRelatoriosAdministrativos(new IdentidadeFalsa(true), repositorio);
        var inicio = LocalDate.of(2026, 11, 1);
        var fim = LocalDate.of(2026, 11, 30);
        var relatorio = gestao.distribuicoes(SESSAO, 7, EstadoDistribuicaoRecurso.EXECUTADA,
                "Equipamento", inicio, fim);
        assertEquals(EstadoDistribuicaoRecurso.EXECUTADA, repositorio.estado);
        assertEquals("Equipamento", repositorio.categoria);
        assertEquals(inicio, repositorio.desde);
        assertEquals(fim, repositorio.ate);
        assertEquals(1, relatorio.totaisPorEstado().get(EstadoDistribuicaoRecurso.EXECUTADA).solicitacoes());
        assertEquals(3, relatorio.quantidadeEfetivamenteDistribuida());
        assertEquals("Equipamento", relatorio.distribuicoes().getFirst().categoriaRecurso());
        assertEquals(1, relatorio.distribuicoes().getFirst().decisorId());
        assertEquals(1, relatorio.distribuicoes().getFirst().executorId());
    }

    @Test
    void folhaUsaValoresDecimaisERejeitaCompetenciaNaoValidada() {
        var gestao = new GestaoRelatoriosAdministrativos(new IdentidadeFalsa(true), new RepositorioFalso());
        var competencia = new CompetenciaFolha(YearMonth.of(2026, 11));
        var relatorio = gestao.folha(SESSAO, competencia, 7);
        assertEquals(1, relatorio.versaoAtiva());
        assertEquals(new BigDecimal("100.10"), relatorio.totalBruto());
        assertEquals(new BigDecimal("10.01"), relatorio.totalDescontos());
        assertEquals(new BigDecimal("90.09"), relatorio.totalLiquido());
        assertThrows(IllegalArgumentException.class, () -> new GestaoRelatoriosAdministrativos(
                new IdentidadeFalsa(true), new RepositorioFalso() {
                    @Override public Optional<RelatorioFolhaCentro> folhaValidada(CompetenciaFolha c, long id) {
                        return Optional.empty();
                    }
                }).folha(SESSAO, competencia, 7));
    }

    @Test
    void dtoRejeitaAgregadosMonetariosDivergentes() {
        var comp = new CompetenciaFolha(YearMonth.of(2026, 11));
        var item = new RelatorioFolhaCentro.Item(1, 2, new BigDecimal("10.00"),
                new BigDecimal("1.00"), new BigDecimal("9.00"));
        assertThrows(IllegalArgumentException.class, () -> new RelatorioFolhaCentro(7, comp, 9,
                1, List.of(item), new BigDecimal("11.00"), new BigDecimal("1.00"), new BigDecimal("9.00")));
    }

    private static final class IdentidadeFalsa implements br.edu.scoa.administrativo.aplicacao.IdentidadeParaAdministrativo {
        private final boolean coordenador;
        private IdentidadeFalsa(boolean coordenador) { this.coordenador = coordenador; }
        @Override public SessaoAdministrativa exigirContaAtiva(Object sessao) { return new SessaoAdministrativa(1, 2); }
        @Override public SessaoAdministrativa exigirCoordenadorAtivo(Object sessao) {
            if (!coordenador) throw new SecurityException("Somente coordenador ativo.");
            return new SessaoAdministrativa(1, 2);
        }
        @Override public boolean pessoaExiste(Object sessao, long pessoaId) { return true; }
    }

    private static class RepositorioFalso implements RepositorioRelatoriosAdministrativos {
        private Boolean filtroAtivo;
        private EstadoDistribuicaoRecurso estado;
        private String categoria;
        private LocalDate desde;
        private LocalDate ate;
        private boolean comDistribuicoes;

        @Override public boolean centroCustoExiste(long id) { return id == 7; }
        @Override public RelatorioFuncionariosCentro funcionarios(long centroId, Boolean ativos) {
            filtroAtivo = ativos;
            var itens = ativos == null || !ativos
                    ? List.of(new Funcionario(2, 3, centroId, false, TipoVinculoFuncionario.EFETIVO)) : List.<Funcionario>of();
            return new RelatorioFuncionariosCentro(centroId, itens, 0, itens.size());
        }
        @Override public RelatorioDistribuicoesCentro distribuicoes(long centroId, EstadoDistribuicaoRecurso estado,
                                                                    String categoria, LocalDate desde, LocalDate ate) {
            this.estado = estado; this.categoria = categoria; this.desde = desde; this.ate = ate;
            var totais = new java.util.EnumMap<EstadoDistribuicaoRecurso, RelatorioDistribuicoesCentro.TotaisEstado>(EstadoDistribuicaoRecurso.class);
            for (var e : EstadoDistribuicaoRecurso.values()) totais.put(e, new RelatorioDistribuicoesCentro.TotaisEstado(0, 0));
            long total = 0, executado = 0;
            var itens = List.<RelatorioDistribuicoesCentro.Item>of();
            if (comDistribuicoes && (estado == null || estado == EstadoDistribuicaoRecurso.EXECUTADA)) {
                totais.put(EstadoDistribuicaoRecurso.EXECUTADA, new RelatorioDistribuicoesCentro.TotaisEstado(1, 3));
                total = 1; executado = 3;
                itens = List.of(new RelatorioDistribuicoesCentro.Item(1, 2, "EQ-1", "Projetor",
                        categoria == null ? "Equipamento" : categoria, 7, 8, 3,
                        EstadoDistribuicaoRecurso.EXECUTADA, 1, Instant.parse("2026-11-10T10:00:00Z"),
                        1L, Instant.parse("2026-11-10T10:01:00Z"), EstadoDistribuicaoRecurso.APROVADA,
                        "Aprovado", 1L, Instant.parse("2026-11-10T10:02:00Z")));
            }
            return new RelatorioDistribuicoesCentro(centroId, desde, ate, estado, categoria, totais, total, executado, itens);
        }
        @Override public Optional<RelatorioFolhaCentro> folhaValidada(CompetenciaFolha comp, long centroId) {
            var item = new RelatorioFolhaCentro.Item(1, 2, new BigDecimal("100.10"),
                    new BigDecimal("10.01"), new BigDecimal("90.09"));
            return Optional.of(new RelatorioFolhaCentro(centroId, comp, 9, 1, List.of(item),
                    item.bruto(), item.descontos(), item.liquido()));
        }
    }
}
