package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import java.util.List;
public final class ConsultarObra {
    private final RepositorioObras repositorio;
    public ConsultarObra(RepositorioObras repositorio) {
        this.repositorio = repositorio;
    }
    public Obra executar(long obraId) {
        if (obraId <= 0) throw new CadastroObraException(ErroCadastroObra.ENTRADA_INVALIDA);
        return repositorio.consultar(obraId).orElseThrow(
                () -> new CadastroObraException(ErroCadastroObra.OBRA_NAO_ENCONTRADA));
    }
    public Obra porCodigo(int codigo) {
        if (codigo <= 0) throw new CadastroObraException(ErroCadastroObra.ENTRADA_INVALIDA);
        return repositorio.consultarPorCodigo(codigo).orElseThrow(
                () -> new CadastroObraException(ErroCadastroObra.OBRA_NAO_ENCONTRADA));
    }
    public List<Obra> listar() {
        return repositorio.listar();
    }
}