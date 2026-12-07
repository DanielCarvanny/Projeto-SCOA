package br.edu.scoa.biblioteca.aplicacao.acervo;
public final class VincularAutorObra {
    private final RepositorioAutores autores;
    private final RepositorioObras obras;
    public VincularAutorObra(RepositorioAutores autores, RepositorioObras obras) {
        this.autores = autores;
        this.obras = obras;
    }
    public void executar(long autorId, long obraId) {
        if (autorId <= 0 || obraId <= 0) {
            throw new CadastroAutorException(ErroCadastroAutor.ENTRADA_INVALIDA);
        }
        if (autores.consultar(autorId).isEmpty()) {
            throw new CadastroAutorException(ErroCadastroAutor.AUTOR_NAO_ENCONTRADO);
        }
        if (obras.consultar(obraId).isEmpty()) {
            throw new CadastroAutorException(ErroCadastroAutor.OBRA_NAO_ENCONTRADA);
        }
        autores.vincular(autorId, obraId);
    }
}