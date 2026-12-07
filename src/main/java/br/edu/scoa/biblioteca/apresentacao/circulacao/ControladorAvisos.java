package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.AvisoException;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarAviso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroAviso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.GerarAvisos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarResultadoAviso;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import java.util.List;
public final class ControladorAvisos {
    private final GerarAvisos gerar;
    private final RegistrarResultadoAviso registrarResultado;
    private final ConsultarAviso consultar;
    public ControladorAvisos(GerarAvisos gerar, RegistrarResultadoAviso registrarResultado, ConsultarAviso consultar) {
        this.gerar = gerar;
        this.registrarResultado = registrarResultado;
        this.consultar = consultar;
    }
    public List<Aviso> gerarAvisos() {
        return gerar.executar();
    }
    public Aviso registrarResultado(String avisoId, String resultado) {
        return registrarResultado.executar(inteiroLongo(avisoId), resultado);
    }
    public List<Aviso> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof AvisoException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe um aviso valido e um resultado.";
                case AVISO_NAO_ENCONTRADO -> "Aviso nao encontrado.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new AvisoException(ErroAviso.ENTRADA_INVALIDA);
        }
    }
}