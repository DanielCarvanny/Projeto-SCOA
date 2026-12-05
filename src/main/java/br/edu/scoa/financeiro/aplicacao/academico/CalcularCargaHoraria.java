package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class CalcularCargaHoraria {
    public MemoriaCargaHoraria executar(List<InscricaoValidaFinanceira> inscricoes) {
        if (inscricoes == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var validas = new ArrayList<InscricaoValidaFinanceira>();
        var ids = new HashSet<Long>();
        int cargaTotal = 0;
        try {
            for (var inscricao : inscricoes) {
                if (inscricao == null) {
                    throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
                }
                if (inscricao.situacao() == SituacaoInscricaoFinanceira.ATIVA) {
                    if (!ids.add(inscricao.inscricaoId())) {
                        throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
                    }
                    cargaTotal = Math.addExact(cargaTotal, inscricao.cargaHoraria());
                    validas.add(inscricao);
                }
            }
        } catch (ArithmeticException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        validas.sort(java.util.Comparator.comparingLong(InscricaoValidaFinanceira::inscricaoId));
        return new MemoriaCargaHoraria(cargaTotal, validas);
    }
}
