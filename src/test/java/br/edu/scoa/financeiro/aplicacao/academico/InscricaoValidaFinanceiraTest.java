package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InscricaoValidaFinanceiraTest {
    @Test
    void aceitaInscricaoAcademicaComVersaoEValoresValidos() {
        var inscricao = new InscricaoValidaFinanceira(12, 101, 20262, 42, 31, 60, SituacaoInscricaoFinanceira.ATIVA, 2);

        assertEquals(12, inscricao.inscricaoId());
        assertEquals(101, inscricao.matriculaId());
        assertEquals(20262, inscricao.periodoId());
        assertEquals(42, inscricao.alunoId());
        assertEquals(31, inscricao.disciplinaId());
        assertEquals(60, inscricao.cargaHoraria());
        assertEquals(SituacaoInscricaoFinanceira.ATIVA, inscricao.situacao());
        assertEquals(2, inscricao.versao());
    }

    @Test
    void recusaDadosInvalidosNaRespostaAcademica() {
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(0, 101, 20262, 42, 31, 60, SituacaoInscricaoFinanceira.ATIVA, 1));
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(12, 0, 20262, 42, 31, 60, SituacaoInscricaoFinanceira.ATIVA, 1));
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(12, 101, 0, 42, 31, 60, SituacaoInscricaoFinanceira.ATIVA, 1));
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(12, 101, 20262, 0, 31, 60, SituacaoInscricaoFinanceira.ATIVA, 1));
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(12, 101, 20262, 42, 31, -1, SituacaoInscricaoFinanceira.ATIVA, 1));
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(12, 101, 20262, 42, 31, 60, null, 1));
        assertDadosInvalidos(() -> new InscricaoValidaFinanceira(12, 101, 20262, 42, 31, 60, SituacaoInscricaoFinanceira.ATIVA, 0));
    }

    private void assertDadosInvalidos(Runnable acao) {
        var falha = assertThrows(FalhaFinanceiro.class, acao::run);
        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }
}
