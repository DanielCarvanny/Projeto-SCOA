package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConsultarCargaHorariaMensalidadeTest {
    @Test
    void consultaMatriculaEPeriodoECalculaCargaAtiva() {
        var consulta = new ConsultaFake(List.of(
                inscricao(1, SituacaoInscricaoFinanceira.ATIVA, 18),
                inscricao(2, SituacaoInscricaoFinanceira.CANCELADA, 12),
                inscricao(3, SituacaoInscricaoFinanceira.ATIVA, 24)));

        var memoria = new ConsultarCargaHorariaMensalidade(consulta).executar(101, 20262, 42);

        assertEquals(101, consulta.matriculaId);
        assertEquals(20262, consulta.periodoId);
        assertEquals(42, memoria.cargaHoraria());
        assertEquals(List.of(1L, 3L), memoria.inscricoes().stream()
                .map(InscricaoValidaFinanceira::inscricaoId).toList());
    }

    @Test
    void naoConverteFalhaAcademicaEmCargaZerada() {
        ConsultaInscricoesAcademicas consulta = (matriculaId, periodoId) -> {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL);
        };

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new ConsultarCargaHorariaMensalidade(consulta).executar(101, 20262, 42));

        assertEquals(FalhaFinanceiro.Codigo.INDISPONIVEL, falha.codigo());
    }

    @Test
    void recusaIdsInvalidosAntesDeConsultarAcademico() {
        var consulta = new ConsultaFake(List.of());

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> new ConsultarCargaHorariaMensalidade(consulta).executar(0, 20262, 42));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(consulta.matriculaId);
    }

    private InscricaoValidaFinanceira inscricao(long id, SituacaoInscricaoFinanceira situacao, int carga) {
        return new InscricaoValidaFinanceira(id, 101, 20262, 42, id + 10, carga, situacao, 1);
    }

    private static final class ConsultaFake implements ConsultaInscricoesAcademicas {
        private final List<InscricaoValidaFinanceira> inscricoes;
        private Long matriculaId;
        private Long periodoId;

        private ConsultaFake(List<InscricaoValidaFinanceira> inscricoes) {
            this.inscricoes = inscricoes;
        }

        @Override
        public List<InscricaoValidaFinanceira> consultarInscricoesValidas(long matriculaId, long periodoId) {
            this.matriculaId = matriculaId;
            this.periodoId = periodoId;
            return inscricoes;
        }
    }
}
