package br.edu.scoa.financeiro.aplicacao.relatorios;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.time.LocalDate;

public final class ConsultarRelatorioFinanceiro {
    private final RepositorioRelatorioFinanceiro repositorio;
    private final AcessoFinanceiro acesso;

    public ConsultarRelatorioFinanceiro(RepositorioRelatorioFinanceiro repositorio, AcessoFinanceiro acesso) {
        this.repositorio = java.util.Objects.requireNonNull(repositorio);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public ResumoFinanceiro executar(long usuarioId, long pessoaId, LocalDate vencimentoInicio,
            LocalDate vencimentoFim, LocalDate recebimentoInicio, LocalDate recebimentoFim) {
        if (usuarioId <= 0 || pessoaId <= 0 || vencimentoInicio == null || vencimentoFim == null
                || recebimentoInicio == null || recebimentoFim == null
                || vencimentoFim.isBefore(vencimentoInicio) || recebimentoFim.isBefore(recebimentoInicio)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        if (!acesso.podeConsultarCobrancas(usuarioId, pessoaId)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return repositorio.consultar(pessoaId, vencimentoInicio, vencimentoFim, recebimentoInicio, recebimentoFim);
    }
}
