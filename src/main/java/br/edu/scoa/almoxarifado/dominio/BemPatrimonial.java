package br.edu.scoa.almoxarifado.dominio;

import java.time.Instant;
import java.util.Locale;

public record BemPatrimonial(long id, long produtoId, String numeroTombo, long setorId,
                             SituacaoBem situacao, long usuarioAutorId, Instant instanteUtc,
                             String origem, String operacaoId, TipoProduto tipoProduto) {
    public BemPatrimonial {
        numeroTombo = normalizarTombo(numeroTombo);
        origem = normalizar(origem, 120, "origem");
        operacaoId = normalizar(operacaoId, 97, "operacaoId");
        if (id < 0 || produtoId <= 0 || setorId <= 0 || situacao == null || usuarioAutorId <= 0
                || instanteUtc == null || tipoProduto != TipoProduto.MATERIAL_PERMANENTE) {
            throw new IllegalArgumentException("Bem patrimonial inválido: deve corresponder a um produto permanente.");
        }
    }

    public static BemPatrimonial novo(long produtoId, TipoProduto tipoProduto, String numeroTombo,
                                      long setorId, long usuarioAutorId, Instant instanteUtc,
                                      String origem, String operacaoId) {
        return new BemPatrimonial(0, produtoId, numeroTombo, setorId, SituacaoBem.DISPONIVEL,
                usuarioAutorId, instanteUtc, origem, operacaoId, tipoProduto);
    }

    public static String normalizarTombo(String valor) {
        String tombo = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!tombo.matches("[A-Z0-9]{1,64}")) {
            throw new IllegalArgumentException("Número de tombo deve ter de 1 a 64 letras ou números.");
        }
        return tombo;
    }

    public static String normalizar(String valor, int limite, String campo) {
        String normalizado = valor == null ? "" : valor.trim();
        if (normalizado.isEmpty() || normalizado.length() > limite) {
            throw new IllegalArgumentException(campo + " inválido.");
        }
        return normalizado;
    }
}
