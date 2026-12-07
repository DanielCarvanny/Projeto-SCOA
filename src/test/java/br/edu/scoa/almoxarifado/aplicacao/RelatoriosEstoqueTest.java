package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.AlertaEstoque;
import br.edu.scoa.almoxarifado.dominio.BemPatrimonial;
import br.edu.scoa.almoxarifado.dominio.SituacaoBem;
import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;
import br.edu.scoa.almoxarifado.dominio.TransferenciaBem;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RelatoriosEstoqueTest {
    @Test
    void calculaReconciliacaoAlertaDivergenciaETotais() {
        var ok = new LinhaRelatorioSaldo(1, "Papel", TipoProduto.MATERIAL_CONSUMO,
                8, 5, 10, 12, 4);
        var divergente = new LinhaRelatorioSaldo(2, "Caneta", TipoProduto.MATERIAL_CONSUMO,
                3, 4, 9, 10, 8);
        var acima = new LinhaRelatorioSaldo(3, "Mesa", TipoProduto.MATERIAL_PERMANENTE,
                12, 2, 10, 12, 0);

        assertEquals(AlertaEstoque.NORMAL, ok.alerta());
        assertTrue(ok.reconciliado());
        assertFalse(divergente.reconciliado());
        assertEquals(1, divergente.divergencia());
        assertEquals(AlertaEstoque.ABAIXO_MINIMO, divergente.alerta());
        assertEquals(AlertaEstoque.ACIMA_MAXIMO, acima.alerta());
        var relatorio = new RelatorioSaldosEstoque(List.of(ok, divergente, acima));
        assertEquals(3, relatorio.totalProdutos());
        assertEquals(2, relatorio.produtosReconciliados());
        assertEquals(1, relatorio.produtosDivergentes());
        assertEquals(23, relatorio.saldoTotalPersistido());
    }

    @Test
    void validaFiltroDeMovimentacoesEEncaminhaFiltros() {
        Instant desde = Instant.parse("2026-01-01T00:00:00Z");
        Instant ate = Instant.parse("2026-02-01T00:00:00Z");
        var filtro = new FiltroMovimentacoesEstoque(10L, TipoMovimentacao.SAIDA, desde, ate);
        assertThrows(IllegalArgumentException.class,
                () -> new FiltroMovimentacoesEstoque(0L, null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new FiltroMovimentacoesEstoque(null, null, ate, desde));

        var repo = new RepositorioFalso();
        var relatorios = new RelatoriosEstoque(sessao -> 42, id -> Optional.empty(), repo);
        assertEquals(List.of(), relatorios.movimentacoes("sessao", filtro));
        assertSame(filtro, repo.filtroRecebido);
    }

    @Test
    void calculaTotaisEConfereContinuidadeDoHistoricoPatrimonial() {
        var bemDisponivel = bem(1, 4, SituacaoBem.DISPONIVEL);
        var historico = List.of(
                transferencia(1, 8, 2, 3),
                transferencia(2, 8, 3, 4));
        var bemBaixado = bem(2, 4, SituacaoBem.BAIXADO);
        var relatorio = new RelatorioBensSetor(new SetorParaPatrimonio(4, "D4", "Setor 4", true), List.of(
                new BemPatrimonialComHistorico(bemDisponivel, historico),
                new BemPatrimonialComHistorico(bemBaixado, List.of())));

        assertEquals(2, relatorio.totalBens());
        assertEquals(1, relatorio.totalDisponiveis());
        assertEquals(1, relatorio.totalBaixados());
        assertEquals(2, relatorio.totaisComHistoricoCoerente());
        assertFalse(new BemPatrimonialComHistorico(bemDisponivel,
                List.of(transferencia(1, 8, 2, 3), transferencia(2, 8, 5, 4)))
                .historicoConfereSetorAtual());
        assertFalse(new BemPatrimonialComHistorico(bemDisponivel,
                List.of(transferencia(1, 8, 2, 3))).historicoConfereSetorAtual());
    }

    @Test
    void exigeCoordenadorSetorAtivoEPropagaFalhaDoContrato() {
        var repo = new RepositorioFalso();
        int[] chamadasAutorizacao = {0};
        var relatorios = new RelatoriosEstoque(sessao -> {
            chamadasAutorizacao[0]++;
            if ("negada".equals(sessao)) throw new SecurityException("Acesso negado.");
            return 42;
        }, id -> Optional.of(new SetorParaPatrimonio(id, "S" + id, "Setor", false)), repo);
        assertThrows(SecurityException.class, () -> relatorios.saldos("negada"));
        assertThrows(IllegalArgumentException.class, () -> relatorios.bensDoSetor("ok", 8));
        assertEquals(2, chamadasAutorizacao[0]);

        var falhaContrato = new RelatoriosEstoque(sessao -> 42, id -> {
            throw new IllegalStateException("Catálogo Administrativo indisponível.");
        }, repo);
        assertThrows(IllegalStateException.class, () -> falhaContrato.bensDoSetor("ok", 8));
        var inexistente = new RelatoriosEstoque(sessao -> 42, id -> Optional.empty(), repo);
        assertThrows(IllegalArgumentException.class, () -> inexistente.bensDoSetor("ok", 9));
    }

    private static BemPatrimonial bem(long id, long setorId, SituacaoBem situacao) {
        return new BemPatrimonial(id, 3, "TOMBO" + id, setorId, situacao, 7,
                Instant.parse("2026-01-01T00:00:00Z"), "teste", "op" + id, TipoProduto.MATERIAL_PERMANENTE);
    }

    private static TransferenciaBem transferencia(long id, long bemId, long origem, long destino) {
        return new TransferenciaBem(id, bemId, origem, destino, 7,
                Instant.parse("2026-01-0" + id + "T00:00:00Z"), "teste", "tr" + id);
    }

    private static final class RepositorioFalso implements RepositorioRelatoriosEstoque {
        private FiltroMovimentacoesEstoque filtroRecebido;
        @Override public List<LinhaRelatorioSaldo> consultarSaldos() { return List.of(); }
        @Override public List<MovimentacaoEstoqueRelatorio> consultarMovimentacoes(FiltroMovimentacoesEstoque filtro) {
            filtroRecebido = filtro;
            return List.of();
        }
        @Override public List<BemPatrimonialComHistorico> consultarBensDoSetor(long setorId) { return List.of(); }
    }
}
