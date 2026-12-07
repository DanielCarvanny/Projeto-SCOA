package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioPagamentos;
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

class ControladorPagamentosTest {
    @Test
    void converteCamposEUsaUsuarioRecebidoNaConstrucao() {
        var dados = new Dados();
        var controlador = controlador(dados);

        var pagamento = controlador.registrar("12", "2026-12-10", "35,50", FormaPagamento.PIX, "pix-123");

        assertEquals(12, pagamento.cobrancaId());
        assertEquals(LocalDate.of(2026, 12, 10), pagamento.data());
        assertEquals(0, new BigDecimal("35.50").compareTo(pagamento.valor()));
        assertEquals(7, pagamento.responsavelId());
        assertEquals("pix-123", pagamento.comprovante());
        assertEquals(7, dados.usuarioConsultado);
        assertSame(pagamento, dados.pagamentoSalvo);
    }

    @Test
    void recusaDataOuValorInvalidoAntesDeConsultarCobranca() {
        var dados = new Dados();
        var controlador = controlador(dados);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> controlador.registrar("12", "10/12/2026", "abc", FormaPagamento.PIX, "pix-123"));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(dados.cobrancaConsultada);
    }

    private ControladorPagamentos controlador(Dados dados) {
        RepositorioPagamentos repositorio = new RepositorioPagamentos() {
            @Override
            public Optional<Cobranca> consultarCobranca(long cobrancaId) {
                dados.cobrancaConsultada = cobrancaId;
                return Optional.of(new Cobranca(12, 42, 5L, OrigemCobranca.MENSALIDADE, "2026-12",
                        LocalDate.of(2026, 12, 20), new BigDecimal("100.00"), new BigDecimal("100.00"),
                        new BigDecimal("100.00"), SituacaoCobranca.ABERTA, null, null, null));
            }

            @Override
            public List<Pagamento> listarPorCobranca(long cobrancaId) {
                return List.of();
            }

            @Override
            public Pagamento salvar(long usuarioId, Pagamento pagamento) {
                dados.usuarioConsultado = usuarioId;
                dados.pagamentoSalvo = pagamento;
                return pagamento;
            }
        };
        AcessoRegistrarPagamento acesso = (usuarioId, pessoaId) -> true;
        var registrar = new RegistrarPagamento(repositorio, acesso);
        return new ControladorPagamentos(registrar, 7);
    }

    private static final class Dados {
        private Long cobrancaConsultada;
        private long usuarioConsultado;
        private Pagamento pagamentoSalvo;
    }
}
