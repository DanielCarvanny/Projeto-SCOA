package br.edu.scoa.financeiro.aplicacao.cobrancas;

public interface AcessoFinanceiro {
    boolean podeConsultarCobrancas(long usuarioId, long pessoaId);
}
