package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.util.List;
import java.util.Optional;
public interface RepositorioAutores {
    Autor cadastrar(String nome);
    Optional<Autor> consultar(long autorId);
    List<Autor> listar();
    void vincular(long autorId, long obraId);
    List<Autor> listarPorObra(long obraId);
}