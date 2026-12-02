package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastroAutorException;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarAutor;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.util.List;
public final class ControladorAutores {
    private final CadastrarAutor cadastrar;
    private final ConsultarAutor consultar;
    public ControladorAutores(CadastrarAutor cadastrar, ConsultarAutor consultar) {
        this.cadastrar = cadastrar;
        this.consultar = consultar;
    }
    public Autor cadastrar(String nome) {
        return cadastrar.executar(nome);
    }
    public List<Autor> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof CadastroAutorException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe o nome do autor.";
                case AUTOR_NAO_ENCONTRADO -> "Autor nao encontrado.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
}