package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.CompetenciaFolha;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;

import java.time.LocalDate;
import java.util.Objects;

/** Autoriza e coordena consultas agregadas do Administrativo. */
public final class GestaoRelatoriosAdministrativos {
    private final IdentidadeParaAdministrativo identidade;
    private final RepositorioRelatoriosAdministrativos repositorio;

    public GestaoRelatoriosAdministrativos(IdentidadeParaAdministrativo identidade,
                                          RepositorioRelatoriosAdministrativos repositorio) {
        this.identidade = Objects.requireNonNull(identidade);
        this.repositorio = Objects.requireNonNull(repositorio);
    }

    public RelatorioFuncionariosCentro funcionarios(Object sessao, long centroCustoId, Boolean ativos) {
        identidade.exigirCoordenadorAtivo(sessao);
        exigirCentro(centroCustoId);
        return repositorio.funcionarios(centroCustoId, ativos);
    }

    public RelatorioDistribuicoesCentro distribuicoes(Object sessao, long centroCustoId,
                                                       EstadoDistribuicaoRecurso estado,
                                                       String categoriaRecurso,
                                                       LocalDate desde, LocalDate ate) {
        identidade.exigirCoordenadorAtivo(sessao);
        exigirCentro(centroCustoId);
        if (desde != null && ate != null && desde.isAfter(ate))
            throw new IllegalArgumentException("O início do período não pode ser posterior ao fim.");
        String categoria = categoriaRecurso == null ? null : categoriaRecurso.trim();
        if (categoria != null && categoria.isEmpty()) throw new IllegalArgumentException("Categoria do recurso inválida.");
        return repositorio.distribuicoes(centroCustoId, estado, categoria, desde, ate);
    }

    public RelatorioFolhaCentro folha(Object sessao, CompetenciaFolha competencia, long centroCustoId) {
        identidade.exigirCoordenadorAtivo(sessao);
        exigirCentro(centroCustoId);
        Objects.requireNonNull(competencia, "Competência obrigatória.");
        return repositorio.folhaValidada(competencia, centroCustoId)
                .orElseThrow(() -> new IllegalArgumentException("Competência sem cálculo validado."));
    }

    private void exigirCentro(long id) {
        if (id <= 0 || !repositorio.centroCustoExiste(id))
            throw new IllegalArgumentException("Centro de custo não encontrado.");
    }
}
