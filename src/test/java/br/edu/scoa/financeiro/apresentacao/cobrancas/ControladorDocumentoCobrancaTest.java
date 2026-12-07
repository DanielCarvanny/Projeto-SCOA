package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancaPorId;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioDocumentosCobranca;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.NaturezaDocumento;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControladorDocumentoCobrancaTest {
    @Test
    void converteDadosERegistraDocumentoComUsuarioRecebidoNaConstrucao() {
        var dados = new Dados();
        var controlador = controlador(dados);

        var documento = controlador.registrar("12", "DEMO-123", "2026-12-01", "2026-12-20",
                "100,00", NaturezaDocumento.DEMONSTRATIVO);

        assertEquals(12, documento.cobrancaId());
        assertEquals("DEMO-123", documento.codigoBarras());
        assertEquals(0, new BigDecimal("100.00").compareTo(documento.valor()));
        assertEquals(7, dados.usuarioId);
    }

    @Test
    void recusaDataOuValorInvalidoAntesDeConsultarCobranca() {
        var dados = new Dados();
        var controlador = controlador(dados);

        var falha = assertThrows(FalhaFinanceiro.class, () -> controlador.registrar("12", "DEMO-123",
                "01/12/2026", "2026-12-20", "abc", NaturezaDocumento.DEMONSTRATIVO));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(dados.cobrancaConsultada);
    }

    private ControladorDocumentoCobranca controlador(Dados dados) {
        RepositorioCobrancaPorId cobrancas = new RepositorioCobrancaPorId() {
            @Override
            public Optional<Cobranca> consultar(long cobrancaId) {
                dados.cobrancaConsultada = cobrancaId;
                return Optional.of(new Cobranca(12, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                        LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), new BigDecimal("100.00"),
                        new BigDecimal("100.00"), SituacaoCobranca.ABERTA, null, null, null));
            }
        };
        RepositorioDocumentosCobranca documentos = new RepositorioDocumentosCobranca() {
            @Override
            public DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento) {
                dados.usuarioId = usuarioId;
                return documento;
            }

            @Override
            public List<DocumentoCobranca> listarPorCobranca(long cobrancaId) {
                return List.of();
            }
        };
        AcessoRegistrarDocumentoCobranca acesso = (usuarioId, pessoaId) -> true;
        var registrar = new RegistrarDocumentoCobranca(cobrancas, documentos, acesso);
        return new ControladorDocumentoCobranca(registrar, 7);
    }

    private static final class Dados {
        private Long cobrancaConsultada;
        private long usuarioId;
    }
}
