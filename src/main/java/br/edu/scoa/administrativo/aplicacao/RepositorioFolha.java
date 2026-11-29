package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.time.Instant;

public interface RepositorioFolha {
    ParametroRemuneratorio salvarParametro(ParametroRemuneratorio parametro);
    RubricaRemuneratoria salvarRubrica(RubricaRemuneratoria rubrica);
    Optional<ParametroRemuneratorio> consultarParametroVigente(long funcionarioId, CompetenciaFolha competencia);
    List<RubricaRemuneratoria> listarRubricasVigentes(long funcionarioId, CompetenciaFolha competencia);
    List<Funcionario> listarFuncionarios();
    Optional<CalculoFolha> consultarCalculoPorOperacao(String operacaoId);
    Optional<CalculoFolha> consultarCalculoAtivo(CompetenciaFolha competencia);
    CalculoFolha calcular(CompetenciaFolha competencia, long autorId, Instant instanteUtc,
                          String origem, String operacaoId, Map<Long, Boolean> cadastroCompletoPorPessoa);
    boolean competenciaValidada(CompetenciaFolha competencia);
}
