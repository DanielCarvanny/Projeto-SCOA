package br.edu.scoa.administrativo.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public record ParametroRemuneratorio(long id, long funcionarioId, BigDecimal salarioBase,
                                     LocalDate vigenteDesde, LocalDate vigenteAte,
                                     String origem, long autorId, Instant instanteUtc,
                                     String operacaoId) {
    public ParametroRemuneratorio {
        if (id < 0 || funcionarioId <= 0 || autorId <= 0) throw new IllegalArgumentException("Parâmetro remuneratório inválido.");
        salarioBase = moeda(salarioBase, "Salário base");
        Objects.requireNonNull(vigenteDesde, "Início de vigência obrigatório.");
        if (vigenteAte != null && vigenteAte.isBefore(vigenteDesde)) throw new IllegalArgumentException("Fim de vigência anterior ao início.");
        origem = texto(origem, "Origem");
        Objects.requireNonNull(instanteUtc, "Instante UTC obrigatório.");
        operacaoId = operacao(operacaoId);
    }
    public static BigDecimal moeda(BigDecimal valor, String campo) {
        if (valor == null || valor.signum() < 0) throw new IllegalArgumentException(campo + " deve ser não negativo.");
        BigDecimal normalizado = valor.setScale(2, RoundingMode.HALF_UP);
        if (normalizado.precision() > 12) throw new IllegalArgumentException(campo + " excede DECIMAL(12,2).");
        return normalizado;
    }
    public static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " obrigatório.");
        String normalizado = valor.trim();
        if (normalizado.length() > 200) throw new IllegalArgumentException(campo + " excede 200 caracteres.");
        return normalizado;
    }

    public static String operacao(String valor) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException("Operação obrigatória.");
        String normalizada = valor.trim();
        if (normalizada.length() > 100) throw new IllegalArgumentException("Operação excede 100 caracteres.");
        return normalizada;
    }
}
