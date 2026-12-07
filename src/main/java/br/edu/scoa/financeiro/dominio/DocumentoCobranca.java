package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class DocumentoCobranca {
    private final long id;
    private final long cobrancaId;
    private final String codigoBarras;
    private final LocalDate emissao;
    private final LocalDate vencimento;
    private final BigDecimal valor;
    private final NaturezaDocumento natureza;

    public DocumentoCobranca(long id, long cobrancaId, String codigoBarras, LocalDate emissao, LocalDate vencimento, BigDecimal valor, NaturezaDocumento natureza) {
        String codigo = codigoBarras == null ? null : codigoBarras.trim();
        if (id < 0 || cobrancaId <= 0 || codigo == null || codigo.isBlank()
                || codigo.length() > 120 || emissao == null
                || vencimento == null || valor == null || natureza == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados do documento invalidos");
        }
        if (vencimento.isBefore(emissao)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "vencimento menor que emissao");
        }
        BigDecimal v = valor.setScale(2, RoundingMode.HALF_UP);
        if (v.signum() < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor negativo");
        }
        this.id = id;
        this.cobrancaId = cobrancaId;
        this.codigoBarras = codigo;
        this.emissao = emissao;
        this.vencimento = vencimento;
        this.valor = v;
        this.natureza = natureza;
    }

    public long id() { return id; }
    public long cobrancaId() { return cobrancaId; }
    public String codigoBarras() { return codigoBarras; }
    public LocalDate emissao() { return emissao; }
    public LocalDate vencimento() { return vencimento; }
    public BigDecimal valor() { return valor; }
    public NaturezaDocumento natureza() { return natureza; }
}
