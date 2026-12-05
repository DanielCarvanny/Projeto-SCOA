package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastroExemplarException;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroExemplar;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import java.util.List;
public final class ControladorExemplares {
    private final CadastrarExemplar cadastrar;
    private final ConsultarExemplar consultar;
    public ControladorExemplares(CadastrarExemplar cadastrar, ConsultarExemplar consultar) {
        this.cadastrar = cadastrar;
        this.consultar = consultar;
    }
    public Exemplar cadastrar(String numeroTombo, String obraId) {
        return cadastrar.executar(numeroTombo, inteiroLongo(obraId));
    }
    public List<Exemplar> listar() {
        return consultar.listar();
    }
    public static String mensagemErro(Throwable erro) {
        if (erro instanceof CadastroExemplarException falha) {
            return switch (falha.codigo()) {
                case ENTRADA_INVALIDA -> "Informe o numero de tombo e um id de obra valido.";
                case TOMBO_JA_CADASTRADO -> "Ja existe um exemplar com este tombo.";
                case EXEMPLAR_NAO_ENCONTRADO -> "Exemplar nao encontrado.";
                case OBRA_NAO_ENCONTRADA -> "Obra nao encontrada. Cadastre a obra antes do exemplar.";
            };
        }
        return "Nao foi possivel concluir a operacao.";
    }
    private static long inteiroLongo(String entrada) {
        try {
            return Long.parseLong(entrada == null ? "" : entrada.trim());
        } catch (NumberFormatException ignorada) {
            throw new CadastroExemplarException(ErroCadastroExemplar.ENTRADA_INVALIDA);
        }
    }
}