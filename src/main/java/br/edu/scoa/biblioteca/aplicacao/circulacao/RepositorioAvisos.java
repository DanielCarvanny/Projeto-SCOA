package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface RepositorioAvisos {
    Aviso registrar(long emprestimoId, long pessoaId, LocalDate dataVencimento, LocalDate dataAviso, String resultado);
    Optional<Aviso> consultar(long avisoId);
    List<Aviso> listar();
    List<Aviso> listarPorEmprestimo(long emprestimoId);
    Aviso atualizar(Aviso aviso);
}