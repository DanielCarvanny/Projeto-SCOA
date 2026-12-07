package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.FormaPagamento;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegistrarPagamentoTest {
    @Test
    void registraPagamentoQuandoUsuarioPodeAtuarNaPessoa() {
        var repositorio = new RepositorioFake(Optional.of(cobranca()));
        var acesso = new AcessoFake(true);
        var registrar = new RegistrarPagamento(repositorio, acesso);
        var pagamento = pagamento();

        var salvo = registrar.executar(7, pagamento);

        assertSame(pagamento, salvo);
        assertEquals(Long.valueOf(42), acesso.pessoaConsultada);
        assertEquals(7, repositorio.usuarioSalvo);
        assertSame(pagamento, repositorio.pagamentoSalvo);
    }

    @Test
    void recusaPagamentoSemPermissaoEnaoGrava() {
        var repositorio = new RepositorioFake(Optional.of(cobranca()));
        var registrar = new RegistrarPagamento(repositorio, new AcessoFake(false));

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7, pagamento()));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertNull(repositorio.pagamentoSalvo);
    }

    @Test
    void retornaNaoEncontradoSemConsultarPermissaoQuandoCobrancaNaoExiste() {
        var acesso = new AcessoFake(true);
        var registrar = new RegistrarPagamento(new RepositorioFake(Optional.empty()), acesso);

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7, pagamento()));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertNull(acesso.pessoaConsultada);
    }

    @Test
    void recusaUsuarioInvalidoAntesDeConsultarCobranca() {
        var repositorio = new RepositorioFake(Optional.of(cobranca()));
        var registrar = new RegistrarPagamento(repositorio, new AcessoFake(true));

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(0, pagamento()));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(repositorio.cobrancaConsultada);
    }

    @Test
    void recusaResponsavelDiferenteDoUsuarioAutenticado() {
        var repositorio = new RepositorioFake(Optional.of(cobranca()));
        var acesso = new AcessoFake(true);
        var registrar = new RegistrarPagamento(repositorio, acesso);
        var pagamento = new Pagamento(0, 12, LocalDate.of(2026, 12, 10), new BigDecimal("35.00"),
                FormaPagamento.PIX, "pix-123", 8);

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7, pagamento));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(repositorio.cobrancaConsultada);
        assertNull(acesso.pessoaConsultada);
        assertNull(repositorio.pagamentoSalvo);
    }

    private Cobranca cobranca() {
        return new Cobranca(12, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), new BigDecimal("100.00"),
                new BigDecimal("100.00"), SituacaoCobranca.ABERTA, null, null, null);
    }

    private Pagamento pagamento() {
        return new Pagamento(0, 12, LocalDate.of(2026, 12, 10), new BigDecimal("35.00"),
                FormaPagamento.PIX, "pix-123", 7);
    }

    private static final class RepositorioFake implements RepositorioPagamentos {
        private final Optional<Cobranca> resultado;
        private Long cobrancaConsultada;
        private long usuarioSalvo;
        private Pagamento pagamentoSalvo;

        private RepositorioFake(Optional<Cobranca> resultado) {
            this.resultado = resultado;
        }

        @Override
        public Optional<Cobranca> consultarCobranca(long cobrancaId) {
            cobrancaConsultada = cobrancaId;
            return resultado;
        }

        @Override
        public List<Pagamento> listarPorCobranca(long cobrancaId) {
            return List.of();
        }

        @Override
        public Pagamento salvar(long usuarioId, Pagamento pagamento) {
            usuarioSalvo = usuarioId;
            pagamentoSalvo = pagamento;
            return pagamento;
        }
    }

    private static final class AcessoFake implements AcessoRegistrarPagamento {
        private final boolean permitido;
        private Long pessoaConsultada;

        private AcessoFake(boolean permitido) {
            this.permitido = permitido;
        }

        @Override
        public boolean podeRegistrarPagamento(long usuarioId, long pessoaId) {
            pessoaConsultada = pessoaId;
            return permitido;
        }
    }
}
