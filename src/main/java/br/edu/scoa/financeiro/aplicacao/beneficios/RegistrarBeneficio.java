package br.edu.scoa.financeiro.aplicacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public final class RegistrarBeneficio {
    private final RepositorioContratosFinanceiros contratos;
    private final RepositorioBeneficiosFinanceiros beneficios;
    private final AcessoBeneficiosFinanceiros acesso;

    public RegistrarBeneficio(RepositorioContratosFinanceiros contratos,
            RepositorioBeneficiosFinanceiros beneficios, AcessoBeneficiosFinanceiros acesso) {
        this.contratos = java.util.Objects.requireNonNull(contratos);
        this.beneficios = java.util.Objects.requireNonNull(beneficios);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public Beneficio executar(long usuarioId, String operacaoId, Beneficio beneficio) {
        if (usuarioId <= 0 || beneficio == null || operacaoId == null || operacaoId.isBlank()
                || operacaoId.trim().length() > 120) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var contrato = contratos.consultar(beneficio.contratoId())
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeGerirBeneficios(usuarioId, contrato.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return beneficios.salvar(usuarioId, operacaoId.trim(), beneficio);
    }
}
