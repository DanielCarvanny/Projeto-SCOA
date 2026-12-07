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

class RegistrarDocumentoCobrancaTest {
    @Test
    void registraDocumentoQuandoUsuarioTemAcessoECobrancaEstaAberta() {
        var documento = documento(new BigDecimal("100.00"), LocalDate.of(2026, 12, 20));
        var repositorio = new RepositorioDocumentoFake();
        var acesso = new AcessoFake(true);
        var registrar = registrar(SituacaoCobranca.ABERTA, new BigDecimal("100.00"), repositorio, acesso);

        var salvo = registrar.executar(7, documento);

        assertSame(documento, salvo);
        assertSame(documento, repositorio.documentoSalvo);
        assertEquals(Long.valueOf(42), acesso.pessoaConsultada);
    }

    @Test
    void recusaDocumentoSemPermissao() {
        var repositorio = new RepositorioDocumentoFake();
        var registrar = registrar(SituacaoCobranca.ABERTA, new BigDecimal("100.00"), repositorio,
                new AcessoFake(false));

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7, documento(
                new BigDecimal("100.00"), LocalDate.of(2026, 12, 20))));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertNull(repositorio.documentoSalvo);
    }

    @Test
    void recusaValorOuVencimentoDiferenteDaCobranca() {
        var registrar = registrar(SituacaoCobranca.ABERTA, new BigDecimal("100.00"),
                new RepositorioDocumentoFake(), new AcessoFake(true));

        var valorErrado = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7,
                documento(new BigDecimal("90.00"), LocalDate.of(2026, 12, 20))));
        var vencimentoErrado = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7,
                documento(new BigDecimal("100.00"), LocalDate.of(2026, 12, 21))));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, valorErrado.codigo());
        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, vencimentoErrado.codigo());
    }

    @Test
    void recusaEmissaoParaCobrancaParcialOuQuitada() {
        var parcial = registrar(SituacaoCobranca.PARCIALMENTE_PAGA, new BigDecimal("60.00"),
                new RepositorioDocumentoFake(), new AcessoFake(true));
        var quitada = registrar(SituacaoCobranca.QUITADA, BigDecimal.ZERO,
                new RepositorioDocumentoFake(), new AcessoFake(true));

        var falhaParcial = assertThrows(FalhaFinanceiro.class, () -> parcial.executar(7,
                documento(new BigDecimal("100.00"), LocalDate.of(2026, 12, 20))));
        var falhaQuitada = assertThrows(FalhaFinanceiro.class, () -> quitada.executar(7,
                documento(new BigDecimal("100.00"), LocalDate.of(2026, 12, 20))));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falhaParcial.codigo());
        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falhaQuitada.codigo());
    }

    private RegistrarDocumentoCobranca registrar(SituacaoCobranca situacao, BigDecimal saldo,
            RepositorioDocumentoFake documentos, AcessoFake acesso) {
        var cobranca = new Cobranca(12, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), new BigDecimal("100.00"), saldo,
                situacao, null, null, null);
        RepositorioCobrancaPorId cobrancas = cobrancaId -> Optional.of(cobranca);
        return new RegistrarDocumentoCobranca(cobrancas, documentos, acesso);
    }

    private DocumentoCobranca documento(BigDecimal valor, LocalDate vencimento) {
        return new DocumentoCobranca(0, 12, "DEMO-REGISTRO-001", LocalDate.of(2026, 12, 1),
                vencimento, valor, NaturezaDocumento.DEMONSTRATIVO);
    }

    private static final class RepositorioDocumentoFake implements RepositorioDocumentosCobranca {
        private DocumentoCobranca documentoSalvo;

        @Override
        public DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento) {
            documentoSalvo = documento;
            return documento;
        }

        @Override
        public List<DocumentoCobranca> listarPorCobranca(long cobrancaId) {
            return List.of();
        }
    }

    private static final class AcessoFake implements AcessoRegistrarDocumentoCobranca {
        private final boolean permitido;
        private Long pessoaConsultada;

        private AcessoFake(boolean permitido) {
            this.permitido = permitido;
        }

        @Override
        public boolean podeRegistrarDocumento(long usuarioId, long pessoaId) {
            pessoaConsultada = pessoaId;
            return permitido;
        }
    }
}
