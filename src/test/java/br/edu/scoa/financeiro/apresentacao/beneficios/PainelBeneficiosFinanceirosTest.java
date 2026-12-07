package br.edu.scoa.financeiro.apresentacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.beneficios.AcessoBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.beneficios.RegistrarBeneficio;
import br.edu.scoa.financeiro.aplicacao.beneficios.ConsultarBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.beneficios.RepositorioBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import java.awt.Component;
import java.awt.Container;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelBeneficiosFinanceirosTest {
    @Test
    void mostraCamposDoCadastroDeBeneficio() {
        RepositorioContratosFinanceiros contratos = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                return Optional.empty();
            }
        };
        RepositorioBeneficiosFinanceiros beneficios = new RepositorioBeneficiosFinanceiros() {
            @Override
            public br.edu.scoa.financeiro.dominio.Beneficio salvar(long usuarioId, String operacaoId,
                    br.edu.scoa.financeiro.dominio.Beneficio beneficio) {
                return beneficio;
            }

            @Override
            public java.util.List<br.edu.scoa.financeiro.dominio.Beneficio> consultarPorContrato(long contratoId) {
                return java.util.List.of();
            }
        };
        AcessoBeneficiosFinanceiros acesso = (usuarioId, pessoaId) -> true;
        var caso = new RegistrarBeneficio(contratos, beneficios, acesso);
        var consultar = new ConsultarBeneficiosFinanceiros(contratos, beneficios, acesso);
        var painel = new PainelBeneficiosFinanceiros(new ControladorBeneficiosFinanceiros(caso, consultar, 7));

        assertNotNull(buscar(painel, "contratoBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "tipoBeneficio", JComboBox.class));
        assertNotNull(buscar(painel, "descricaoBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "percentualBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "inicioBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "fimBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "categoriaBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "fonteBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "taxaJurosBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "programaBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "agenteBeneficio", JTextField.class));
        assertNotNull(buscar(painel, "adimplenteBeneficio", JCheckBox.class));
        assertNotNull(buscar(painel, "registrarBeneficio", JButton.class));
        assertNotNull(buscar(painel, "consultarBeneficios", JButton.class));
        assertNotNull(buscar(painel, "listaBeneficios", JTextArea.class));
    }

    private <T extends Component> T buscar(Container painel, String nome, Class<T> tipo) {
        for (var componente : painel.getComponents()) {
            if (tipo.isInstance(componente) && nome.equals(componente.getName())) {
                return tipo.cast(componente);
            }
            if (componente instanceof Container grupo) {
                var encontrado = buscar(grupo, nome, tipo);
                if (encontrado != null) return encontrado;
            }
        }
        return null;
    }
}
