package br.edu.scoa.academico.aplicacao.rematriculas;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static br.edu.scoa.academico.aplicacao.rematriculas.AvaliarImpedimentosRematricula.*;
import static org.junit.jupiter.api.Assertions.*;

class AvaliarImpedimentosRematriculaTest {
    private static final Instant ATUALIZADO_EM = Instant.parse("2026-11-27T12:00:00Z");

    @Test void permiteQuandoAmbasAsConsultasEstaoLivres() {
        var avaliacao = new AvaliarImpedimentosRematricula(id -> {
            assertEquals(42L, id);
            return List.of();
        }, id -> {
            assertEquals(42L, id);
            return List.of();
        });
        assertTrue(avaliacao.avaliar(42).permiteRematricula());
    }

    @Test void regularizarFinanceiroPreservaBloqueioDaBiblioteca() {
        var financeiro = new Impedimento("1", Situacao.REGULARIZADO, "Quitado", ATUALIZADO_EM);
        var biblioteca = new Impedimento("1", Situacao.ATIVO, "Devolução pendente", ATUALIZADO_EM);
        var avaliacao = new AvaliarImpedimentosRematricula(id -> List.of(financeiro), id -> List.of(biblioteca));
        var resultado = avaliacao.avaliar(42);
        assertFalse(resultado.permiteRematricula());
        assertEquals(Origem.FINANCEIRO, resultado.financeiro().origem());
        assertEquals(Origem.BIBLIOTECA, resultado.biblioteca().origem());
        assertEquals(List.of(biblioteca), resultado.biblioteca().impedimentos());
    }

    @Test void indisponibilidadeBloqueiaSemOcultarAOutraOrigem() {
        var biblioteca = new Impedimento("2", Situacao.ATIVO, "Multa pendente", ATUALIZADO_EM);
        var avaliacao = new AvaliarImpedimentosRematricula(id -> {
            throw new Indisponivel(new IllegalStateException("Provedor indisponível"));
        }, id -> List.of(biblioteca));
        var resultado = avaliacao.avaliar(42);
        assertFalse(resultado.permiteRematricula());
        assertFalse(resultado.financeiro().disponivel());
        assertEquals(List.of(biblioteca), resultado.biblioteca().impedimentos());
    }

    @Test void recusaPessoaInvalidaAntesDeConsultar() {
        var avaliacao = new AvaliarImpedimentosRematricula(id -> fail("Consulta indevida"),
                id -> fail("Consulta indevida"));
        assertThrows(IllegalArgumentException.class, () -> avaliacao.avaliar(0));
    }
}