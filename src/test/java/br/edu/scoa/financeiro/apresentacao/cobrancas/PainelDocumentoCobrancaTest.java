package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancaPorId;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioDocumentosCobranca;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PainelDocumentoCobrancaTest {
    @Test
    void apresentaCamposSemEntradaDeUsuarioResponsavel() {
        RepositorioCobrancaPorId cobrancas = cobrancaId -> Optional.empty();
        RepositorioDocumentosCobranca documentos = new RepositorioDocumentosCobranca() {
            @Override
            public DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento) {
                return documento;
            }

            @Override
            public List<DocumentoCobranca> listarPorCobranca(long cobrancaId) {
                return List.of();
            }
        };
        AcessoRegistrarDocumentoCobranca acesso = (usuarioId, pessoaId) -> true;
        var registrar = new RegistrarDocumentoCobranca(cobrancas, documentos, acesso);
        var painel = new PainelDocumentoCobranca(new ControladorDocumentoCobranca(registrar, 7));

        assertNotNull(buscar(painel, "cobrancaIdDocumento", JTextField.class));
        assertNotNull(buscar(painel, "codigoDocumento", JTextField.class));
        assertNotNull(buscar(painel, "emissaoDocumento", JTextField.class));
        assertNotNull(buscar(painel, "vencimentoDocumento", JTextField.class));
        assertNotNull(buscar(painel, "valorDocumento", JTextField.class));
        assertNotNull(buscar(painel, "naturezaDocumento", JComboBox.class));
        assertNotNull(buscar(painel, "registrarDocumentoCobranca", JButton.class));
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
