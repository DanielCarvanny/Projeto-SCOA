package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
public final class CadastrarObra {
    private final RepositorioObras repositorio;
    public CadastrarObra(RepositorioObras repositorio) {
        this.repositorio = repositorio;
    }
    public Obra executar(int codigo, String titulo, int anoPublicacao) {
        if (codigo <= 0 || anoPublicacao <= 0 || titulo == null || titulo.isBlank()) {
            throw new CadastroObraException(ErroCadastroObra.ENTRADA_INVALIDA);
        }
        return repositorio.cadastrar(codigo, titulo, anoPublicacao);
    }
}