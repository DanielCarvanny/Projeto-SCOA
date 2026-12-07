package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalcularCargaHorariaTest {
    @Test
    void somaInscricoesAtivasEGuardaVersoesEmOrdem() {
        var inscricoes = List.of(
                new InscricaoValidaFinanceira(15, 101, 20262, 42, 8, 20, SituacaoInscricaoFinanceira.ATIVA, 3),
                new InscricaoValidaFinanceira(9, 101, 20262, 42, 4, 12, SituacaoInscricaoFinanceira.ATIVA, 2),
                new InscricaoValidaFinanceira(12, 101, 20262, 42, 6, 30, SituacaoInscricaoFinanceira.CANCELADA, 4));

        var memoria = new CalcularCargaHoraria().executar(101, 20262, 42, inscricoes);

        assertEquals(32, memoria.cargaHoraria());
        assertEquals(List.of(9L, 15L), memoria.inscricoes().stream()
                .map(InscricaoValidaFinanceira::inscricaoId).toList());
        assertEquals(2, memoria.inscricoes().getFirst().versao());
    }

    @Test
    void retornaCargaZeradaSemInscricoesAtivas() {
        var memoria = new CalcularCargaHoraria().executar(101, 20262, 42, List.of());

        assertEquals(0, memoria.cargaHoraria());
        assertTrue(memoria.inscricoes().isEmpty());
    }

    @Test
    void recusaInscricaoAtivaDuplicada() {
        var inscricao = new InscricaoValidaFinanceira(9, 101, 20262, 42, 4, 12, SituacaoInscricaoFinanceira.ATIVA, 1);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new CalcularCargaHoraria().executar(101, 20262, 42, List.of(inscricao, inscricao)));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    @Test
    void recusaInscricoesDeOutraMatriculaOuAluno() {
        var inscricao = new InscricaoValidaFinanceira(9, 102, 20262, 43, 4, 12, SituacaoInscricaoFinanceira.ATIVA, 1);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new CalcularCargaHoraria().executar(101, 20262, 42, List.of(inscricao)));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    @Test
    void recusaCargaTotalQueExcedeInteiro() {
        var inscricoes = List.of(
                new InscricaoValidaFinanceira(1, 101, 20262, 42, 4, Integer.MAX_VALUE, SituacaoInscricaoFinanceira.ATIVA, 1),
                new InscricaoValidaFinanceira(2, 101, 20262, 42, 5, 1, SituacaoInscricaoFinanceira.ATIVA, 1));

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new CalcularCargaHoraria().executar(101, 20262, 42, inscricoes));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }
}
