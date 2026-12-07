package br.edu.scoa.financeiro.apresentacao.relatorios;

import br.edu.scoa.financeiro.aplicacao.relatorios.ConsultarRelatorioFinanceiro;
import br.edu.scoa.financeiro.aplicacao.relatorios.ResumoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class ControladorRelatorioFinanceiro {
    private final ConsultarRelatorioFinanceiro consultar;
    private final long usuarioId;

    public ControladorRelatorioFinanceiro(ConsultarRelatorioFinanceiro consultar, long usuarioId) {
        this.consultar = java.util.Objects.requireNonNull(consultar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public ResumoFinanceiro consultar(String pessoaId, String vencimentoInicio, String vencimentoFim,
            String recebimentoInicio, String recebimentoFim) {
        if (pessoaId == null || vencimentoInicio == null || vencimentoFim == null || recebimentoInicio == null
                || recebimentoFim == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            return consultar.executar(usuarioId, Long.parseLong(pessoaId.trim()),
                    LocalDate.parse(vencimentoInicio.trim()), LocalDate.parse(vencimentoFim.trim()),
                    LocalDate.parse(recebimentoInicio.trim()), LocalDate.parse(recebimentoFim.trim()));
        } catch (NumberFormatException | DateTimeParseException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
