package br.edu.scoa.administrativo.dominio;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record DistribuicaoRecurso(long id, long recursoId, long centroOrigemId, long centroDestinoId,
                                  int quantidade, EstadoDistribuicaoRecurso estado, long solicitanteId,
                                  Instant instanteSolicitacaoUtc, String operacaoSolicitacaoId,
                                  Long decisorId, Instant instanteDecisaoUtc,
                                  EstadoDistribuicaoRecurso resultadoDecisao, String justificativaDecisao,
                                  String operacaoDecisaoId, Long executorId,
                                  Instant instanteExecucaoUtc, String operacaoExecucaoId) {
    public DistribuicaoRecurso {
        operacaoSolicitacaoId = LimiteRecurso.normalizarOperacao(operacaoSolicitacaoId);
        justificativaDecisao = justificativaDecisao == null ? "" : justificativaDecisao.trim();
        if (id <= 0 || recursoId <= 0 || centroOrigemId <= 0 || centroDestinoId <= 0
                || centroOrigemId == centroDestinoId || quantidade <= 0 || estado == null || solicitanteId <= 0
                || instanteSolicitacaoUtc == null || justificativaDecisao.length() > 500) {
            throw new IllegalArgumentException("Distribuição de recurso inválida.");
        }
        instanteSolicitacaoUtc = instanteSolicitacaoUtc.truncatedTo(ChronoUnit.MICROS);
        if (decisorId != null && decisorId <= 0 || executorId != null && executorId <= 0) {
            throw new IllegalArgumentException("Autor da decisão ou execução inválido.");
        }
        if (instanteDecisaoUtc != null) instanteDecisaoUtc = instanteDecisaoUtc.truncatedTo(ChronoUnit.MICROS);
        if (instanteExecucaoUtc != null) instanteExecucaoUtc = instanteExecucaoUtc.truncatedTo(ChronoUnit.MICROS);
        if (operacaoDecisaoId != null) operacaoDecisaoId = LimiteRecurso.normalizarOperacao(operacaoDecisaoId);
        if (operacaoExecucaoId != null) operacaoExecucaoId = LimiteRecurso.normalizarOperacao(operacaoExecucaoId);

        boolean semDecisao = decisorId == null && instanteDecisaoUtc == null && resultadoDecisao == null && operacaoDecisaoId == null;
        boolean decisaoCompleta = decisorId != null && instanteDecisaoUtc != null
                && (resultadoDecisao == EstadoDistribuicaoRecurso.APROVADA
                    || resultadoDecisao == EstadoDistribuicaoRecurso.RECUSADA) && operacaoDecisaoId != null;
        boolean semExecucao = executorId == null && instanteExecucaoUtc == null && operacaoExecucaoId == null;
        boolean execucaoCompleta = executorId != null && instanteExecucaoUtc != null && operacaoExecucaoId != null;
        boolean estadoValido = switch (estado) {
            case SOLICITADA -> semDecisao && semExecucao;
            case APROVADA -> decisaoCompleta && resultadoDecisao == EstadoDistribuicaoRecurso.APROVADA && semExecucao;
            case RECUSADA -> decisaoCompleta && resultadoDecisao == EstadoDistribuicaoRecurso.RECUSADA && semExecucao;
            case EXECUTADA -> decisaoCompleta && resultadoDecisao == EstadoDistribuicaoRecurso.APROVADA && execucaoCompleta;
        };
        if (!estadoValido) throw new IllegalArgumentException("Auditoria incompatível com o estado da distribuição.");
    }

    public DistribuicaoRecurso aprovar(long decisor, Instant instanteUtc, String justificativa, String operacaoId) {
        exigirSolicitada();
        return decidida(EstadoDistribuicaoRecurso.APROVADA, decisor, instanteUtc, justificativa, operacaoId);
    }

    public DistribuicaoRecurso recusar(long decisor, Instant instanteUtc, String justificativa, String operacaoId) {
        exigirSolicitada();
        return decidida(EstadoDistribuicaoRecurso.RECUSADA, decisor, instanteUtc, justificativa, operacaoId);
    }

    public DistribuicaoRecurso executar(long executor, Instant instanteUtc, String operacaoId) {
        if (estado != EstadoDistribuicaoRecurso.APROVADA) {
            throw new IllegalStateException("Somente distribuição aprovada pode ser executada.");
        }
        if (executor <= 0 || instanteUtc == null) throw new IllegalArgumentException("Auditoria de execução inválida.");
        return new DistribuicaoRecurso(id, recursoId, centroOrigemId, centroDestinoId, quantidade,
                EstadoDistribuicaoRecurso.EXECUTADA, solicitanteId, instanteSolicitacaoUtc,
                operacaoSolicitacaoId, decisorId, instanteDecisaoUtc, resultadoDecisao,
                justificativaDecisao, operacaoDecisaoId, executor, instanteUtc,
                LimiteRecurso.normalizarOperacao(operacaoId));
    }

    private DistribuicaoRecurso decidida(EstadoDistribuicaoRecurso resultado, long decisor, Instant instanteUtc,
                                         String justificativa, String operacaoId) {
        if (decisor <= 0 || instanteUtc == null) throw new IllegalArgumentException("Auditoria de decisão inválida.");
        String justificativaNormalizada = justificativa == null ? "" : justificativa.trim();
        if (justificativaNormalizada.length() > 500) throw new IllegalArgumentException("Justificativa excede 500 caracteres.");
        return new DistribuicaoRecurso(id, recursoId, centroOrigemId, centroDestinoId, quantidade,
                resultado, solicitanteId, instanteSolicitacaoUtc, operacaoSolicitacaoId,
                decisor, instanteUtc, resultado, justificativaNormalizada,
                LimiteRecurso.normalizarOperacao(operacaoId), null, null, null);
    }

    private void exigirSolicitada() {
        if (estado != EstadoDistribuicaoRecurso.SOLICITADA) {
            throw new IllegalStateException("Somente distribuição solicitada pode receber decisão.");
        }
    }
}
