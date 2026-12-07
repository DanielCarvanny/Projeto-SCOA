package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.aplicacao.contratos.AcessoConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.ConsultarContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControladorConsultaContratoFinanceiroTest {
    @Test
    void converteIdEConsultaContrato() {
        var contrato = contrato();
        var controlador = controlador(contrato);

        var resultado = controlador.consultar(" 10 ");

        assertSame(contrato, resultado);
    }

    @Test
    void recusaIdInvalido() {
        var controlador = controlador(contrato());

        var falha = assertThrows(FalhaFinanceiro.class, () -> controlador.consultar("abc"));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    private ControladorConsultaContratoFinanceiro controlador(ContratoFinanceiro contrato) {
        RepositorioContratosFinanceiros repositorio = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro novo) {
                return novo;
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                return Optional.of(contrato);
            }
        };
        AcessoConsultaContratoFinanceiro acesso = (usuarioId, pessoaId) -> true;
        return new ControladorConsultaContratoFinanceiro(
                new ConsultarContratoFinanceiro(repositorio, acesso), 7);
    }

    private ContratoFinanceiro contrato() {
        return new ContratoFinanceiro(10, 42, 104L, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("100.00"), null));
    }
}
