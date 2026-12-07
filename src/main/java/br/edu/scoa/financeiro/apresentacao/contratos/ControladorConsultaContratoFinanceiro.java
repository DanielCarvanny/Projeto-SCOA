package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.aplicacao.contratos.ConsultarContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public final class ControladorConsultaContratoFinanceiro {
    private final ConsultarContratoFinanceiro consultar;
    private final long usuarioId;

    public ControladorConsultaContratoFinanceiro(ConsultarContratoFinanceiro consultar, long usuarioId) {
        this.consultar = java.util.Objects.requireNonNull(consultar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public ContratoFinanceiro consultar(String contratoId) {
        if (contratoId == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            return consultar.executar(usuarioId, Long.parseLong(contratoId.trim()));
        } catch (NumberFormatException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
