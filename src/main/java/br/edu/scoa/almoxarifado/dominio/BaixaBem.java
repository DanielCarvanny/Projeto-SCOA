package br.edu.scoa.almoxarifado.dominio;

import java.time.Instant;

public record BaixaBem(long id, long bemId, String justificativa, long usuarioAutorId,
                       Instant instanteUtc, String origem, String operacaoId) {
    public BaixaBem {
        justificativa = justificativa == null ? "" : justificativa.trim();
        origem = BemPatrimonial.normalizar(origem, 120, "origem");
        operacaoId = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        if (id < 0 || bemId <= 0 || justificativa.length() < 10 || justificativa.length() > 500
                || usuarioAutorId <= 0 || instanteUtc == null) {
            throw new IllegalArgumentException("Baixa inválida: justificativa deve ter de 10 a 500 caracteres.");
        }
    }
}
