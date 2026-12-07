package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoGerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.GerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioMensalidades;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import java.awt.Component;
import java.awt.Container;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelGerarCobrancaMensalTest {
    @Test
    void mostraDadosParaGerarCobrancaSemSolicitarUsuarioManualmente() {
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
        RepositorioMensalidades mensalidades = (usuarioId, cobranca, memoria) -> cobranca;
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> true;
        var gerar = new GerarCobrancaMensal(contratos, mensalidades, acesso,
                (matriculaId, periodoId) -> java.util.List.of());
        var controlador = new ControladorGerarCobrancaMensal(gerar, 7);
        var painel = new PainelGerarCobrancaMensal(controlador);

        assertNotNull(buscar(painel, "contratoCobrancaMensal", JTextField.class));
        assertNotNull(buscar(painel, "competenciaCobrancaMensal", JTextField.class));
        assertNotNull(buscar(painel, "vencimentoCobrancaMensal", JTextField.class));
        assertNotNull(buscar(painel, "matriculaCobrancaMensal", JTextField.class));
        assertNotNull(buscar(painel, "periodoCobrancaMensal", JTextField.class));
        assertNotNull(buscar(painel, "gerarCobrancaMensal", JButton.class));
        assertNull(buscar(painel, "usuarioId", JTextField.class));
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
