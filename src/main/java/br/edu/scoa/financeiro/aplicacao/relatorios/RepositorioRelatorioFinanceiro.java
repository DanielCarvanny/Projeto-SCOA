package br.edu.scoa.financeiro.aplicacao.relatorios;

import java.time.LocalDate;

public interface RepositorioRelatorioFinanceiro {
    ResumoFinanceiro consultar(long pessoaId, LocalDate vencimentoInicio, LocalDate vencimentoFim,
            LocalDate recebimentoInicio, LocalDate recebimentoFim);
}
