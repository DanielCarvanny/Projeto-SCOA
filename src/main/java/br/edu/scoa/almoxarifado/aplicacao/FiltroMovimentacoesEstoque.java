package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;

import java.time.Instant;

/** Filtro opcional. O início é inclusivo e o fim é exclusivo. */
public record FiltroMovimentacoesEstoque(Long produtoId, TipoMovimentacao tipo,
                                         Instant desdeInclusivo, Instant ateExclusivo) {
    public FiltroMovimentacoesEstoque {
        if (produtoId != null && produtoId <= 0) throw new IllegalArgumentException("Produto inválido.");
        if (desdeInclusivo != null && ateExclusivo != null && !desdeInclusivo.isBefore(ateExclusivo)) {
            throw new IllegalArgumentException("Período inválido: o início deve anteceder o fim exclusivo.");
        }
    }

    public static FiltroMovimentacoesEstoque todos() {
        return new FiltroMovimentacoesEstoque(null, null, null, null);
    }
}
