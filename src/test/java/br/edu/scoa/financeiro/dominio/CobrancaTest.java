package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CobrancaTest {
    @Test
    void pagamentoParcialMantemSaldoEQuitacaoZeraSaldo() {
        var cobranca = cobranca(SituacaoCobranca.ABERTA, new BigDecimal("100.00"));

        cobranca.abater(new BigDecimal("30.00"));

        assertEquals(0, new BigDecimal("70.00").compareTo(cobranca.saldo()));
        assertEquals(SituacaoCobranca.PARCIALMENTE_PAGA, cobranca.situacao());

        cobranca.abater(new BigDecimal("70.00"));

        assertEquals(BigDecimal.ZERO.setScale(2), cobranca.saldo());
        assertEquals(SituacaoCobranca.QUITADA, cobranca.situacao());
        assertTrue(cobranca.estaQuitada());
    }

    @Test
    void rejeitaPagamentoMaiorQueSaldo() {
        var cobranca = cobranca(SituacaoCobranca.ABERTA, new BigDecimal("50.00"));

        var falha = assertThrows(FalhaFinanceiro.class, () -> cobranca.abater(new BigDecimal("50.01")));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, new BigDecimal("50.00").compareTo(cobranca.saldo()));
    }

    @Test
    void rejeitaPagamentoEmCobrancaQuitadaOuCancelada() {
        var quitada = cobranca(SituacaoCobranca.QUITADA, BigDecimal.ZERO);
        var cancelada = cobranca(SituacaoCobranca.CANCELADA, new BigDecimal("50.00"));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, assertThrows(FalhaFinanceiro.class,
                () -> quitada.abater(new BigDecimal("1.00"))).codigo());
        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, assertThrows(FalhaFinanceiro.class,
                () -> cancelada.abater(new BigDecimal("1.00"))).codigo());
    }

    @Test
    void recusaSituacaoQuitadaComSaldo() {
        var falha = assertThrows(FalhaFinanceiro.class,
                () -> cobranca(SituacaoCobranca.QUITADA, new BigDecimal("10.00")));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    private Cobranca cobranca(SituacaoCobranca situacao, BigDecimal saldo) {
        return new Cobranca(1, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), new BigDecimal("100.00"), saldo,
                situacao, 8, new BigDecimal("12.50"), null);
    }
}
