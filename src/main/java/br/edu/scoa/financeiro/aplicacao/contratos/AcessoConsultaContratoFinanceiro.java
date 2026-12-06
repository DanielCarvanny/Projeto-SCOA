package br.edu.scoa.financeiro.aplicacao.contratos;

public interface AcessoConsultaContratoFinanceiro {
    boolean podeConsultarContrato(long usuarioId, long pessoaId);
}
