package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioReservas;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioReservasMemoria implements RepositorioReservas {
    private final Map<Long, Reserva> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Reserva registrar(long obraId, long pessoaId, LocalDate dataReserva, String status) {
        long id = sequencia.incrementAndGet();
        Reserva reserva = new Reserva(id, obraId, pessoaId, dataReserva, status);
        porId.put(id, reserva);
        return reserva;
    }
    public Optional<Reserva> consultar(long reservaId) {
        return Optional.ofNullable(porId.get(reservaId));
    }
    public List<Reserva> listar() {
        return new ArrayList<>(porId.values());
    }
}