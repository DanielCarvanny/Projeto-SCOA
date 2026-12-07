package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.Pendencia;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
public final class ConsultarPendencia {
    private final RepositorioEmprestimos emprestimos;
    private final RepositorioMultas multas;
    private final Clock relogio;
    public ConsultarPendencia(RepositorioEmprestimos emprestimos, RepositorioMultas multas, Clock relogio) {
        this.emprestimos = emprestimos;
        this.multas = multas;
        this.relogio = relogio;
    }
    public Pendencia executar(long pessoaId) {
        if (pessoaId <= 0) throw new AtendimentoException(ErroAtendimento.ENTRADA_INVALIDA);
        LocalDate hoje = LocalDate.now(relogio);
        int emAtraso = 0;
        for (Emprestimo emprestimo : emprestimos.listar()) {
            if (emprestimo.pessoaId() == pessoaId && emprestimo.dataDevolucaoReal() == null && emprestimo.dataDevolucao().isBefore(hoje)) emAtraso++;
        }
        BigDecimal totalMultas = BigDecimal.ZERO;
        for (Multa multa : multas.listarPorPessoa(pessoaId)) {
            totalMultas = totalMultas.add(multa.valor());
        }
        boolean temPendencia = emAtraso > 0 || totalMultas.signum() > 0;
        return new Pendencia(pessoaId, emAtraso, totalMultas, temPendencia);
    }
}
