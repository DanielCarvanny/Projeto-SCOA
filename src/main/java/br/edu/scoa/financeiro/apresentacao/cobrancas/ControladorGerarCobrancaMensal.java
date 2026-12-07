package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.GerarCobrancaMensal;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

public final class ControladorGerarCobrancaMensal {
    private final GerarCobrancaMensal gerar;
    private final long usuarioId;

    public ControladorGerarCobrancaMensal(GerarCobrancaMensal gerar, long usuarioId) {
        this.gerar = java.util.Objects.requireNonNull(gerar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public Cobranca registrar(String contratoId, String competencia, String vencimento,
            String matriculaId, String periodoId) {
        if (contratoId == null || competencia == null || vencimento == null || matriculaId == null
                || periodoId == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            var matricula = matriculaId.isBlank() ? null : Long.valueOf(matriculaId.trim());
            var periodo = periodoId.isBlank() ? null : Long.valueOf(periodoId.trim());
            return gerar.executar(usuarioId, Long.parseLong(contratoId.trim()),
                    YearMonth.parse(competencia.trim()), LocalDate.parse(vencimento.trim()), matricula, periodo);
        } catch (NumberFormatException | DateTimeParseException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
