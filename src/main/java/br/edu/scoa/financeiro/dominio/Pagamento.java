package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class Pagamento {
    private final long id;
    private final long cobrancaId;
    private final LocalDate data;
    private final BigDecimal valor;
    private final FormaPagamento forma;
    private final String comprovante;
    private final long responsavelId;

    public Pagamento(long id, long cobrancaId, LocalDate data, BigDecimal valor, FormaPagamento forma, String comprovante, long responsavelId) {
        if (cobrancaId <= 0 || data == null || valor == null || forma == null || comprovante == null || comprovante.isBlank() || responsavelId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados do pagamento invalidos");
        }
        BigDecimal v = valor.setScale(2, RoundingMode.HALF_UP);
        if (v.signum() <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor deve ser positivo");
        }
        this.id = id;
        this.cobrancaId = cobrancaId;
        this.data = data;
        this.valor = v;
        this.forma = forma;
        this.comprovante = comprovante.trim();
        this.responsavelId = responsavelId;
    }

    public long id() { return id; }
    public long cobrancaId() { return cobrancaId; }
    public LocalDate data() { return data; }
    public BigDecimal valor() { return valor; }
    public FormaPagamento forma() { return forma; }
    public String comprovante() { return comprovante; }
    public long responsavelId() { return responsavelId; }
}
