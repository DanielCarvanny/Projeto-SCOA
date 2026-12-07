package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.Pagamento;
import java.util.List;

public final class ConsultarPagamentos {
    private final RepositorioPagamentos repositorio;
    private final AcessoFinanceiro acesso;

    public ConsultarPagamentos(RepositorioPagamentos repositorio, AcessoFinanceiro acesso) {
        this.repositorio = java.util.Objects.requireNonNull(repositorio);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public List<Pagamento> executar(long usuarioId, long cobrancaId) {
        if (usuarioId <= 0 || cobrancaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var cobranca = repositorio.consultarCobranca(cobrancaId)
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeConsultarCobrancas(usuarioId, cobranca.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return List.copyOf(repositorio.listarPorCobranca(cobrancaId));
    }
}
