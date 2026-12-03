package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastroAutorException;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarAutor;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.VincularAutorObra;
import java.util.List;
public final class ControladorAutores {
    private final CadastrarAutor cadastrar;
    private final ConsultarAutor consultar;
    private final VincularAutorObra vincular;
    public ControladorAutores(CadastrarAutor cadastrar,VincularAutorObra vincular, ConsultarAutor consultar) {
        this.cadastrar = cadastrar;
        this.vincular = vincular;
        this.consultar = consultar;
    }
    public Autor cadastrar(String nome) {
        return cadastrar.executar(nome);
    }
        public void vincular(String autorId, String obraId) {
        vincular.executar(inteiroLongo(autorId), inteiroLongo(obraId));
    }
    public List<Autor> listarPorObra(String obraId) {
        return consultar.listarPorObra(inteiroLongo(obraId));
    }
    public List<Autor> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof CadastroAutorException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe o nome do autor.";
                case AUTOR_NAO_ENCONTRADO -> "Autor nao encontrado.";
                case OBRA_NAO_ENCONTRADA -> "Obra nao encontrada.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
        private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new CadastroAutorException(ErroCadastroAutor.ENTRADA_INVALIDA);
        }
    }
}