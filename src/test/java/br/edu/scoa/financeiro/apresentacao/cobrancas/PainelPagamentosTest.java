package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioPagamentos;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelPagamentosTest {
    @Test
    void apresentaCamposDeRecebimentoSemCampoDeResponsavel() {
        RepositorioPagamentos repositorio = new RepositorioPagamentos() {
            @Override
            public Optional<Cobranca> consultarCobranca(long cobrancaId) {
                return Optional.empty();
            }

            @Override
            public List<Pagamento> listarPorCobranca(long cobrancaId) {
                return List.of();
            }

            @Override
            public Pagamento salvar(long usuarioId, Pagamento pagamento) {
                return pagamento;
            }
        };
        AcessoRegistrarPagamento acesso = (usuarioId, pessoaId) -> true;
        var controlador = new ControladorPagamentos(new RegistrarPagamento(repositorio, acesso), 7);
        var painel = new PainelPagamentos(controlador);

        assertNotNull(buscar(painel, "cobrancaIdPagamento", JTextField.class));
        assertNotNull(buscar(painel, "dataPagamento", JTextField.class));
        assertNotNull(buscar(painel, "valorPagamento", JTextField.class));
        assertNotNull(buscar(painel, "formaPagamento", JComboBox.class));
        assertNotNull(buscar(painel, "comprovantePagamento", JTextField.class));
        assertNotNull(buscar(painel, "registrarPagamento", JButton.class));
        assertNull(buscar(painel, "responsavelId", JTextField.class));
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
