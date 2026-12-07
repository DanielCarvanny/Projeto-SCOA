package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import java.time.LocalDate;
import java.util.List;
public interface RepositorioRenovacoes {
    Renovacao registrar(long emprestimoId, LocalDate dataAnterior, LocalDate dataNova, LocalDate dataRenovacao);
    List<Renovacao> listar();
    List<Renovacao> listarPorEmprestimo(long emprestimoId);
}