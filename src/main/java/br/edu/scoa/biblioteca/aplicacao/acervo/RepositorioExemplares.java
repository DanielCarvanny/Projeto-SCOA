package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import java.util.List;
import java.util.Optional;
public interface RepositorioExemplares {
    Exemplar cadastrar(String numeroTombo, long obraId);
    Optional<Exemplar> consultar(long exemplarId);
    Optional<Exemplar> consultarPorTombo(String numeroTombo);
    List<Exemplar> listar();
    Exemplar atualizar(Exemplar exemplar);
}