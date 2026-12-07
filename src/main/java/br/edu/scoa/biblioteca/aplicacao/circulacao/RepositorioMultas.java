package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface RepositorioMultas {
    Multa registrar(long emprestimoId, long pessoaId, BigDecimal valor, TipoMulta tipo, LocalDate data);
    Optional<Multa> consultar(long multaId);
    List<Multa> listar();
    List<Multa> listarPorPessoa(long pessoaId);
}