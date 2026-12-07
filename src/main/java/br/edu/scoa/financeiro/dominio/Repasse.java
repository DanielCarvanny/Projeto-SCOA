package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public final class Repasse {
    private final long id;
    private final long financiamentoId;
    private final long cobrancaId;
    private final LocalDate data;
    private final BigDecimal valor;
    private SituacaoRepasse situacao;

    public Repasse(long id, long financiamentoId, long cobrancaId, LocalDate data, BigDecimal valor, SituacaoRepasse situacao) {
        if (financiamentoId <= 0 || cobrancaId <= 0 || data == null || valor == null || situacao == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "dados do repasse invalidos");
        }
        BigDecimal v = valor.setScale(2, RoundingMode.HALF_UP);
        if (v.signum() <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, "valor do repasse invalido");
        }
        this.id = id;
        this.financiamentoId = financiamentoId;
        this.cobrancaId = cobrancaId;
        this.data = data;
        this.valor = v;
        this.situacao = situacao;
    }

    public void receber() {
        if (situacao != SituacaoRepasse.PREVISTO) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO, "repasse ja processado");
        }
        situacao = SituacaoRepasse.RECEBIDO;
    }

    public void cancelar() {
        if (situacao != SituacaoRepasse.PREVISTO) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO, "repasse nao pode ser cancelado");
        }
        situacao = SituacaoRepasse.CANCELADO;
    }

    public long id() { return id; }
    public long financiamentoId() { return financiamentoId; }
    public long cobrancaId() { return cobrancaId; }
    public LocalDate data() { return data; }
    public BigDecimal valor() { return valor; }
    public SituacaoRepasse situacao() { return situacao; }
}
