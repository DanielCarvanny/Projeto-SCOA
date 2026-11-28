package br.edu.scoa.almoxarifado.aplicacao;

import java.util.Objects;

/** Consultas de relatório somente de leitura, disponíveis a coordenador ativo. */
public final class RelatoriosEstoque {
    private final IdentidadeParaMovimentacao identidade;
    private final SetoresInstitucionais setores;
    private final RepositorioRelatoriosEstoque repositorio;

    public RelatoriosEstoque(IdentidadeParaMovimentacao identidade, SetoresInstitucionais setores,
                             RepositorioRelatoriosEstoque repositorio) {
        this.identidade = Objects.requireNonNull(identidade);
        this.setores = Objects.requireNonNull(setores);
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    public RelatorioSaldosEstoque saldos(Object sessao) {
        identidade.exigirCoordenadorAtivo(sessao);
        return new RelatorioSaldosEstoque(repositorio.consultarSaldos());
    }

    public java.util.List<MovimentacaoEstoqueRelatorio> movimentacoes(Object sessao,
                                                                       FiltroMovimentacoesEstoque filtro) {
        identidade.exigirCoordenadorAtivo(sessao);
        return repositorio.consultarMovimentacoes(Objects.requireNonNull(filtro));
    }

    public RelatorioBensSetor bensDoSetor(Object sessao, long setorId) {
        identidade.exigirCoordenadorAtivo(sessao);
        if (setorId <= 0) throw new IllegalArgumentException("Setor inválido.");
        SetorParaPatrimonio setor = setores.consultar(setorId)
                .orElseThrow(() -> new IllegalArgumentException("Setor não encontrado."));
        if (!setor.estaAtivo()) throw new IllegalArgumentException("Setor inativo.");
        return new RelatorioBensSetor(setor, repositorio.consultarBensDoSetor(setorId));
    }
}
