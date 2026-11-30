package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ModalidadeCobranca {
    private final TipoModalidade tipo;
    private final BigDecimal valor;
    private final String criterio;

    private ModalidadeCobranca(TipoModalidade tipo, BigDecimal valor, String criterio) {
        this.tipo = tipo;
        this.valor = valor;
        this.criterio = criterio;
    }

    public static ModalidadeCobranca cargaHoraria(BigDecimal valorHora) {
        if (valorHora == null || valorHora.compareTo(BigDecimal.ZERO) <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor por hora invalido");
        }
        return new ModalidadeCobranca(TipoModalidade.CARGA_HORARIA, valorHora.setScale(2, RoundingMode.HALF_UP), null);
    }

    public static ModalidadeCobranca fixa(BigDecimal valorMes, String criterio) {
        if (valorMes == null || valorMes.compareTo(BigDecimal.ZERO) < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor fixo invalido");
        }
        String c = (criterio == null || criterio.isBlank()) ? null : criterio.trim();
        return new ModalidadeCobranca(TipoModalidade.FIXA, valorMes.setScale(2, RoundingMode.HALF_UP), c);
    }

    public BigDecimal calcularBase(int carga) {
        if (tipo == TipoModalidade.FIXA) {
            return valor;
        }
        if (carga < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "carga horaria invalida");
        }
        return valor.multiply(BigDecimal.valueOf(carga)).setScale(2, RoundingMode.HALF_UP);
    }

    public TipoModalidade tipo() { return tipo; }
    public BigDecimal valor() { return valor; }
    public String criterio() { return criterio; }
}
