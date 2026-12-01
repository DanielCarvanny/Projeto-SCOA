package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.EmprestimoException;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RealizarEmprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarDevolucao;
import java.util.List;
public final class ControladorEmprestimos {
    private final RealizarEmprestimo realizar;
    private final RegistrarDevolucao devolucao;
    private final ConsultarEmprestimo consultar;
    public ControladorEmprestimos(RealizarEmprestimo realizar, RegistrarDevolucao devolucao, ConsultarEmprestimo consultar) {
        this.realizar = realizar;
        this.devolucao = devolucao;
        this.consultar = consultar;
    }
    public Emprestimo realizar(String exemplarId, String pessoaId, String diasPrazo) {
        return realizar.executar(inteiroLongo(exemplarId), inteiroLongo(pessoaId), inteiro(diasPrazo));
    }
        public Emprestimo devolver(String emprestimoId) {
        return devolucao.executar(inteiroLongo(emprestimoId));
    }
    public List<Emprestimo> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof EmprestimoException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe exemplar, pessoa e prazo validos (numeros positivos).";
                case EXEMPLAR_NAO_ENCONTRADO -> "Exemplar nao encontrado.";
                case EXEMPLAR_INDISPONIVEL -> "Exemplar indisponivel. Ja esta emprestado.";
                case EMPRESTIMO_NAO_ENCONTRADO -> "Emprestimo nao encontrado.";
                case EMPRESTIMO_JA_DEVOLVIDO -> "Este emprestimo ja foi devolvido.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new EmprestimoException(ErroEmprestimo.ENTRADA_INVALIDA);
        }
    }
    private static int inteiro(String entrada) {
        try {
            return Integer.parseInt(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new EmprestimoException(ErroEmprestimo.ENTRADA_INVALIDA);
        }
    }
}