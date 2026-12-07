package br.edu.scoa.financeiro.aplicacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConsultarContratoFinanceiroTest {
    @Test
    void consultaContratoQuandoUsuarioTemAcessoAPessoa() {
        var contrato = contrato();
        var repositorio = new RepositorioFake(Optional.of(contrato));
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarContratoFinanceiro(repositorio, acesso);

        var resultado = consultar.executar(7, contrato.id());

        assertSame(contrato, resultado);
        assertEquals(Long.valueOf(42), acesso.pessoaConsultada);
        assertEquals(Long.valueOf(contrato.id()), repositorio.contratoConsultado);
    }

    @Test
    void recusaConsultaSemAcesso() {
        var contrato = contrato();
        var consultar = new ConsultarContratoFinanceiro(new RepositorioFake(Optional.of(contrato)),
                new AcessoFake(false));

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, contrato.id()));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
    }

    @Test
    void retornaNaoEncontradoQuandoContratoNaoExiste() {
        var acesso = new AcessoFake(true);
        var consultar = new ConsultarContratoFinanceiro(new RepositorioFake(Optional.empty()), acesso);

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(7, 99));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertNull(acesso.pessoaConsultada);
    }

    @Test
    void recusaEntradaInvalidaAntesDeConsultarRepositorio() {
        var repositorio = new RepositorioFake(Optional.of(contrato()));
        var consultar = new ConsultarContratoFinanceiro(repositorio, new AcessoFake(true));

        var falha = assertThrows(FalhaFinanceiro.class, () -> consultar.executar(0, 10));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(repositorio.contratoConsultado);
    }

    private ContratoFinanceiro contrato() {
        return new ContratoFinanceiro(10, 42, 104L, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("100.00"), null));
    }

    private static final class RepositorioFake implements RepositorioContratosFinanceiros {
        private final Optional<ContratoFinanceiro> resultado;
        private Long contratoConsultado;

        private RepositorioFake(Optional<ContratoFinanceiro> resultado) {
            this.resultado = resultado;
        }

        @Override
        public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato) {
            return contrato;
        }

        @Override
        public Optional<ContratoFinanceiro> consultar(long contratoId) {
            contratoConsultado = contratoId;
            return resultado;
        }
    }

    private static final class AcessoFake implements AcessoConsultaContratoFinanceiro {
        private final boolean permitido;
        private Long pessoaConsultada;

        private AcessoFake(boolean permitido) {
            this.permitido = permitido;
        }

        @Override
        public boolean podeConsultarContrato(long usuarioId, long pessoaId) {
            pessoaConsultada = pessoaId;
            return permitido;
        }
    }
}
