package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConsultarCobrancasTest {
    @Test
    void listaCobrancasDaPessoaAutorizada() {
        var cobranca = cobranca(31, 42);
        var repositorio = new RepositorioFake(List.of(cobranca));
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarCobrancas(repositorio, acesso);

        var resultado = consultar.executar(7, 42);

        assertEquals(List.of(cobranca), resultado);
        assertEquals(42, repositorio.pessoaConsultada);
        assertEquals(7, acesso.usuarioConsultado);
        assertEquals(42, acesso.pessoaConsultada);
    }

    @Test
    void recusaConsultaSemPermissao() {
        var repositorio = new RepositorioFake(List.of());
        var consultar = new ConsultarCobrancas(repositorio, new AcessoFake(false));

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 42));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertNull(repositorio.pessoaConsultada);
    }

    @Test
    void recusaIdsInvalidosAntesDeConsultarAcesso() {
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarCobrancas(new RepositorioFake(List.of()), acesso);

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(0, 42));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(acesso.usuarioConsultado);
    }

    private Cobranca cobranca(long id, long pessoaId) {
        return new Cobranca(id, pessoaId, null, OrigemCobranca.MULTA_BIBLIOTECA, "2026-12", LocalDate.of(2026, 12, 20),
                new BigDecimal("30.00"), new BigDecimal("30.00"), new BigDecimal("30.00"),
                SituacaoCobranca.ABERTA, null, null, 91L);
    }

    private static final class RepositorioFake implements RepositorioCobrancas {
        private final List<Cobranca> cobrancas;
        private Long pessoaConsultada;

        private RepositorioFake(List<Cobranca> cobrancas) {
            this.cobrancas = cobrancas;
        }

        @Override
        public List<Cobranca> listarPorPessoa(long pessoaId) {
            pessoaConsultada = pessoaId;
            return cobrancas;
        }
    }

    private static final class AcessoFake implements AcessoFinanceiro {
        private final boolean permitido;
        private Long usuarioConsultado;
        private Long pessoaConsultada;

        private AcessoFake(boolean permitido) {
            this.permitido = permitido;
        }

        @Override
        public boolean podeConsultarCobrancas(long usuarioId, long pessoaId) {
            usuarioConsultado = usuarioId;
            pessoaConsultada = pessoaId;
            return permitido;
        }
    }
}
