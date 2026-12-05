package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.aplicacao.contratos.AcessoContratosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.RegistrarContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControladorContratosFinanceirosTest {
    @Test
    void converteCamposERegistraContratoComValorDecimalBrasileiro() {
        var dados = new Dados();
        var controlador = controlador(dados, true);

        var contrato = controlador.registrar("42", "", "2026-01-01", "", TipoModalidade.FIXA,
                "1250,50", "Mensalidade integral");

        assertEquals(42, contrato.pessoaId());
        assertNull(contrato.alunoId());
        assertNull(contrato.fim());
        assertEquals(0, contrato.modalidade().valor().compareTo(new java.math.BigDecimal("1250.50")));
        assertTrue(dados.permissaoConsultada.get());
        assertEquals(contrato, dados.contratoSalvo);
    }

    @Test
    void recusaDataInvalidaAntesDeConsultarPermissao() {
        var dados = new Dados();
        var controlador = controlador(dados, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> controlador.registrar("42", "104", "01/01/2026", "", TipoModalidade.FIXA,
                        "100,00", null));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertFalse(dados.permissaoConsultada.get());
        assertNull(dados.contratoSalvo);
    }

    @Test
    void usaValidacaoDeDominioParaValorDaModalidade() {
        var dados = new Dados();
        var controlador = controlador(dados, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> controlador.registrar("42", "104", "2026-01-01", "", TipoModalidade.CARGA_HORARIA,
                        "0,00", null));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertFalse(dados.permissaoConsultada.get());
        assertNull(dados.contratoSalvo);
    }

    private ControladorContratosFinanceiros controlador(Dados dados, boolean permitido) {
        AcessoContratosFinanceiros acesso = (usuarioId, pessoaId) -> {
            dados.permissaoConsultada.set(true);
            return permitido;
        };
        RepositorioContratosFinanceiros repositorio = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato) {
                dados.contratoSalvo = contrato;
                return contrato;
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                return Optional.empty();
            }
        };
        return new ControladorContratosFinanceiros(new RegistrarContratoFinanceiro(acesso, repositorio), 7);
    }

    private static final class Dados {
        private final AtomicBoolean permissaoConsultada = new AtomicBoolean();
        private ContratoFinanceiro contratoSalvo;
    }
}
