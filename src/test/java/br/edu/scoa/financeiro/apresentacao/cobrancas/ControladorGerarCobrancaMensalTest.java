package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoGerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.GerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioMensalidades;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControladorGerarCobrancaMensalTest {
    @Test
    void converteCamposERegistraCompetenciaEDataInformadas() {
        var dados = new Dados();
        var controlador = controlador(dados);

        var cobranca = controlador.registrar("15", "2026-03", "2026-03-20", "", "");

        assertEquals(15, cobranca.contratoId());
        assertEquals("2026-03", cobranca.competencia());
        assertEquals(LocalDate.of(2026, 3, 20), cobranca.vencimento());
        assertEquals(7, dados.usuarioId);
    }

    @Test
    void rejeitaCamposMalFormatadosAntesDeConsultarContrato() {
        var dados = new Dados();
        var controlador = controlador(dados);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> controlador.registrar("abc", "03/2026", "20/03/2026", "", ""));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, dados.consultas);
    }

    private ControladorGerarCobrancaMensal controlador(Dados dados) {
        var contrato = new ContratoFinanceiro(15, 42, null, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("250.00"), null));
        RepositorioContratosFinanceiros contratos = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro novo) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                dados.consultas++;
                return Optional.of(contrato);
            }
        };
        RepositorioMensalidades mensalidades = (usuarioId, cobranca, memoria) -> {
            dados.usuarioId = usuarioId;
            return cobranca;
        };
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> true;
        var gerar = new GerarCobrancaMensal(contratos, mensalidades, acesso,
                (matriculaId, periodoId) -> java.util.List.of());
        return new ControladorGerarCobrancaMensal(gerar, 7);
    }

    private static final class Dados {
        private int consultas;
        private long usuarioId;
    }
}
