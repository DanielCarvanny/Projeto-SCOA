package br.edu.scoa.financeiro.aplicacao.beneficios;

import br.edu.scoa.financeiro.dominio.Beneficio;

public interface RepositorioBeneficiosFinanceiros {
    Beneficio salvar(long usuarioId, String operacaoId, Beneficio beneficio);
}
