package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarCobrancas;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarDocumentosCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarPagamentos;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancaPorId;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioDocumentosCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioPagamentos;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancas;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelCobrancasTest {
    @Test
    void mostraConsultaSemPermitirInformarPessoa() {
        RepositorioCobrancas repositorio = pessoaId -> List.of();
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> true;
        RepositorioPagamentos repositorioPagamentos = new RepositorioPagamentos() {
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
        var consultarPagamentos = new ConsultarPagamentos(repositorioPagamentos, acesso);
        RepositorioCobrancaPorId cobrancasPorId = cobrancaId -> Optional.empty();
        RepositorioDocumentosCobranca repositorioDocumentos = new RepositorioDocumentosCobranca() {
            @Override
            public DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento) {
                return documento;
            }

            @Override
            public List<DocumentoCobranca> listarPorCobranca(long cobrancaId) {
                return List.of();
            }
        };
        var consultarDocumentos = new ConsultarDocumentosCobranca(cobrancasPorId,
                repositorioDocumentos, acesso);
        var painel = new PainelCobrancas(new ConsultarCobrancas(repositorio, acesso), consultarPagamentos,
                consultarDocumentos, 7, 42);

        var atualizar = buscar(painel, "atualizarCobrancas", JButton.class);
        var verPagamentos = buscar(painel, "verPagamentosCobranca", JButton.class);
        var verDocumentos = buscar(painel, "verDocumentosCobranca", JButton.class);

        assertEquals("Atualizar cobranças", atualizar.getText());
        assertNotNull(verPagamentos);
        assertFalse(verPagamentos.isEnabled());
        assertNotNull(verDocumentos);
        assertFalse(verDocumentos.isEnabled());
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
