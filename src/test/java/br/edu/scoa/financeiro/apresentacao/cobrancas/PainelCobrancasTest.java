package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarCobrancas;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancas;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelCobrancasTest {
    @Test
    void mostraConsultaSemPermitirInformarPessoa() {
        RepositorioCobrancas repositorio = pessoaId -> List.of();
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> true;
        var painel = new PainelCobrancas(new ConsultarCobrancas(repositorio, acesso), 7, 42);

        var atualizar = buscar(painel, "atualizarCobrancas", JButton.class);

        assertEquals("Atualizar cobranças", atualizar.getText());
        assertNull(buscar(painel, "pessoaId", JTextField.class));
        assertEquals("Minhas cobranças", ((javax.swing.JLabel) painel.getComponent(0)).getText());
    }

    private <T extends Component> T buscar(Container painel, String nome, Class<T> tipo) {
        for (var componente : painel.getComponents()) {
            if (tipo.isInstance(componente) && nome.equals(componente.getName())) {
                return tipo.cast(componente);
            }
            if (componente instanceof Container grupo) {
                var encontrado = buscar(grupo, nome, tipo);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }
}
