package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.BaixaBem;
import br.edu.scoa.almoxarifado.dominio.BemPatrimonial;
import br.edu.scoa.almoxarifado.dominio.SituacaoBem;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;
import br.edu.scoa.almoxarifado.dominio.TransferenciaBem;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

public final class GestaoPatrimonio {
    private final IdentidadeParaMovimentacao identidade;
    private final SetoresInstitucionais setores;
    private final RepositorioPatrimonio repositorio;
    private final Clock relogio;

    public GestaoPatrimonio(IdentidadeParaMovimentacao identidade, SetoresInstitucionais setores,
                            RepositorioPatrimonio repositorio, Clock relogio) {
        this.identidade = Objects.requireNonNull(identidade);
        this.setores = Objects.requireNonNull(setores);
        this.repositorio = Objects.requireNonNull(repositorio);
        this.relogio = Objects.requireNonNull(relogio);
    }

    public BemPatrimonial tombar(Object sessao, long produtoId, String numeroTombo,
                                 long setorId, String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao);
        String tombo = BemPatrimonial.normalizarTombo(numeroTombo);
        String operacaoNormalizada = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        var anterior = repositorio.consultarBemPorOperacao(operacaoNormalizada);
        if (anterior.isPresent()) {
            BemPatrimonial existente = anterior.get();
            if (existente.produtoId() != produtoId || !existente.numeroTombo().equals(tombo)
                    || existente.setorId() != setorId || existente.usuarioAutorId() != autor
                    || !existente.origem().equals(BemPatrimonial.normalizar(origem, 120, "origem"))) {
                throw new IllegalStateException("Operação de tombamento reutilizada com dados diferentes.");
            }
            return existente;
        }
        exigirSetorAtivo(setorId);
        return repositorio.tombar(produtoId, tombo, setorId, autor, relogio.instant(), origem, operacaoNormalizada);
    }

    public BemPatrimonial consultarBem(long bemId) {
        return repositorio.consultarBem(bemId)
                .orElseThrow(() -> new IllegalArgumentException("Bem patrimonial não encontrado."));
    }

    public List<BemPatrimonial> listarBensPorSetor(long setorId) {
        return repositorio.listarBensPorSetor(setorId);
    }

    public TransferenciaBem transferir(Object sessao, long bemId, long setorDestinoId, String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao);
        String operacaoNormalizada = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        var anterior = repositorio.consultarTransferenciaPorOperacao(operacaoNormalizada);
        if (anterior.isPresent()) {
            TransferenciaBem existente = anterior.get();
            if (existente.bemId() != bemId || existente.setorDestinoId() != setorDestinoId
                    || existente.usuarioAutorId() != autor
                    || !existente.origem().equals(BemPatrimonial.normalizar(origem, 120, "origem"))) {
                throw new IllegalStateException("Operação de transferência reutilizada com dados diferentes.");
            }
            return existente;
        }
        BemPatrimonial bem = consultarBem(bemId);
        if (bem.situacao() != SituacaoBem.DISPONIVEL) throw new IllegalStateException("Bem baixado não pode ser transferido.");
        if (bem.setorId() == setorDestinoId) throw new IllegalArgumentException("O bem já pertence ao setor de destino.");
        exigirSetorAtivo(setorDestinoId);
        return repositorio.transferir(bemId, setorDestinoId, autor, relogio.instant(), origem, operacaoNormalizada);
    }

    public List<TransferenciaBem> historicoTransferencias(long bemId) {
        consultarBem(bemId);
        return repositorio.historicoTransferencias(bemId);
    }

    public List<TransferenciaBem> historicoTransferenciasDoSetor(long setorId) {
        return repositorio.historicoTransferenciasDoSetor(setorId);
    }

    public BaixaBem baixar(Object sessao, long bemId, String justificativa, String origem, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao);
        String operacaoNormalizada = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        String justificativaNormalizada = justificativa == null ? "" : justificativa.trim();
        var anterior = repositorio.consultarBaixaPorOperacao(operacaoNormalizada);
        if (anterior.isPresent()) {
            BaixaBem existente = anterior.get();
            if (existente.bemId() != bemId || !existente.justificativa().equals(justificativaNormalizada)
                    || existente.usuarioAutorId() != autor
                    || !existente.origem().equals(BemPatrimonial.normalizar(origem, 120, "origem"))) {
                throw new IllegalStateException("Operação de baixa reutilizada com dados diferentes.");
            }
            return existente;
        }
        BemPatrimonial bem = consultarBem(bemId);
        if (bem.situacao() != SituacaoBem.DISPONIVEL) throw new IllegalStateException("Bem já está baixado.");
        BaixaBem validacao = new BaixaBem(0, bemId, justificativaNormalizada, autor, relogio.instant(), origem, operacaoNormalizada);
        return repositorio.baixar(bemId, validacao.justificativa(), autor, validacao.instanteUtc(), origem, operacaoNormalizada);
    }

    private void exigirSetorAtivo(long setorId) {
        if (setorId <= 0) throw new IllegalArgumentException("Setor inválido.");
        var setor = setores.consultar(setorId).orElseThrow(() -> new IllegalArgumentException("Setor não encontrado."));
        if (!setor.estaAtivo()) throw new IllegalArgumentException("Setor inativo.");
    }
}
