package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;

import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;

public record RelatorioDistribuicoesCentro(long centroCustoId, LocalDate desde, LocalDate ate,
                                           EstadoDistribuicaoRecurso estadoFiltrado, String categoriaRecurso,
                                           Map<EstadoDistribuicaoRecurso, TotaisEstado> totaisPorEstado,
                                           long totalSolicitacoes, long quantidadeEfetivamenteDistribuida,
                                           List<Item> distribuicoes) {
    public RelatorioDistribuicoesCentro {
        if (centroCustoId <= 0 || totalSolicitacoes < 0 || quantidadeEfetivamenteDistribuida < 0)
            throw new IllegalArgumentException("Totais do relatório de distribuição inválidos.");
        categoriaRecurso = categoriaRecurso == null ? null : categoriaRecurso.trim();
        if (categoriaRecurso != null && categoriaRecurso.isEmpty())
            throw new IllegalArgumentException("Categoria do recurso não pode ser vazia.");
        var copia = new EnumMap<EstadoDistribuicaoRecurso, TotaisEstado>(EstadoDistribuicaoRecurso.class);
        for (var estado : EstadoDistribuicaoRecurso.values())
            copia.put(estado, totaisPorEstado == null ? TotaisEstado.ZERO : totaisPorEstado.getOrDefault(estado, TotaisEstado.ZERO));
        totaisPorEstado = Map.copyOf(copia);
        distribuicoes = List.copyOf(distribuicoes == null ? List.of() : distribuicoes);
        long solicitacoes = copia.values().stream().mapToLong(TotaisEstado::solicitacoes).sum();
        long executadas = copia.get(EstadoDistribuicaoRecurso.EXECUTADA).quantidadeSolicitada();
        if (solicitacoes != totalSolicitacoes || executadas != quantidadeEfetivamenteDistribuida
                || solicitacoes != distribuicoes.size())
            throw new IllegalArgumentException("Totais do relatório divergem das distribuições por estado.");
        for (var estado : EstadoDistribuicaoRecurso.values()) {
            long quantidadeLinhas = distribuicoes.stream().filter(item -> item.estado() == estado).count();
            long quantidadeRecursos = distribuicoes.stream().filter(item -> item.estado() == estado)
                    .mapToLong(Item::quantidade).sum();
            if (copia.get(estado).solicitacoes() != quantidadeLinhas
                    || copia.get(estado).quantidadeSolicitada() != quantidadeRecursos)
                throw new IllegalArgumentException("Totais por estado divergem das distribuições apresentadas.");
        }
        long quantidadeExecutada = distribuicoes.stream().filter(item -> item.estado() == EstadoDistribuicaoRecurso.EXECUTADA)
                .mapToLong(Item::quantidade).sum();
        if (quantidadeExecutada != quantidadeEfetivamenteDistribuida)
            throw new IllegalArgumentException("Total executado diverge das distribuições apresentadas.");
    }

    public record TotaisEstado(long solicitacoes, long quantidadeSolicitada) {
        private static final TotaisEstado ZERO = new TotaisEstado(0, 0);
        public TotaisEstado {
            if (solicitacoes < 0 || quantidadeSolicitada < 0)
                throw new IllegalArgumentException("Total por estado inválido.");
        }
    }

    public record Item(long distribuicaoId, long recursoId, String codigoRecurso, String nomeRecurso,
                       String categoriaRecurso, long centroOrigemId, long centroDestinoId, int quantidade,
                       EstadoDistribuicaoRecurso estado, long solicitanteId, Instant instanteSolicitacaoUtc,
                       Long decisorId, Instant instanteDecisaoUtc, EstadoDistribuicaoRecurso decisao,
                       String justificativaDecisao, Long executorId, Instant instanteExecucaoUtc) {
        public Item {
            codigoRecurso = texto(codigoRecurso);
            nomeRecurso = texto(nomeRecurso);
            categoriaRecurso = texto(categoriaRecurso);
            justificativaDecisao = justificativaDecisao == null ? "" : justificativaDecisao.trim();
            if (distribuicaoId <= 0 || recursoId <= 0 || centroOrigemId <= 0 || centroDestinoId <= 0
                    || centroOrigemId == centroDestinoId || quantidade <= 0 || estado == null
                    || solicitanteId <= 0 || instanteSolicitacaoUtc == null
                    || decisorId != null && decisorId <= 0 || executorId != null && executorId <= 0)
                throw new IllegalArgumentException("Distribuição do relatório inválida.");
        }

        private static String texto(String valor) {
            if (valor == null || valor.isBlank()) throw new IllegalArgumentException("Identificação do recurso obrigatória.");
            return valor.trim();
        }
    }
}
