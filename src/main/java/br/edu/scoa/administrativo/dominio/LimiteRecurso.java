package br.edu.scoa.administrativo.dominio;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record LimiteRecurso(long recursoId, int quantidadeMaxima, long usuarioAutorId,
                            Instant instanteUtc, String operacaoId) {
    public LimiteRecurso {
        operacaoId = normalizarOperacao(operacaoId);
        if (recursoId <= 0 || quantidadeMaxima <= 0 || usuarioAutorId <= 0 || instanteUtc == null) {
            throw new IllegalArgumentException("Limite de recurso inválido.");
        }
        instanteUtc = instanteUtc.truncatedTo(ChronoUnit.MICROS);
    }

    public static String normalizarOperacao(String valor) {
        String normalizado = valor == null ? "" : valor.trim();
        if (normalizado.isEmpty() || normalizado.length() > 100) {
            throw new IllegalArgumentException("Identificador de operação inválido.");
        }
        return normalizado;
    }
}
