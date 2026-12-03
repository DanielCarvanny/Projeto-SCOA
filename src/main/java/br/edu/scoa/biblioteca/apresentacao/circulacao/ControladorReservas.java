package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ReservaException;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.util.List;
public final class ControladorReservas {
    private final RegistrarReserva registrar;
    private final ConsultarReserva consultar;
    public ControladorReservas(RegistrarReserva registrar, ConsultarReserva consultar) {
        this.registrar = registrar;
        this.consultar = consultar;
    }
    public Reserva registrar(String obraId, String pessoaId) {
        return registrar.executar(inteiroLongo(obraId), inteiroLongo(pessoaId));
    }
    public List<Reserva> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof ReservaException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe obra e pessoa validos (numeros positivos).";
                case OBRA_NAO_ENCONTRADA -> "Obra nao encontrada.";
                case RESERVA_NAO_ENCONTRADA -> "Reserva nao encontrada.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new ReservaException(ErroReserva.ENTRADA_INVALIDA);
        }
    }
}