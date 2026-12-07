package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.EmprestimoException;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RealizarEmprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarDevolucao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RenovarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RenovacaoException;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroRenovacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import java.util.List;
public final class ControladorEmprestimos {
    private final RealizarEmprestimo realizar;
    private final RegistrarDevolucao devolucao;
    private final ConsultarEmprestimo consultar;
    private final RenovarEmprestimo renovacao;
    public ControladorEmprestimos(RealizarEmprestimo realizar, RegistrarDevolucao devolucao, ConsultarEmprestimo consultar, RenovarEmprestimo renovacao) {
        this.realizar = realizar;
        this.devolucao = devolucao;
        this.consultar = consultar;
        this.renovacao = renovacao;
    }
    public Emprestimo realizar(String exemplarId, String pessoaId, String diasPrazo) {
        return realizar.executar(inteiroLongo(exemplarId), inteiroLongo(pessoaId), inteiro(diasPrazo));
    }
        public Emprestimo devolver(String emprestimoId) {
        return devolucao.executar(inteiroLongo(emprestimoId));
    }
        public Renovacao renovar(String emprestimoId) {
        long id;
        try {
            id = Long.parseLong(emprestimoId == null ? "" : emprestimoId.trim());
        } catch (NumberFormatException ignorada) {
            throw new RenovacaoException(ErroRenovacao.ENTRADA_INVALIDA);
        }
        return renovacao.executar(id);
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
                if (erro instanceof RenovacaoException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe um id de emprestimo valido (numero positivo).";
                case EMPRESTIMO_NAO_ENCONTRADO -> "Emprestimo nao encontrado.";
                case EMPRESTIMO_JA_DEVOLVIDO -> "Este emprestimo ja foi devolvido.";
                case LIMITE_DE_RENOVACOES -> "Limite de renovacoes atingido (maximo duas).";
                case RESERVA_DE_OUTRA_PESSOA -> "Ha reserva de outra pessoa para esta obra. Renovacao bloqueada.";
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