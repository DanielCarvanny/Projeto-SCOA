package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
public final class CadastrarAutor {
    private final RepositorioAutores repositorio;
    public CadastrarAutor(RepositorioAutores repositorio) {
        this.repositorio = repositorio;
    }
    public Autor executar(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new CadastroAutorException(ErroCadastroAutor.ENTRADA_INVALIDA);
        }
        return repositorio.cadastrar(nome);
    }
}