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

class ConsultarPagamentosTest {
    @Test
    void listaPagamentosQuandoUsuarioPodeConsultarPessoaDaCobranca() {
        var pagamento = pagamento();
        var repositorio = new RepositorioFake(Optional.of(cobranca()), List.of(pagamento));
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarPagamentos(repositorio, acesso);

        var resultado = consultar.executar(7, 12);

        assertEquals(1, resultado.size());
        assertSame(pagamento, resultado.getFirst());
        assertEquals(Long.valueOf(42), acesso.pessoaConsultada);
        assertEquals(Long.valueOf(12), repositorio.cobrancaConsultada);
        assertEquals(Long.valueOf(12), repositorio.pagamentosConsultados);
    }

    @Test
    void recusaUsuarioSemPermissaoAntesDeListarPagamentos() {
        var repositorio = new RepositorioFake(Optional.of(cobranca()), List.of(pagamento()));
        var consultar = new ConsultarPagamentos(repositorio, new AcessoFake(false));

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 12));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertNull(repositorio.pagamentosConsultados);
    }

    @Test
    void retornaNaoEncontradoSemConsultarPermissao() {
        var acesso = new AcessoFake(true);
        var repositorio = new RepositorioFake(Optional.empty(), List.of());
        var consultar = new ConsultarPagamentos(repositorio, acesso);

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 12));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertNull(acesso.pessoaConsultada);
    }

    @Test
    void recusaIdsInvalidosAntesDeConsultarRepositorio() {
        var repositorio = new RepositorioFake(Optional.of(cobranca()), List.of());
        var consultar = new ConsultarPagamentos(repositorio, new AcessoFake(true));

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(0, 12));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(repositorio.cobrancaConsultada);
    }

    private Cobranca cobranca() {
        return new Cobranca(12, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), new BigDecimal("100.00"),
                new BigDecimal("65.00"), SituacaoCobranca.PARCIALMENTE_PAGA, null, null, null);
    }

    private Pagamento pagamento() {
        return new Pagamento(20, 12, LocalDate.of(2026, 12, 10), new BigDecimal("35.00"),
                FormaPagamento.PIX, "pix-123", 7);
    }

    private static final class RepositorioFake implements RepositorioPagamentos {
        private final Optional<Cobranca> cobranca;
        private final List<Pagamento> pagamentos;
        private Long cobrancaConsultada;
        private Long pagamentosConsultados;

        private RepositorioFake(Optional<Cobranca> cobranca, List<Pagamento> pagamentos) {
            this.cobranca = cobranca;
            this.pagamentos = pagamentos;
        }

        @Override
        public Optional<Cobranca> consultarCobranca(long cobrancaId) {
            cobrancaConsultada = cobrancaId;
            return cobranca;
        }

        @Override
        public List<Pagamento> listarPorCobranca(long cobrancaId) {
            pagamentosConsultados = cobrancaId;
            return pagamentos;
        }

        @Override
        public Pagamento salvar(long usuarioId, Pagamento pagamento) {
            return pagamento;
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
