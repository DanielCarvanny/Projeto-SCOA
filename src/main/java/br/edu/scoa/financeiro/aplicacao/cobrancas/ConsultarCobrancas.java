package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.List;

public final class ConsultarCobrancas {
    private final RepositorioCobrancas repositorio;
    private final AcessoFinanceiro acesso;

    public ConsultarCobrancas(RepositorioCobrancas repositorio, AcessoFinanceiro acesso) {
        this.repositorio = repositorio;
        this.acesso = acesso;
    }

    public List<Cobranca> executar(long usuarioId, long pessoaId) {
        if (usuarioId <= 0 || pessoaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        if (!acesso.podeConsultarCobrancas(usuarioId, pessoaId)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return List.copyOf(repositorio.listarPorPessoa(pessoaId));
    }
}
