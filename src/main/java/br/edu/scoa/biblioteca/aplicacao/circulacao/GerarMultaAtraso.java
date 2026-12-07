package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
public final class GerarMultaAtraso {
    private final RepositorioMultas multas;
    private final RepositorioEmprestimos emprestimos;
    private final BigDecimal valorPorDia;
    private final Clock relogio;
    public GerarMultaAtraso(RepositorioMultas multas, RepositorioEmprestimos emprestimos, BigDecimal valorPorDia, Clock relogio) {
        this.multas = multas;
        this.emprestimos = emprestimos;
        this.valorPorDia = valorPorDia;
        this.relogio = relogio;
    }
    public Multa executar(long emprestimoId) {
        if (emprestimoId <= 0) {
            throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        }
        Emprestimo emprestimo = emprestimos.consultar(emprestimoId).orElseThrow(
                () -> new MultaException(ErroMulta.EMPRESTIMO_NAO_ENCONTRADO));
        LocalDate devolucaoReal = emprestimo.dataDevolucaoReal();
        if (devolucaoReal == null || !devolucaoReal.isAfter(emprestimo.dataDevolucao())) {
            throw new MultaException(ErroMulta.EMPRESTIMO_SEM_ATRASO);
        }
        long diasAtraso = ChronoUnit.DAYS.between(emprestimo.dataDevolucao(), devolucaoReal);
        BigDecimal valor = valorPorDia.multiply(BigDecimal.valueOf(diasAtraso));
        return multas.registrar(emprestimoId, emprestimo.pessoaId(), valor, TipoMulta.ATRASO, LocalDate.now(relogio));
    }
}