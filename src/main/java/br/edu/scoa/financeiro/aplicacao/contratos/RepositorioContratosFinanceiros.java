package br.edu.scoa.financeiro.aplicacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;

public interface RepositorioContratosFinanceiros {
    ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato);
}
