package br.edu.scoa.financeiro.aplicacao.contratos;

public interface AcessoContratosFinanceiros {
    boolean podeRegistrarContrato(long usuarioId, long pessoaId);
}
