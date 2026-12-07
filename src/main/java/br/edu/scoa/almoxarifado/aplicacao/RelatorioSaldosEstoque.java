package br.edu.scoa.almoxarifado.aplicacao;

import java.util.List;

public record RelatorioSaldosEstoque(List<LinhaRelatorioSaldo> produtos) {
    public RelatorioSaldosEstoque { produtos = List.copyOf(produtos); }
    public long totalProdutos() { return produtos.size(); }
    public long produtosReconciliados() { return produtos.stream().filter(LinhaRelatorioSaldo::reconciliado).count(); }
    public long produtosDivergentes() { return totalProdutos() - produtosReconciliados(); }
    public long saldoTotalPersistido() { return produtos.stream().mapToLong(LinhaRelatorioSaldo::saldoPersistido).sum(); }
}
