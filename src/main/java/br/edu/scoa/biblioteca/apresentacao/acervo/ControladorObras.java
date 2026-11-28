package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastroObraException;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroObra;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import java.util.List;
public final class ControladorObras {
    private final CadastrarObra cadastrar;
    private final ConsultarObra consultar;
    public ControladorObras(CadastrarObra cadastrar, ConsultarObra consultar) {
        this.cadastrar = cadastrar;
        this.consultar = consultar;
    }
    public Obra cadastrar(String codigo, String titulo, String anoPublicacao) {
        return cadastrar.executar(inteiro(codigo), titulo, inteiro(anoPublicacao));
    }
    public List<Obra> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof CadastroObraException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe codigo e ano positivos e um titulo.";
                case CODIGO_JA_CADASTRADO -> "Ja existe uma obra com este codigo.";
                case OBRA_NAO_ENCONTRADA -> "Obra nao encontrada.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static int inteiro(String entrada) {
        try {
            return Integer.parseInt(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new CadastroObraException(ErroCadastroObra.ENTRADA_INVALIDA);
        }
    }
}