package br.edu.scoa.financeiro.aplicacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.List;

public final class ConsultarBeneficiosFinanceiros {
    private final RepositorioContratosFinanceiros contratos;
    private final RepositorioBeneficiosFinanceiros beneficios;
    private final AcessoBeneficiosFinanceiros acesso;

    public ConsultarBeneficiosFinanceiros(RepositorioContratosFinanceiros contratos,
            RepositorioBeneficiosFinanceiros beneficios, AcessoBeneficiosFinanceiros acesso) {
        this.contratos = java.util.Objects.requireNonNull(contratos);
        this.beneficios = java.util.Objects.requireNonNull(beneficios);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public List<Beneficio> executar(long usuarioId, long contratoId) {
        if (usuarioId <= 0 || contratoId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var contrato = contratos.consultar(contratoId)
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeGerirBeneficios(usuarioId, contrato.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return List.copyOf(beneficios.consultarPorContrato(contratoId));
    }
}
