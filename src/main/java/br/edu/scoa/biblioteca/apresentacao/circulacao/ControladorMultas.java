package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarMulta;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroMulta;
import br.edu.scoa.biblioteca.aplicacao.circulacao.GerarMultaAtraso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.MultaException;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarMultaDano;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import java.math.BigDecimal;
import java.util.List;
public final class ControladorMultas {
    private final GerarMultaAtraso gerarAtraso;
    private final RegistrarMultaDano registrarDano;
    private final ConsultarMulta consultar;
    public ControladorMultas(GerarMultaAtraso gerarAtraso, RegistrarMultaDano registrarDano, ConsultarMulta consultar) {
        this.gerarAtraso = gerarAtraso;
        this.registrarDano = registrarDano;
        this.consultar = consultar;
    }
    public Multa gerarAtraso(String emprestimoId) {
        return gerarAtraso.executar(inteiroLongo(emprestimoId));
    }
    public Multa registrarDano(String emprestimoId, String valor) {
        return registrarDano.executar(inteiroLongo(emprestimoId), decimal(valor));
    }
    public List<Multa> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof MultaException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe um emprestimo valido e um valor positivo.";
                case EMPRESTIMO_NAO_ENCONTRADO -> "Emprestimo nao encontrado.";
                case EMPRESTIMO_SEM_ATRASO -> "Este emprestimo nao esta em atraso.";
                case MULTA_NAO_ENCONTRADA -> "Multa nao encontrada.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        }
    }
    private static BigDecimal decimal(String entrada) {
        try {
            return new BigDecimal((entrada == null ? "" : entrada.trim()).replace(",", "."));
        } catch (NumberFormatException ignorada) {
            throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        }
    }
}