package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.CompetenciaFolha;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;

import java.time.LocalDate;
import java.util.Optional;

/** Consultas de leitura dos relatórios de responsabilidade do Administrativo. */
public interface RepositorioRelatoriosAdministrativos {
    boolean centroCustoExiste(long centroCustoId);

    RelatorioFuncionariosCentro funcionarios(long centroCustoId, Boolean ativos);

    RelatorioDistribuicoesCentro distribuicoes(long centroCustoId, EstadoDistribuicaoRecurso estado,
                                               String categoriaRecurso, LocalDate desde, LocalDate ate);

    Optional<RelatorioFolhaCentro> folhaValidada(CompetenciaFolha competencia, long centroCustoId);
}
