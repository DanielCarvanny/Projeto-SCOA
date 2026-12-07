package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.List;

public record MemoriaCargaHoraria(int cargaHoraria, List<InscricaoValidaFinanceira> inscricoes) {
    public MemoriaCargaHoraria {
        int total = somar(inscricoes);
        inscricoes = List.copyOf(inscricoes);
        if (cargaHoraria < 0 || total != cargaHoraria) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }

    private static int somar(List<InscricaoValidaFinanceira> inscricoes) {
        if (inscricoes == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        int total = 0;
        try {
            for (var inscricao : inscricoes) {
                if (inscricao == null || inscricao.situacao() != SituacaoInscricaoFinanceira.ATIVA) {
                    throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
                }
                total = Math.addExact(total, inscricao.cargaHoraria());
            }
        } catch (ArithmeticException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        return total;
    }
}
