package br.edu.scoa.financeiro.aplicacao.cobrancas;

public interface AcessoGerarCobrancaMensal {
    boolean podeGerarCobranca(long usuarioId, long pessoaId);
}
