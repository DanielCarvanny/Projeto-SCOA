package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
public final class RegistrarMultaDano {
    private final RepositorioMultas multas;
    private final RepositorioEmprestimos emprestimos;
    private final Clock relogio;
    public RegistrarMultaDano(RepositorioMultas multas, RepositorioEmprestimos emprestimos, Clock relogio) {
        this.multas = multas;
        this.emprestimos = emprestimos;
        this.relogio = relogio;
    }
    public Multa executar(long emprestimoId, BigDecimal valor) {
        if (emprestimoId <= 0 || valor == null || valor.signum() <= 0) {
            throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        }
        Emprestimo emprestimo = emprestimos.consultar(emprestimoId).orElseThrow(
                () -> new MultaException(ErroMulta.EMPRESTIMO_NAO_ENCONTRADO));
        return multas.registrar(emprestimoId, emprestimo.pessoaId(), valor, TipoMulta.DANO, LocalDate.now(relogio));
    }
}