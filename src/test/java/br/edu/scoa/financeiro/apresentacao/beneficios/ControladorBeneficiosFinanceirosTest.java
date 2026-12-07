package br.edu.scoa.financeiro.apresentacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.beneficios.AcessoBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.beneficios.RegistrarBeneficio;
import br.edu.scoa.financeiro.aplicacao.beneficios.ConsultarBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.beneficios.RepositorioBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControladorBeneficiosFinanceirosTest {
    @Test
    void converteDadosERegistraBeneficio() {
        var controlador = controlador();

        var beneficio = controlador.registrar("OP-1", "15", br.edu.scoa.financeiro.dominio.TipoBeneficio.BOLSA_PROUNI,
                "ProUni", "50,00", "2026-01-01", "2026-12-31", "", "ProUni", "", "ProUni", "", false);

        assertEquals(15, beneficio.contratoId());
        assertEquals(0, new BigDecimal("50.00").compareTo(beneficio.percentual()));
        assertEquals("ProUni", beneficio.fonte());
    }

    @Test
    void rejeitaPercentualOuDataMalFormatada() {
        var controlador = controlador();

        var falha = assertThrows(FalhaFinanceiro.class, () -> controlador.registrar("OP-1", "15",
                br.edu.scoa.financeiro.dominio.TipoBeneficio.BOLSA_PROUNI, "ProUni", "abc",
                "01/01/2026", "2026-12-31", "", "ProUni", "", "ProUni", "", false));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    @Test
    void validaContratoAntesDeConsultarBeneficios() {
        var controlador = controlador();

        var falha = assertThrows(FalhaFinanceiro.class, () -> controlador.consultar("x"));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }

    private ControladorBeneficiosFinanceiros controlador() {
        var contrato = new ContratoFinanceiro(15, 42, null, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("250.00"), null));
        RepositorioContratosFinanceiros contratos = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro novo) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                return Optional.of(contrato);
            }
        };
        RepositorioBeneficiosFinanceiros beneficios = new RepositorioBeneficiosFinanceiros() {
            @Override
            public Beneficio salvar(long usuarioId, String operacaoId, Beneficio novo) {
                return novo;
            }

            @Override
            public java.util.List<Beneficio> consultarPorContrato(long contratoId) {
                return java.util.List.of();
            }
        };
        AcessoBeneficiosFinanceiros acesso = (usuarioId, pessoaId) -> true;
        var registrar = new RegistrarBeneficio(contratos, beneficios, acesso);
        var consultar = new ConsultarBeneficiosFinanceiros(contratos, beneficios, acesso);
        return new ControladorBeneficiosFinanceiros(registrar, consultar, 7);
    }
}
