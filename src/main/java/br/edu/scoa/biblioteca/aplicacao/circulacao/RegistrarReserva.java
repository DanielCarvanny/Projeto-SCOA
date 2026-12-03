package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.time.Clock;
import java.time.LocalDate;
public final class RegistrarReserva {
    private final RepositorioReservas reservas;
    private final RepositorioObras obras;
    private final Clock relogio;
    public RegistrarReserva(RepositorioReservas reservas, RepositorioObras obras, Clock relogio) {
        this.reservas = reservas;
        this.obras = obras;
        this.relogio = relogio;
    }
    public Reserva executar(long obraId, long pessoaId) {
        if (obraId <= 0 || pessoaId <= 0) {
            throw new ReservaException(ErroReserva.ENTRADA_INVALIDA);
        }
        if (obras.consultar(obraId).isEmpty()) {
            throw new ReservaException(ErroReserva.OBRA_NAO_ENCONTRADA);
        }
        LocalDate dataReserva = LocalDate.now(relogio);
        return reservas.registrar(obraId, pessoaId, dataReserva, "ATIVA");
    }
}