package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class Beneficio {
    private final long id;
    private final long contratoId;
    private final TipoBeneficio tipo;
    private final String descricao;
    private final BigDecimal percentual;
    private final LocalDate inicio;
    private final LocalDate fim;
    private final String categoria;
    private final String fonte;
    private final BigDecimal taxaJuros;
    private final String programa;
    private final String agente;
    private final boolean adimplente;

    public Beneficio(
            long id,
            long contratoId,
            TipoBeneficio tipo,
            String descricao,
            BigDecimal percentual,
            LocalDate inicio,
            LocalDate fim,
            String categoria,
            String fonte,
            BigDecimal taxaJuros,
            String programa,
            String agente,
            boolean adimplente) {
        if (contratoId <= 0 || tipo == null || descricao == null || descricao.isBlank() || percentual == null || inicio == null || fim == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados do beneficio invalidos");
        }
        if (fim.isBefore(inicio)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "vigencia invalida");
        }
        BigDecimal p = percentual.setScale(2, RoundingMode.HALF_UP);
        if (p.signum() < 0 || p.compareTo(new BigDecimal("100.00")) > 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "percentual invalido");
        }
        if (tipo == TipoBeneficio.BOLSA_INSTITUCIONAL && (categoria == null || categoria.isBlank())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "categoria obrigatoria");
        }
        if (tipo == TipoBeneficio.FINANCIAMENTO_PUBLICO && ((fonte == null || fonte.isBlank()) || (programa == null || programa.isBlank()))) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados de financiamento publico invalidos");
        }
        if (tipo == TipoBeneficio.FINANCIAMENTO_PRIVADO && ((fonte == null || fonte.isBlank()) || (agente == null || agente.isBlank()))) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados de financiamento privado invalidos");
        }
        BigDecimal tx = taxaJuros == null ? null : taxaJuros.setScale(4, RoundingMode.HALF_UP);
        if (tx != null && tx.signum() < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "juros negativo");
        }
        this.id = id;
        this.contratoId = contratoId;
        this.tipo = tipo;
        this.descricao = descricao.trim();
        this.percentual = p;
        this.inicio = inicio;
        this.fim = fim;
        this.categoria = limpo(categoria);
        this.fonte = limpo(fonte);
        this.taxaJuros = tx;
        this.programa = limpo(programa);
        this.agente = limpo(agente);
        this.adimplente = adimplente;
    }

    private static String limpo(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public boolean estaVigente(LocalDate d) {
        return d != null && !d.isBefore(inicio) && !d.isAfter(fim);
    }

    public BigDecimal calcularCobertura(BigDecimal base) {
        if (base == null || base.signum() < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "base invalida");
        }
        return base.multiply(percentual)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public boolean ehBolsa() {
        return tipo == TipoBeneficio.BOLSA_PROUNI || tipo == TipoBeneficio.BOLSA_INSTITUCIONAL;
    }

    public boolean ehFinanciamento() {
        return tipo == TipoBeneficio.FINANCIAMENTO_PUBLICO || tipo == TipoBeneficio.FINANCIAMENTO_PRIVADO;
    }

    public long id() { return id; }
    public long contratoId() { return contratoId; }
    public TipoBeneficio tipo() { return tipo; }
    public String descricao() { return descricao; }
    public BigDecimal percentual() { return percentual; }
    public LocalDate inicio() { return inicio; }
    public LocalDate fim() { return fim; }
    public String categoria() { return categoria; }
    public String fonte() { return fonte; }
    public BigDecimal taxaJuros() { return taxaJuros; }
    public String programa() { return programa; }
    public String agente() { return agente; }
    public boolean adimplente() { return adimplente; }
}
