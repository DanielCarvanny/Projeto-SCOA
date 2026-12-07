package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.academico.MemoriaCargaHoraria;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.math.BigDecimal;
import java.time.YearMonth;

public record MemoriaCalculoMensalidade(long contratoId, YearMonth competencia, TipoModalidade modalidade,
        BigDecimal tarifa, BigDecimal valorBase, MemoriaCargaHoraria cargaHoraria) {
    public MemoriaCalculoMensalidade {
        if (contratoId <= 0 || competencia == null || modalidade == null || tarifa == null || valorBase == null
                || tarifa.signum() < 0 || valorBase.signum() < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        tarifa = tarifa.setScale(2, java.math.RoundingMode.HALF_UP);
        valorBase = valorBase.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
