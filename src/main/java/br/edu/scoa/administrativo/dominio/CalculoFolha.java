package br.edu.scoa.administrativo.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

public record CalculoFolha(long id, CompetenciaFolha competencia, int versao, boolean ativo,
                           long autorId, Instant instanteUtc, String origem, String operacaoId,
                           List<ResultadoFolhaFuncionario> resultados, BigDecimal totalBruto,
                           BigDecimal totalDescontos, BigDecimal totalLiquido) {
    public CalculoFolha {
        if (id < 0 || versao <= 0 || autorId <= 0) throw new IllegalArgumentException("Cálculo de folha inválido.");
        if (competencia == null || instanteUtc == null) throw new IllegalArgumentException("Competência e instante obrigatórios.");
        origem = ParametroRemuneratorio.texto(origem, "Origem");
        operacaoId = ParametroRemuneratorio.texto(operacaoId, "Operação");
        resultados = List.copyOf(resultados == null ? List.of() : resultados);
        totalBruto = moeda(totalBruto); totalDescontos = moeda(totalDescontos); totalLiquido = moeda(totalLiquido);
    }
    public static BigDecimal moeda(BigDecimal valor) {
        if (valor == null) throw new IllegalArgumentException("Valor monetário obrigatório.");
        BigDecimal normalizado = valor.setScale(2, RoundingMode.HALF_UP);
        if (normalizado.precision() > 12) throw new IllegalArgumentException("Valor excede DECIMAL(12,2).");
        return normalizado;
    }
}
