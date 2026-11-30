package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
public final class CadastrarExemplar {
    private final RepositorioExemplares repositorio;
    private final RepositorioObras obras;
    public CadastrarExemplar(RepositorioExemplares repositorio, RepositorioObras obras) {
        this.repositorio = repositorio;
        this.obras = obras;
    }
    public Exemplar executar(String numeroTombo, long obraId) {
        if (numeroTombo == null || numeroTombo.isBlank() || obraId <= 0) {
            throw new CadastroExemplarException(ErroCadastroExemplar.ENTRADA_INVALIDA);
        }
        if (obras.consultar(obraId).isEmpty()) {
            throw new CadastroExemplarException(ErroCadastroExemplar.OBRA_NAO_ENCONTRADA);
        }
        return repositorio.cadastrar(numeroTombo, obraId);
    }
}
