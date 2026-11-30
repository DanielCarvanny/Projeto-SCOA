package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class Cobranca {
    private final long id;
    private final long pessoaId;
    private final Long contratoId;
    private final OrigemCobranca origem;
    private final String competencia;
    private final LocalDate vencimento;
    private final BigDecimal valorBruto;
    private final BigDecimal valorLiquido;
    private BigDecimal saldo;
    private SituacaoCobranca situacao;
    private final Integer cargaHoraria;
    private final BigDecimal tarifa;
    private final Long multaId;

    public Cobranca(
            long id,
            long pessoaId,
            Long contratoId,
            OrigemCobranca origem,
            String competencia,
            LocalDate vencimento,
            BigDecimal valorBruto,
            BigDecimal valorLiquido,
            BigDecimal saldo,
            SituacaoCobranca situacao,
            Integer cargaHoraria,
            BigDecimal tarifa,
            Long multaId) {
        if (pessoaId <= 0 || origem == null || vencimento == null || situacao == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados da cobranca invalidos");
        }
        if (competencia == null || !competencia.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "competencia invalida");
        }
        BigDecimal bruto = escala(valorBruto);
        BigDecimal liq = escala(valorLiquido);
        BigDecimal s = escala(saldo);
        if (bruto == null || liq == null || s == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor nulo");
        }
        if (bruto.signum() < 0 || liq.signum() < 0 || liq.compareTo(bruto) > 0 || s.signum() < 0 || s.compareTo(liq) > 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valores inconsistentes");
        }
        if (situacao == SituacaoCobranca.QUITADA && s.signum() != 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "quitada com saldo");
        }
        if (cargaHoraria != null && cargaHoraria < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "carga horaria negativa");
        }
        BigDecimal t = escala(tarifa);
        if (t != null && t.signum() < 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "tarifa negativa");
        }
        this.id = id;
        this.pessoaId = pessoaId;
        this.contratoId = contratoId;
        this.origem = origem;
        this.competencia = competencia;
        this.vencimento = vencimento;
        this.valorBruto = bruto;
        this.valorLiquido = liq;
        this.saldo = s;
        this.situacao = situacao;
        this.cargaHoraria = cargaHoraria;
        this.tarifa = t;
        this.multaId = multaId;
    }

    private static BigDecimal escala(BigDecimal v) {
        return v == null ? null : v.setScale(2, RoundingMode.HALF_UP);
    }

    public void abater(BigDecimal valor) {
        if (situacao == SituacaoCobranca.CANCELADA || situacao == SituacaoCobranca.QUITADA) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO, "cobranca nao aceita recebimento");
        }
        BigDecimal v = escala(valor);
        if (v == null || v.signum() <= 0 || v.compareTo(saldo) > 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor de pagamento invalido");
        }
        saldo = saldo.subtract(v).setScale(2, RoundingMode.HALF_UP);
        situacao = saldo.signum() == 0 ? SituacaoCobranca.QUITADA : SituacaoCobranca.PARCIALMENTE_PAGA;
    }

    public boolean estaQuitada() {
        return situacao == SituacaoCobranca.QUITADA && saldo.signum() == 0;
    }

    public long id() { return id; }
    public long pessoaId() { return pessoaId; }
    public Long contratoId() { return contratoId; }
    public OrigemCobranca origem() { return origem; }
    public String competencia() { return competencia; }
    public LocalDate vencimento() { return vencimento; }
    public BigDecimal valorBruto() { return valorBruto; }
    public BigDecimal valorLiquido() { return valorLiquido; }
    public BigDecimal saldo() { return saldo; }
    public SituacaoCobranca situacao() { return situacao; }
    public Integer cargaHoraria() { return cargaHoraria; }
    public BigDecimal tarifa() { return tarifa; }
    public Long multaId() { return multaId; }
}
