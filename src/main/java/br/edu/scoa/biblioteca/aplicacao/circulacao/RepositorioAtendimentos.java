package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface RepositorioAtendimentos {
    Atendimento registrar(long emprestimoId, long atendenteId, LocalDate data);
    Optional<Atendimento> consultar(long atendimentoId);
    List<Atendimento> listar();
    List<Atendimento> listarPorEmprestimo(long emprestimoId);
}
