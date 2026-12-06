package br.edu.scoa.financeiro.aplicacao.cobrancas;

public interface AcessoRegistrarPagamento {
    boolean podeRegistrarPagamento(long usuarioId, long pessoaId);
}
