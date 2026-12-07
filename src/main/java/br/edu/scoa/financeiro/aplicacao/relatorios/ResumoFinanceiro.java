package br.edu.scoa.financeiro.aplicacao.relatorios;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ResumoFinanceiro(long pessoaId, LocalDate vencimentoInicio, LocalDate vencimentoFim,
        LocalDate recebimentoInicio, LocalDate recebimentoFim, BigDecimal saldoEmAberto,
        BigDecimal totalRecebido) {
    public ResumoFinanceiro {
        if (pessoaId <= 0 || vencimentoInicio == null || vencimentoFim == null || recebimentoInicio == null
                || recebimentoFim == null || vencimentoFim.isBefore(vencimentoInicio)
                || recebimentoFim.isBefore(recebimentoInicio) || saldoEmAberto == null || totalRecebido == null
                || saldoEmAberto.signum() < 0 || totalRecebido.signum() < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        saldoEmAberto = saldoEmAberto.setScale(2, java.math.RoundingMode.HALF_UP);
        totalRecebido = totalRecebido.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
