package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import java.util.List;
public final class ConsultarRenovacao {
    private final RepositorioRenovacoes repositorio;
    public ConsultarRenovacao(RepositorioRenovacoes repositorio) {
        this.repositorio = repositorio;
    }
    public List<Renovacao> listar() {
        return repositorio.listar();
    }
    public List<Renovacao> listarPorEmprestimo(long emprestimoId) {
        if (emprestimoId <= 0) throw new RenovacaoException(ErroRenovacao.ENTRADA_INVALIDA);
        return repositorio.listarPorEmprestimo(emprestimoId);
    }
}