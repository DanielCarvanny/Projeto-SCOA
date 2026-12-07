package br.edu.scoa.financeiro.apresentacao.relatorios;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.relatorios.ConsultarRelatorioFinanceiro;
import br.edu.scoa.financeiro.aplicacao.relatorios.RepositorioRelatorioFinanceiro;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import javax.swing.JButton;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelRelatorioFinanceiroTest {
    @Test
    void mostraPessoaEIntervalosSeparadosParaVencimentoERecebimento() {
        RepositorioRelatorioFinanceiro repositorio = (pessoaId, vencimentoInicio, vencimentoFim,
                recebimentoInicio, recebimentoFim) -> new br.edu.scoa.financeiro.aplicacao.relatorios.ResumoFinanceiro(
                        pessoaId, vencimentoInicio, vencimentoFim, recebimentoInicio, recebimentoFim,
                        BigDecimal.ZERO, BigDecimal.ZERO);
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> true;
        var consultar = new ConsultarRelatorioFinanceiro(repositorio, acesso);
        var painel = new PainelRelatorioFinanceiro(new ControladorRelatorioFinanceiro(consultar, 7));

        assertNotNull(buscar(painel, "pessoaRelatorioFinanceiro", JTextField.class));
        assertNotNull(buscar(painel, "vencimentoInicioRelatorio", JTextField.class));
        assertNotNull(buscar(painel, "vencimentoFimRelatorio", JTextField.class));
        assertNotNull(buscar(painel, "recebimentoInicioRelatorio", JTextField.class));
        assertNotNull(buscar(painel, "recebimentoFimRelatorio", JTextField.class));
        assertNotNull(buscar(painel, "consultarRelatorioFinanceiro", JButton.class));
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
