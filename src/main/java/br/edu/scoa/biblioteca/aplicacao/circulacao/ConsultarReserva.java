package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.util.List;
public final class ConsultarReserva {
    private final RepositorioReservas repositorio;
    public ConsultarReserva(RepositorioReservas repositorio) {
        this.repositorio = repositorio;
    }
    public Reserva executar(long reservaId) {
        if (reservaId <= 0) throw new ReservaException(ErroReserva.ENTRADA_INVALIDA);
        return repositorio.consultar(reservaId).orElseThrow(
                () -> new ReservaException(ErroReserva.RESERVA_NAO_ENCONTRADA));
    }
    public List<Reserva> listar() {
        return repositorio.listar();
    }
}