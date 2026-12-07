package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class AjusteCobranca {
    private final long id;
    private final long cobrancaId;
    private final LocalDate data;
    private final String motivo;
    private final BigDecimal valorAnterior;
    private final BigDecimal valorNovo;

    public AjusteCobranca(long id, long cobrancaId, LocalDate data, String motivo, BigDecimal valorAnterior, BigDecimal valorNovo) {
        if (cobrancaId <= 0 || data == null || motivo == null || motivo.isBlank() || valorAnterior == null || valorNovo == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados do ajuste invalidos");
        }
        BigDecimal ant = valorAnterior.setScale(2, RoundingMode.HALF_UP);
        BigDecimal novo = valorNovo.setScale(2, RoundingMode.HALF_UP);
        if (ant.signum() < 0 || novo.signum() < 0 || ant.compareTo(novo) == 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valores do ajuste invalidos");
        }
        this.id = id;
        this.cobrancaId = cobrancaId;
        this.data = data;
        this.motivo = motivo.trim();
        this.valorAnterior = ant;
        this.valorNovo = novo;
    }

    public long id() { return id; }
    public long cobrancaId() { return cobrancaId; }
    public LocalDate data() { return data; }
    public String motivo() { return motivo; }
    public BigDecimal valorAnterior() { return valorAnterior; }
    public BigDecimal valorNovo() { return valorNovo; }
}
