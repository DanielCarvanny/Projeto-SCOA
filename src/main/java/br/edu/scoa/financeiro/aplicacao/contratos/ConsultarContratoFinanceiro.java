package br.edu.scoa.financeiro.aplicacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public final class ConsultarContratoFinanceiro {
    private final RepositorioContratosFinanceiros repositorio;
    private final AcessoConsultaContratoFinanceiro acesso;

    public ConsultarContratoFinanceiro(RepositorioContratosFinanceiros repositorio,
            AcessoConsultaContratoFinanceiro acesso) {
        this.repositorio = java.util.Objects.requireNonNull(repositorio);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public ContratoFinanceiro executar(long usuarioId, long contratoId) {
        if (usuarioId <= 0 || contratoId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var contrato = repositorio.consultar(contratoId)
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeConsultarContrato(usuarioId, contrato.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return contrato;
    }
}
