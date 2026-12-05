package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioReservasMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.circulacao.ErroReserva.*;
class RegistrarReservaTest {
    private final RepositorioObras obras = new RepositorioObrasMemoria();
    private final RepositorioReservas reservas = new RepositorioReservasMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 1, 10).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final RegistrarReserva registrar = new RegistrarReserva(reservas, obras, relogio);
    private final Obra obra = obras.cadastrar(1, "Dom Casmurro", 1899);
    @Test void registraReservaAtivaComDataDeHoje() {
        Reserva reserva = registrar.executar(obra.id(), 42);
        assertAll(() -> assertEquals(1, reserva.id()),
            () -> assertEquals(obra.id(), reserva.obraId()),
            () -> assertEquals(42, reserva.pessoaId()),
            () -> assertEquals(LocalDate.of(2026, 1, 10), reserva.dataReserva()),
            () -> assertEquals("ATIVA", reserva.status()));
    }
    @Test void recusaReservaDeObraInexistente() {
        assertErro(OBRA_NAO_ENCONTRADA, () -> registrar.executar(999, 42));
        assertTrue(reservas.listar().isEmpty());
    }
    @ParameterizedTest @ValueSource(longs = {0, -1})
    void recusaObraIdInvalido(long obraId) {
        assertErro(ENTRADA_INVALIDA, () -> registrar.executar(obraId, 42));
        assertTrue(reservas.listar().isEmpty());
    }
    @ParameterizedTest @ValueSource(longs = {0, -1})
    void recusaPessoaIdInvalido(long pessoaId) {
        assertErro(ENTRADA_INVALIDA, () -> registrar.executar(obra.id(), pessoaId));
        assertTrue(reservas.listar().isEmpty());
    }
    private void assertErro(ErroReserva esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(ReservaException.class, acao::run).codigo());
    }
}