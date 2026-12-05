package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public record InscricaoValidaFinanceira(long inscricaoId, long matriculaId, long periodoId, long alunoId,
        long disciplinaId, int cargaHoraria, SituacaoInscricaoFinanceira situacao, long versao) {
    public InscricaoValidaFinanceira {
        if (inscricaoId <= 0 || matriculaId <= 0 || periodoId <= 0 || alunoId <= 0 || disciplinaId <= 0
                || cargaHoraria < 0 || situacao == null || versao <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
