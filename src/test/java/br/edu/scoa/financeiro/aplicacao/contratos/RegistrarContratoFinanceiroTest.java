package br.edu.scoa.financeiro.aplicacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegistrarContratoFinanceiroTest {
    @Test
    void registraContratoQuandoUsuarioTemPermissao() {
        var acesso = new AcessoFake(true);
        var repositorio = new RepositorioFake();
        var registrar = new RegistrarContratoFinanceiro(acesso, repositorio);
        var contrato = contrato();

        var salvo = registrar.executar(7, contrato);

        assertEquals(contrato, salvo);
        assertEquals(42, acesso.pessoaConsultada);
        assertEquals(7, repositorio.usuarioId);
        assertEquals(contrato, repositorio.contratoSalvo);
    }

    @Test
    void recusaContratoSemPermissaoENaoGrava() {
        var repositorio = new RepositorioFake();
        var registrar = new RegistrarContratoFinanceiro(new AcessoFake(false), repositorio);

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(7, contrato()));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertNull(repositorio.contratoSalvo);
    }

    @Test
    void recusaEntradaInvalidaAntesDeConsultarPermissao() {
        var acesso = new AcessoFake(true);
        var repositorio = new RepositorioFake();
        var registrar = new RegistrarContratoFinanceiro(acesso, repositorio);

        var falha = assertThrows(FalhaFinanceiro.class, () -> registrar.executar(0, contrato()));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertNull(acesso.pessoaConsultada);
        assertNull(repositorio.contratoSalvo);
    }

    private ContratoFinanceiro contrato() {
        return new ContratoFinanceiro(0, 42, 104L, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("100.00"), null));
    }

    private static final class AcessoFake implements AcessoContratosFinanceiros {
        private final boolean permitido;
        private Long pessoaConsultada;

        private AcessoFake(boolean permitido) {
            this.permitido = permitido;
        }

        @Override
        public boolean podeRegistrarContrato(long usuarioId, long pessoaId) {
            pessoaConsultada = pessoaId;
            return permitido;
        }
    }

    private static final class RepositorioFake implements RepositorioContratosFinanceiros {
        private Long usuarioId;
        private ContratoFinanceiro contratoSalvo;

        @Override
        public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato) {
            this.usuarioId = usuarioId;
            contratoSalvo = contrato;
            return contrato;
        }

        @Override
        public Optional<ContratoFinanceiro> consultar(long contratoId) {
            return Optional.empty();
        }
    }
}
