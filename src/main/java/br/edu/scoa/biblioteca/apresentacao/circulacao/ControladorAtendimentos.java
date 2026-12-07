package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.AtendimentoException;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarAtendimento;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarPendencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ErroAtendimento;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarAtendimento;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import br.edu.scoa.biblioteca.dominio.circulacao.Pendencia;
import java.util.List;
public final class ControladorAtendimentos {
    private final RegistrarAtendimento registrar;
    private final ConsultarAtendimento consultar;
    private final ConsultarPendencia pendencia;
    public ControladorAtendimentos(RegistrarAtendimento registrar, ConsultarAtendimento consultar, ConsultarPendencia pendencia) {
        this.registrar = registrar;
        this.consultar = consultar;
        this.pendencia = pendencia;
    }
    public Atendimento registrar(String emprestimoId, String atendenteId) {
        return registrar.executar(inteiroLongo(emprestimoId), inteiroLongo(atendenteId));
    }
    public List<Atendimento> listar() {
        return consultar.listar();
    }
    public Pendencia consultarPendencia(String pessoaId) {
        return pendencia.executar(inteiroLongo(pessoaId));
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof AtendimentoException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe um emprestimo e um atendente validos (numeros positivos).";
                case EMPRESTIMO_NAO_ENCONTRADO -> "Emprestimo nao encontrado.";
                case ATENDENTE_NAO_AUTORIZADO -> "Atendente sem autorizacao para a operacao.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new AtendimentoException(ErroAtendimento.ENTRADA_INVALIDA);
        }
    }
}
