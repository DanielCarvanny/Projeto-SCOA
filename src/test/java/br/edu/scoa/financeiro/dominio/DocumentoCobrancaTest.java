package br.edu.scoa.financeiro.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DocumentoCobrancaTest {
    @Test
    void aceitaDocumentoDemonstrativoEArredondaValor() {
        var documento = new DocumentoCobranca(0, 15, " DEMO-15 ", LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 20), new BigDecimal("100.005"), NaturezaDocumento.DEMONSTRATIVO);

        assertEquals(0, documento.id());
        assertEquals(15, documento.cobrancaId());
        assertEquals("DEMO-15", documento.codigoBarras());
        assertEquals(0, new BigDecimal("100.01").compareTo(documento.valor()));
        assertEquals(NaturezaDocumento.DEMONSTRATIVO, documento.natureza());
    }

    @Test
    void rejeitaIdentificadorNegativo() {
        var falha = assertThrows(FalhaFinanceiro.class, () -> new DocumentoCobranca(-1, 15, "DEMO-15",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20), new BigDecimal("100.00"),
                NaturezaDocumento.DEMONSTRATIVO));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    @Test
    void rejeitaCodigoBarrasAcimaDoLimitePersistido() {
        var falha = assertThrows(FalhaFinanceiro.class, () -> new DocumentoCobranca(0, 15,
                "A".repeat(121), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20),
                new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    @Test
    void rejeitaVencimentoAntesDaEmissao() {
        var falha = assertThrows(FalhaFinanceiro.class, () -> new DocumentoCobranca(0, 15, "DEMO-15",
                LocalDate.of(2026, 3, 20), LocalDate.of(2026, 3, 1), new BigDecimal("100.00"),
                NaturezaDocumento.DEMONSTRATIVO));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }
}
