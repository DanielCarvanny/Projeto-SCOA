package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.CentroCusto;
import br.edu.scoa.administrativo.dominio.DistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.LimiteRecurso;
import br.edu.scoa.administrativo.dominio.NovaDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.Recurso;

import java.time.Instant;
import java.util.Optional;

public interface RepositorioDistribuicaoRecursos {
    Optional<Recurso> consultarRecurso(long recursoId);
    Optional<CentroCusto> consultarCentroCusto(long centroCustoId);
    Optional<LimiteRecurso> consultarLimite(long recursoId);
    Optional<DistribuicaoRecurso> consultarSolicitacaoPorOperacao(String operacaoId);
    Optional<DistribuicaoRecurso> consultarDistribuicao(long distribuicaoId);
    LimiteRecurso definirLimite(LimiteRecurso limite);
    DistribuicaoRecurso solicitar(NovaDistribuicaoRecurso solicitacao);
    DistribuicaoRecurso decidir(long distribuicaoId, EstadoDistribuicaoRecurso decisao,
                                long decisorId, Instant instanteUtc, String justificativa, String operacaoId);
    DistribuicaoRecurso executar(long distribuicaoId, long executorId, Instant instanteUtc, String operacaoId);
}
