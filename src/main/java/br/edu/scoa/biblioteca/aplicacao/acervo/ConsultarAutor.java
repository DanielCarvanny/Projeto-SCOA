package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.util.List;
public final class ConsultarAutor {
    private final RepositorioAutores repositorio;
    public ConsultarAutor(RepositorioAutores repositorio) {
        this.repositorio = repositorio;
    }
    public Autor executar(long autorId) {
        if (autorId <= 0) throw new CadastroAutorException(ErroCadastroAutor.ENTRADA_INVALIDA);
        return repositorio.consultar(autorId).orElseThrow(
                () -> new CadastroAutorException(ErroCadastroAutor.AUTOR_NAO_ENCONTRADO));
    }
    public List<Autor> listar() {
        return repositorio.listar();
    }
   public List<Autor> listarPorObra(long obraId) {
        if (obraId <= 0) throw new CadastroAutorException(ErroCadastroAutor.ENTRADA_INVALIDA);
        return repositorio.listarPorObra(obraId);
    }
}