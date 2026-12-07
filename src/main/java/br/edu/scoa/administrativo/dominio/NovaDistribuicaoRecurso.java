package br.edu.scoa.administrativo.dominio;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record NovaDistribuicaoRecurso(long recursoId, long centroOrigemId, long centroDestinoId,
                                      int quantidade, long solicitanteId, Instant instanteSolicitacaoUtc,
                                      String operacaoSolicitacaoId) {
    public NovaDistribuicaoRecurso {
        operacaoSolicitacaoId = LimiteRecurso.normalizarOperacao(operacaoSolicitacaoId);
        if (recursoId <= 0 || centroOrigemId <= 0 || centroDestinoId <= 0
                || centroOrigemId == centroDestinoId || quantidade <= 0 || solicitanteId <= 0
                || instanteSolicitacaoUtc == null) {
            throw new IllegalArgumentException("Solicitação de distribuição inválida.");
        }
        instanteSolicitacaoUtc = instanteSolicitacaoUtc.truncatedTo(ChronoUnit.MICROS);
    }

    public static NovaDistribuicaoRecurso validar(Recurso recurso, CentroCusto origem, CentroCusto destino,
                                                   LimiteRecurso limite, int quantidade, long solicitanteId,
                                                   Instant instanteUtc, String operacaoId) {
        if (recurso == null || !recurso.estaAtivo()) throw new IllegalArgumentException("Recurso inexistente ou inativo.");
        if (origem == null || !origem.estaAtivo()) throw new IllegalArgumentException("Centro de origem inexistente ou inativo.");
        if (destino == null || !destino.estaAtivo()) throw new IllegalArgumentException("Centro de destino inexistente ou inativo.");
        if (origem.id() == destino.id()) throw new IllegalArgumentException("Centros de custo devem ser distintos.");
        if (limite == null || limite.recursoId() != recurso.id()) throw new IllegalArgumentException("Limite do recurso não configurado.");
        if (quantidade <= 0 || quantidade > limite.quantidadeMaxima()) {
            throw new IllegalArgumentException("Quantidade deve ser positiva e não pode exceder o limite configurado.");
        }
        return new NovaDistribuicaoRecurso(recurso.id(), origem.id(), destino.id(), quantidade,
                solicitanteId, instanteUtc, operacaoId);
    }

    public DistribuicaoRecurso comoDistribuicao(long id) {
        return new DistribuicaoRecurso(id, recursoId, centroOrigemId, centroDestinoId, quantidade,
                EstadoDistribuicaoRecurso.SOLICITADA, solicitanteId, instanteSolicitacaoUtc,
                operacaoSolicitacaoId, null, null, null, null, null, null, null, null);
    }
}
