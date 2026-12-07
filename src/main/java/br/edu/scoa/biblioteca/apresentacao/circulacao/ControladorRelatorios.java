package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarMulta;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroMulta;
import br.edu.scoa.biblioteca.aplicacao.circulacao.MultaException;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
public final class ControladorRelatorios {
    private final ConsultarEmprestimo consultarEmprestimo;
    private final ConsultarMulta consultarMulta;
    private final Clock relogio;
    public ControladorRelatorios(ConsultarEmprestimo consultarEmprestimo, ConsultarMulta consultarMulta, Clock relogio) {
        this.consultarEmprestimo = consultarEmprestimo;
        this.consultarMulta = consultarMulta;
        this.relogio = relogio;
    }
    public List<Emprestimo> emprestimosEmAtraso() {
        LocalDate hoje = LocalDate.now(relogio);
        List<Emprestimo> atraso = new ArrayList<>();
        for (Emprestimo emprestimo : consultarEmprestimo.listar()) {
            if (emprestimo.dataDevolucaoReal() == null && emprestimo.dataDevolucao().isBefore(hoje)) atraso.add(emprestimo);
        }
        return atraso;
    }
    public List<Multa> multasPorPessoa(String pessoaId) {
        return consultarMulta.listarPorPessoa(inteiroLongo(pessoaId));
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof MultaException) {
            return "Informe um id de pessoa valido (numero positivo).";
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new MultaException(ErroMulta.ENTRADA_INVALIDA);
        }
    }
}