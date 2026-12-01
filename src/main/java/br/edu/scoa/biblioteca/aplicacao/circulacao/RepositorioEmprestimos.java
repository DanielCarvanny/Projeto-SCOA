package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface RepositorioEmprestimos {
    Emprestimo registrar(long exemplarId, long pessoaId, LocalDate dataEmprestimo, LocalDate dataDevolucao);
    Optional<Emprestimo> consultar(long emprestimoId);
    List<Emprestimo> listar();
    Emprestimo atualizar(Emprestimo emprestimo);
}
