package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import java.util.List;
public final class ConsultarMulta {
    private final RepositorioMultas repositorio;
    public ConsultarMulta(RepositorioMultas repositorio) {
        this.repositorio = repositorio;
    }
    public Multa executar(long multaId) {
        if (multaId <= 0) throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        return repositorio.consultar(multaId).orElseThrow(
                () -> new MultaException(ErroMulta.MULTA_NAO_ENCONTRADA));
    }
    public List<Multa> listar() {
        return repositorio.listar();
    }
    public List<Multa> listarPorPessoa(long pessoaId) {
        if (pessoaId <= 0) throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        return repositorio.listarPorPessoa(pessoaId);
    }
}