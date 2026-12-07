package br.edu.scoa.financeiro.aplicacao.cobrancas;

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

class ConsultarDocumentosCobrancaTest {
    @Test
    void listaDocumentosDepoisDeAutorizarPessoaDaCobranca() {
        var documento = documento();
        var cobrancas = new RepositorioCobrancaFake(Optional.of(cobranca()));
        var documentos = new RepositorioDocumentoFake(List.of(documento));
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarDocumentosCobranca(cobrancas, documentos, acesso);

        var resultado = consultar.executar(7, 12);

        assertEquals(1, resultado.size());
        assertSame(documento, resultado.getFirst());
        assertEquals(Long.valueOf(42), acesso.pessoaConsultada);
        assertEquals(Long.valueOf(12), cobrancas.cobrancaConsultada);
        assertEquals(Long.valueOf(12), documentos.cobrancaConsultada);
    }

    @Test
    void recusaAcessoAntesDeListarDocumentos() {
        var documentos = new RepositorioDocumentoFake(List.of(documento()));
        var consultar = new ConsultarDocumentosCobranca(new RepositorioCobrancaFake(Optional.of(cobranca())),
                documentos, new AcessoFake(false));

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 12));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertNull(documentos.cobrancaConsultada);
    }

    @Test
    void retornaNaoEncontradoQuandoCobrancaNaoExiste() {
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarDocumentosCobranca(new RepositorioCobrancaFake(Optional.empty()),
                new RepositorioDocumentoFake(List.of()), acesso);

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 12));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertNull(acesso.pessoaConsultada);
    }

    private Cobranca cobranca() {
        return new Cobranca(12, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                LocalDate.of(2026, 12, 20), new BigDecimal("100.00"),
                new BigDecimal("100.00"), new BigDecimal("100.00"),
                SituacaoCobranca.ABERTA, null, null, null);
    }

    private DocumentoCobranca documento() {
        return new DocumentoCobranca(4, 12, "DEMO-CONSULTA-001", LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), NaturezaDocumento.DEMONSTRATIVO);
    }

    private static final class RepositorioCobrancaFake implements RepositorioCobrancaPorId {
        private final Optional<Cobranca> resultado;
        private Long cobrancaConsultada;

        private RepositorioCobrancaFake(Optional<Cobranca> resultado) {
            this.resultado = resultado;
        }

        @Override
        public Optional<Cobranca> consultar(long cobrancaId) {
            cobrancaConsultada = cobrancaId;
            return resultado;
        }
    }

    private static final class RepositorioDocumentoFake implements RepositorioDocumentosCobranca {
        private final List<DocumentoCobranca> resultado;
        private Long cobrancaConsultada;

        private RepositorioDocumentoFake(List<DocumentoCobranca> resultado) {
            this.resultado = resultado;
        }

        @Override
        public DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento) {
            return documento;
        }

        @Override
        public List<DocumentoCobranca> listarPorCobranca(long cobrancaId) {
            cobrancaConsultada = cobrancaId;
            return resultado;
        }
    }

    private static final class AcessoFake implements AcessoFinanceiro {
        private final boolean permitido;
        private Long pessoaConsultada;

        private AcessoFake(boolean permitido) {
            this.permitido = permitido;
        }

        @Override
        public boolean podeConsultarCobrancas(long usuarioId, long pessoaId) {
            pessoaConsultada = pessoaId;
            return permitido;
        }
    }
}
