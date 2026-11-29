package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import java.util.List;
import java.util.Optional;
public interface RepositorioObras {
    Obra cadastrar(int codigo, String titulo, int anoPublicacao);
    Optional<Obra> consultar(long obraId);
    Optional<Obra> consultarPorCodigo(int codigo);
    List<Obra> listar();
}