package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioEmprestimos;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioEmprestimosMemoria implements RepositorioEmprestimos {
    private final Map<Long, Emprestimo> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Emprestimo registrar(long exemplarId, long pessoaId, LocalDate dataEmprestimo, LocalDate dataDevolucao) {
        long id = sequencia.incrementAndGet();
        Emprestimo emprestimo = new Emprestimo(id, exemplarId, pessoaId, dataEmprestimo, dataDevolucao, null);
        porId.put(id, emprestimo);
        return emprestimo;
    }
    public Optional<Emprestimo> consultar(long emprestimoId) {
        return Optional.ofNullable(porId.get(emprestimoId));
    }
    public List<Emprestimo> listar() {
        return new ArrayList<>(porId.values());
    }
    public Emprestimo atualizar(Emprestimo emprestimo) {
        porId.put(emprestimo.id(), emprestimo);
        return emprestimo;
    }
}
