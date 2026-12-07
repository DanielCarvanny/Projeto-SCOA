package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import java.util.List;
public final class ConsultarAviso {
    private final RepositorioAvisos repositorio;
    public ConsultarAviso(RepositorioAvisos repositorio) {
        this.repositorio = repositorio;
    }
    public Aviso executar(long avisoId) {
        if (avisoId <= 0) throw new AvisoException(ErroAviso.ENTRADA_INVALIDA);
        return repositorio.consultar(avisoId).orElseThrow(
                () -> new AvisoException(ErroAviso.AVISO_NAO_ENCONTRADO));
    }
    public List<Aviso> listar() {
        return repositorio.listar();
    }
}