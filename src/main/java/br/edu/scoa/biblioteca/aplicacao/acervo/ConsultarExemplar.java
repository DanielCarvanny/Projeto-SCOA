package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import java.util.List;
public final class ConsultarExemplar {
    private final RepositorioExemplares repositorio;
    public ConsultarExemplar(RepositorioExemplares repositorio) {
        this.repositorio = repositorio;
    }
    public Exemplar executar(long exemplarId) {
        if (exemplarId <= 0) throw new CadastroExemplarException(ErroCadastroExemplar.ENTRADA_INVALIDA);
        return repositorio.consultar(exemplarId).orElseThrow(
                () -> new CadastroExemplarException(ErroCadastroExemplar.EXEMPLAR_NAO_ENCONTRADO));
    }
    public Exemplar porTombo(String numeroTombo) {
        if (numeroTombo == null || numeroTombo.isBlank())
            throw new CadastroExemplarException(ErroCadastroExemplar.ENTRADA_INVALIDA);
        return repositorio.consultarPorTombo(numeroTombo).orElseThrow(
                () -> new CadastroExemplarException(ErroCadastroExemplar.EXEMPLAR_NAO_ENCONTRADO));
    }
    public List<Exemplar> listar() {
        return repositorio.listar();
    }
}