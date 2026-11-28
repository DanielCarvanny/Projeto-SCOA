package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.AlertaEstoque;
import br.edu.scoa.almoxarifado.dominio.SituacaoEstoque;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;

public record LinhaRelatorioSaldo(long produtoId, String produto, TipoProduto tipo,
                                  int saldoPersistido, int estoqueMinimo, int estoqueMaximo,
                                  long totalEntradas, long totalSaidas) {
    public LinhaRelatorioSaldo {
        if (produtoId <= 0 || produto == null || produto.isBlank() || tipo == null || saldoPersistido < 0
                || estoqueMinimo < 0 || estoqueMaximo < estoqueMinimo || totalEntradas < 0 || totalSaidas < 0) {
            throw new IllegalArgumentException("Linha de relatório de saldo inválida.");
        }
    }

    public long saldoCalculadoPelasMovimentacoes() { return totalEntradas - totalSaidas; }
    public long divergencia() { return saldoPersistido - saldoCalculadoPelasMovimentacoes(); }
    public boolean reconciliado() { return divergencia() == 0; }
    public AlertaEstoque alerta() {
        return SituacaoEstoque.calcularAlerta(saldoPersistido, estoqueMinimo, estoqueMaximo);
    }
}
