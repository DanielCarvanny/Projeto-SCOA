package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface RepositorioReservas {
    Reserva registrar(long obraId, long pessoaId, LocalDate dataReserva, String status);
    Optional<Reserva> consultar(long reservaId);
    List<Reserva> listar();
}