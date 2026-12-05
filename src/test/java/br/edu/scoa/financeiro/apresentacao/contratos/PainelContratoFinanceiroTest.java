package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.aplicacao.contratos.AcessoContratosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.RegistrarContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.util.Optional;
import java.awt.Component;
import java.awt.Container;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;

class PainelContratoFinanceiroTest {
    @Test
    void apresentaCamposDeContratoSemCampoDeUsuarioOperador() {
        AcessoContratosFinanceiros acesso = (usuarioId, pessoaId) -> true;
        RepositorioContratosFinanceiros repositorio = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato) {
                return contrato;
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                return Optional.empty();
            }
        };
        var controlador = new ControladorContratosFinanceiros(new RegistrarContratoFinanceiro(acesso, repositorio), 7);
        var painel = new PainelContratoFinanceiro(controlador);

        assertNotNull(buscar(painel, "pessoaId", JTextField.class));
        assertNotNull(buscar(painel, "alunoId", JTextField.class));
        assertNotNull(buscar(painel, "vigenciaInicio", JTextField.class));
        assertNotNull(buscar(painel, "vigenciaFim", JTextField.class));
        assertNotNull(buscar(painel, "tipoModalidade", JComboBox.class));
        assertNotNull(buscar(painel, "salvarContrato", JButton.class));
        assertNull(buscar(painel, "usuarioId", JTextField.class));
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
