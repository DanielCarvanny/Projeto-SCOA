package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.DistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.LimiteRecurso;
import br.edu.scoa.administrativo.dominio.NovaDistribuicaoRecurso;

import java.time.Clock;
import java.util.Objects;

/** Coordena distribuição de recursos; solicitar, decidir e executar são ações distintas. */
public final class GestaoDistribuicaoRecursos {
    private final IdentidadeParaAdministrativo identidade;
    private final RepositorioDistribuicaoRecursos repositorio;
    private final Clock relogio;

    public GestaoDistribuicaoRecursos(IdentidadeParaAdministrativo identidade,
                                     RepositorioDistribuicaoRecursos repositorio, Clock relogio) {
        this.identidade = Objects.requireNonNull(identidade);
        this.repositorio = Objects.requireNonNull(repositorio);
        this.relogio = Objects.requireNonNull(relogio);
    }

    public LimiteRecurso definirLimite(Object sessao, long recursoId, int quantidadeMaxima, String operacaoId) {
        long autor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        var limite = new LimiteRecurso(recursoId, quantidadeMaxima, autor, relogio.instant(), operacaoId);
        return repositorio.definirLimite(limite);
    }

    public DistribuicaoRecurso solicitar(Object sessao, long recursoId, long centroOrigemId,
                                         long centroDestinoId, int quantidade, String operacaoId) {
        long solicitante = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        String opNormalizada = LimiteRecurso.normalizarOperacao(operacaoId);
        var anterior = repositorio.consultarSolicitacaoPorOperacao(opNormalizada);
        if (anterior.isPresent()) {
            var existente = anterior.get();
            if (existente.recursoId() != recursoId || existente.centroOrigemId() != centroOrigemId
                    || existente.centroDestinoId() != centroDestinoId || existente.quantidade() != quantidade
                    || existente.solicitanteId() != solicitante) {
                throw new IllegalStateException("Operação de solicitação reutilizada com dados diferentes.");
            }
            return existente;
        }

        var recurso = repositorio.consultarRecurso(recursoId)
                .orElseThrow(() -> new IllegalArgumentException("Recurso não encontrado."));
        var origem = repositorio.consultarCentroCusto(centroOrigemId)
                .orElseThrow(() -> new IllegalArgumentException("Centro de origem não encontrado."));
        var destino = repositorio.consultarCentroCusto(centroDestinoId)
                .orElseThrow(() -> new IllegalArgumentException("Centro de destino não encontrado."));
        var limite = repositorio.consultarLimite(recursoId)
                .orElseThrow(() -> new IllegalArgumentException("Limite do recurso não configurado."));
        var solicitacao = NovaDistribuicaoRecurso.validar(recurso, origem, destino, limite,
                quantidade, solicitante, relogio.instant(), opNormalizada);
        return repositorio.solicitar(solicitacao);
    }

    public DistribuicaoRecurso aprovar(Object sessao, long distribuicaoId,
                                       String justificativa, String operacaoId) {
        long decisor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.decidir(distribuicaoId, EstadoDistribuicaoRecurso.APROVADA,
                decisor, relogio.instant(), justificativa, operacaoId);
    }

    public DistribuicaoRecurso recusar(Object sessao, long distribuicaoId,
                                       String justificativa, String operacaoId) {
        long decisor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.decidir(distribuicaoId, EstadoDistribuicaoRecurso.RECUSADA,
                decisor, relogio.instant(), justificativa, operacaoId);
    }

    public DistribuicaoRecurso executar(Object sessao, long distribuicaoId, String operacaoId) {
        long executor = identidade.exigirCoordenadorAtivo(sessao).usuarioId();
        return repositorio.executar(distribuicaoId, executor, relogio.instant(), operacaoId);
    }

    public DistribuicaoRecurso consultar(Object sessao, long distribuicaoId) {
        identidade.exigirCoordenadorAtivo(sessao);
        return repositorio.consultarDistribuicao(distribuicaoId)
                .orElseThrow(() -> new IllegalArgumentException("Distribuição não encontrada."));
    }
}
