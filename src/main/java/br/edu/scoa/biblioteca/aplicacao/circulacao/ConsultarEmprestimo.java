package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.util.List;
public final class ConsultarEmprestimo {
    private final RepositorioEmprestimos repositorio;
    public ConsultarEmprestimo(RepositorioEmprestimos repositorio) {
        this.repositorio = repositorio;
    }
    public Emprestimo executar(long emprestimoId) {
        if (emprestimoId <= 0) throw new EmprestimoException(ErroEmprestimo.ENTRADA_INVALIDA);
        return repositorio.consultar(emprestimoId).orElseThrow(
                () -> new EmprestimoException(ErroEmprestimo.EMPRESTIMO_NAO_ENCONTRADO));
    }
    public List<Emprestimo> listar() {
        return repositorio.listar();
    }
}