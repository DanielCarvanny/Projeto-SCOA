package br.edu.scoa.administrativo.dominio;

import java.time.YearMonth;

public record CompetenciaFolha(YearMonth valor) implements Comparable<CompetenciaFolha> {
    public CompetenciaFolha {
        if (valor == null) throw new IllegalArgumentException("Competência obrigatória.");
    }
    public static CompetenciaFolha de(int ano, int mes) {
        try { return new CompetenciaFolha(YearMonth.of(ano, mes)); }
        catch (RuntimeException e) { throw new IllegalArgumentException("Competência inválida.", e); }
    }
    @Override public int compareTo(CompetenciaFolha outra) { return valor.compareTo(outra.valor); }
}
