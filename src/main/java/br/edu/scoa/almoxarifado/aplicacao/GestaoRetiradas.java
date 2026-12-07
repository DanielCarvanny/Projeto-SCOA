package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.RetiradaMaterial;
import java.time.*;
import java.util.List;

public final class GestaoRetiradas {
    private static final ZoneId FUSO_INSTITUCIONAL = ZoneId.of("America/Sao_Paulo");
    private static final int LIMITE_OPERACAO_EXTERNA = 97;
    private final IdentidadeParaMovimentacao identidade; private final ResponsaveisInstitucionais responsaveis; private final RepositorioRetiradas repositorio; private final Clock clock;
    public GestaoRetiradas(IdentidadeParaMovimentacao identidade, ResponsaveisInstitucionais responsaveis, RepositorioRetiradas repositorio, Clock clock) {
        this.identidade=java.util.Objects.requireNonNull(identidade); this.responsaveis=java.util.Objects.requireNonNull(responsaveis); this.repositorio=java.util.Objects.requireNonNull(repositorio); this.clock=java.util.Objects.requireNonNull(clock);
    }
    public RetiradaMaterial retirar(Object sessao,long produto,long responsavel,int quantidade,LocalDate dataRetirada,LocalDate prazo,String origem,String operacaoId) {
        long autor=identidade.exigirCoordenadorAtivo(sessao);
        if (!responsaveis.existe(responsavel)) throw new IllegalArgumentException("Responsável não encontrado.");
        if (quantidade<=0 || dataRetirada==null || prazo==null || prazo.isBefore(dataRetirada)) throw new IllegalArgumentException("Quantidade ou prazo inválido.");
        Instant agora=clock.instant(); LocalDate hoje=agora.atZone(FUSO_INSTITUCIONAL).toLocalDate();
        return repositorio.retirar(produto,responsavel,quantidade,dataRetirada,prazo,autor,agora,origem,normalizarOperacao(operacaoId),hoje);
    }
    public RetiradaMaterial devolver(Object sessao,long retirada,int quantidade,String origem,String operacaoId) {
        long autor=identidade.exigirCoordenadorAtivo(sessao);
        if (quantidade<=0) throw new IllegalArgumentException("Quantidade de devolução inválida.");
        return repositorio.devolver(retirada,quantidade,autor,clock.instant(),origem,normalizarOperacao(operacaoId));
    }

    public List<RetiradaMaterial> listarPendentes(Object sessao) {
        identidade.exigirCoordenadorAtivo(sessao);
        return repositorio.listarPendentes();
    }

    private static String normalizarOperacao(String operacaoId) {
        if (operacaoId == null || operacaoId.trim().isEmpty() || operacaoId.trim().length() > LIMITE_OPERACAO_EXTERNA) {
            throw new IllegalArgumentException("Identificador de operação excede o limite suportado.");
        }
        return operacaoId.trim();
    }
}
