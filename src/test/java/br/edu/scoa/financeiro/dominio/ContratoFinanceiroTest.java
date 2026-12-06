package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContratoFinanceiroTest {
    private final LocalDate inicioPeriodo = LocalDate.of(2026, 3, 1);
    private final LocalDate fimPeriodo = LocalDate.of(2026, 3, 31);

    @Test
    void identificaContratoQueCobreTodoPeriodo() {
        var contrato = contrato(LocalDate.of(2026, 1, 1), null, true);

        assertEquals(CoberturaVigenciaContrato.INTEGRAL,
                contrato.coberturaNoPeriodo(inicioPeriodo, fimPeriodo));
    }

    @Test
    void identificaContratoQueComecaOuTerminaNoMeioDoPeriodo() {
        var comInicioParcial = contrato(LocalDate.of(2026, 3, 10), null, true);
        var comFimParcial = contrato(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 20), true);

        assertEquals(CoberturaVigenciaContrato.PARCIAL,
                comInicioParcial.coberturaNoPeriodo(inicioPeriodo, fimPeriodo));
        assertEquals(CoberturaVigenciaContrato.PARCIAL,
                comFimParcial.coberturaNoPeriodo(inicioPeriodo, fimPeriodo));
    }

    @Test
    void identificaContratoForaDaVigenciaOuInativo() {
        var contratoEncerrado = contrato(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 28), true);
        var contratoInativo = contrato(LocalDate.of(2026, 1, 1), null, false);

        assertEquals(CoberturaVigenciaContrato.FORA_DA_VIGENCIA,
                contratoEncerrado.coberturaNoPeriodo(inicioPeriodo, fimPeriodo));
        assertEquals(CoberturaVigenciaContrato.FORA_DA_VIGENCIA,
                contratoInativo.coberturaNoPeriodo(inicioPeriodo, fimPeriodo));
    }

    @Test
    void recusaPeriodoInvalido() {
        var contrato = contrato(LocalDate.of(2026, 1, 1), null, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> contrato.coberturaNoPeriodo(fimPeriodo, inicioPeriodo));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    private ContratoFinanceiro contrato(LocalDate inicio, LocalDate fim, boolean ativo) {
        return new ContratoFinanceiro(1, 42, 104L, inicio, fim, ativo,
                ModalidadeCobranca.fixa(new BigDecimal("100.00"), null));
    }
}
