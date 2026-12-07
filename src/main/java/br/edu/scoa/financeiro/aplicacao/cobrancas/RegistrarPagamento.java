package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.Pagamento;

public final class RegistrarPagamento {
    private final RepositorioPagamentos repositorio;
    private final AcessoRegistrarPagamento acesso;

    public RegistrarPagamento(RepositorioPagamentos repositorio, AcessoRegistrarPagamento acesso) {
        this.repositorio = java.util.Objects.requireNonNull(repositorio);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public Pagamento executar(long usuarioId, Pagamento pagamento) {
        if (usuarioId <= 0 || pagamento == null || pagamento.responsavelId() != usuarioId) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var cobranca = repositorio.consultarCobranca(pagamento.cobrancaId())
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeRegistrarPagamento(usuarioId, cobranca.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return repositorio.salvar(usuarioId, pagamento);
    }
}
