package br.edu.scoa.financeiro.aplicacao.beneficios;

public interface AcessoBeneficiosFinanceiros {
    boolean podeGerirBeneficios(long usuarioId, long pessoaId);
}
