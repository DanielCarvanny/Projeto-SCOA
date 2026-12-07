package br.edu.scoa.financeiro.aplicacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public final class RegistrarContratoFinanceiro {
    private final AcessoContratosFinanceiros acesso;
    private final RepositorioContratosFinanceiros repositorio;

    public RegistrarContratoFinanceiro(AcessoContratosFinanceiros acesso, RepositorioContratosFinanceiros repositorio) {
        this.acesso = java.util.Objects.requireNonNull(acesso);
        this.repositorio = java.util.Objects.requireNonNull(repositorio);
    }

    public ContratoFinanceiro executar(long usuarioId, ContratoFinanceiro contrato) {
        if (usuarioId <= 0 || contrato == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        if (!acesso.podeRegistrarContrato(usuarioId, contrato.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return repositorio.salvar(usuarioId, contrato);
    }
}
