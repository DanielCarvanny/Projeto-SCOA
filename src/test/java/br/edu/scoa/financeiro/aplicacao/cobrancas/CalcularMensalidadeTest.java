package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.academico.InscricaoValidaFinanceira;
import br.edu.scoa.financeiro.aplicacao.academico.MemoriaCargaHoraria;
import br.edu.scoa.financeiro.aplicacao.academico.SituacaoInscricaoFinanceira;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalcularMensalidadeTest {
    @Test
    void calculaValorFixoParaCompetenciaCoberta() {
        var contrato = contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 1, 1), null, 42L);

        var memoria = new CalcularMensalidade().executar(contrato, YearMonth.of(2026, 3), null);

        assertEquals(contrato.id(), memoria.contratoId());
        assertEquals(YearMonth.of(2026, 3), memoria.competencia());
        assertEquals(contrato.modalidade().tipo(), memoria.modalidade());
        assertEquals(0, contrato.modalidade().valor().compareTo(memoria.tarifa()));
        assertEquals(0, new BigDecimal("250.00").compareTo(memoria.valorBase()));
        assertNull(memoria.cargaHoraria());
    }

    @Test
    void calculaValorPorCargaEGuardaMemoriaAcademica() {
        var contrato = contrato(ModalidadeCobranca.cargaHoraria(new BigDecimal("12.50")),
                LocalDate.of(2026, 1, 1), null, 42L);
        var inscricao = new InscricaoValidaFinanceira(1, 10, 2026, 42, 22, 8,
                SituacaoInscricaoFinanceira.ATIVA, 3);
        var carga = new MemoriaCargaHoraria(8, List.of(inscricao));

        var memoria = new CalcularMensalidade().executar(contrato, YearMonth.of(2026, 3), carga);

        assertEquals(contrato.modalidade().tipo(), memoria.modalidade());
        assertEquals(0, contrato.modalidade().valor().compareTo(memoria.tarifa()));
        assertEquals(0, new BigDecimal("100.00").compareTo(memoria.valorBase()));
        assertSame(carga, memoria.cargaHoraria());
    }

    @Test
    void naoCalculaContratoComVigenciaParcialOuInexistenteNaCompetencia() {
        var calculador = new CalcularMensalidade();
        var parcial = contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 3, 10), null, 42L);
        var encerrado = contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 28), 42L);

        var falhaParcial = assertThrows(FalhaFinanceiro.class,
                () -> calculador.executar(parcial, YearMonth.of(2026, 3), null));
        var falhaEncerrado = assertThrows(FalhaFinanceiro.class,
                () -> calculador.executar(encerrado, YearMonth.of(2026, 3), null));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falhaParcial.codigo());
        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falhaEncerrado.codigo());
    }

    @Test
    void exigeCargaAcademicaDoAlunoDoContratoNaModalidadeHoraria() {
        var contrato = contrato(ModalidadeCobranca.cargaHoraria(new BigDecimal("12.50")),
                LocalDate.of(2026, 1, 1), null, 42L);
        var carga = new MemoriaCargaHoraria(8, List.of(new InscricaoValidaFinanceira(
                1, 10, 2026, 43, 22, 8, SituacaoInscricaoFinanceira.ATIVA, 3)));

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new CalcularMensalidade().executar(contrato, YearMonth.of(2026, 3), carga));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    private ContratoFinanceiro contrato(ModalidadeCobranca modalidade, LocalDate inicio, LocalDate fim,
            Long alunoId) {
        return new ContratoFinanceiro(1, 42, alunoId, inicio, fim, true, modalidade);
    }
}
