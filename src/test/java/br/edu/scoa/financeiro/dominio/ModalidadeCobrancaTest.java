package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModalidadeCobrancaTest {
    @Test
    void calculaValorBasePorCargaHoraria() {
        var modalidade = ModalidadeCobranca.cargaHoraria(new BigDecimal("13.50"));

        assertEquals(0, new BigDecimal("108.00").compareTo(modalidade.calcularBase(8)));
    }

    @Test
    void mantemValorBaseDaModalidadeFixa() {
        var modalidade = ModalidadeCobranca.fixa(new BigDecimal("450.00"), "valor mensal acordado");

        assertEquals(0, new BigDecimal("450.00").compareTo(modalidade.calcularBase(8)));
        assertEquals("valor mensal acordado", modalidade.criterio());
    }

    @Test
    void arredondaTarifaParaDuasCasasDecimais() {
        var modalidade = ModalidadeCobranca.cargaHoraria(new BigDecimal("13.555"));

        assertEquals(0, new BigDecimal("13.56").compareTo(modalidade.valor()));
    }

    @Test
    void recusaTarifaHorariaNulaOuNaoPositiva() {
        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, assertThrows(FalhaFinanceiro.class,
                () -> ModalidadeCobranca.cargaHoraria(null)).codigo());
        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, assertThrows(FalhaFinanceiro.class,
                () -> ModalidadeCobranca.cargaHoraria(BigDecimal.ZERO)).codigo());
    }

    @Test
    void recusaCargaHorariaNegativa() {
        var modalidade = ModalidadeCobranca.cargaHoraria(new BigDecimal("10.00"));

        var falha = assertThrows(FalhaFinanceiro.class, () -> modalidade.calcularBase(-1));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }
}
