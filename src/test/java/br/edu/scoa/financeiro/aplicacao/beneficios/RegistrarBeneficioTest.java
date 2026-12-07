package br.edu.scoa.financeiro.aplicacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import br.edu.scoa.financeiro.dominio.TipoBeneficio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegistrarBeneficioTest {
    @Test
    void registraBeneficioAposAutorizarPessoaDoContrato() {
        var dados = new Dados();
        var caso = caso(dados, contrato(), true);
        var beneficio = beneficio();

        var salvo = caso.executar(7, "OP-BEN-1", beneficio);

        assertSame(beneficio, salvo);
        assertEquals(42, dados.pessoaAutorizada);
        assertEquals(7, dados.usuarioSalvo);
        assertEquals("OP-BEN-1", dados.operacaoSalva);
    }

    @Test
    void recusaAcessoAntesDeSalvarBeneficio() {
        var dados = new Dados();
        var caso = caso(dados, contrato(), false);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, "OP-BEN-1", beneficio()));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertEquals(0, dados.salvamentos);
    }

    @Test
    void retornaNaoEncontradoSemChecarPermissao() {
        var dados = new Dados();
        var caso = caso(dados, null, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, "OP-BEN-1", beneficio()));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertEquals(0, dados.checarPermissao);
        assertEquals(0, dados.salvamentos);
    }

    @Test
    void rejeitaChaveDeOperacaoInvalidaAntesDeConsultarContrato() {
        var dados = new Dados();
        var caso = caso(dados, contrato(), true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, " ", beneficio()));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, dados.consultas);
    }

    private RegistrarBeneficio caso(Dados dados, ContratoFinanceiro contrato, boolean permitido) {
        RepositorioContratosFinanceiros contratos = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro novo) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                dados.consultas++;
                return Optional.ofNullable(contrato);
            }
        };
        RepositorioBeneficiosFinanceiros beneficios = new RepositorioBeneficiosFinanceiros() {
            @Override
            public Beneficio salvar(long usuarioId, String operacaoId, Beneficio novo) {
                dados.salvamentos++;
                dados.usuarioSalvo = usuarioId;
                dados.operacaoSalva = operacaoId;
                return novo;
            }

            @Override
            public java.util.List<Beneficio> consultarPorContrato(long contratoId) {
                return java.util.List.of();
            }
        };
        AcessoBeneficiosFinanceiros acesso = (usuarioId, pessoaId) -> {
            dados.checarPermissao++;
            dados.pessoaAutorizada = pessoaId;
            return permitido;
        };
        return new RegistrarBeneficio(contratos, beneficios, acesso);
    }

    private ContratoFinanceiro contrato() {
        return new ContratoFinanceiro(15, 42, null, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("250.00"), null));
    }

    private Beneficio beneficio() {
        return new Beneficio(0, 15, TipoBeneficio.BOLSA_PROUNI, "Bolsa de estudo",
                new BigDecimal("50.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                null, "Programa", null, null, null, false);
    }

    private static final class Dados {
        private int consultas;
        private int checarPermissao;
        private int salvamentos;
        private long pessoaAutorizada;
        private long usuarioSalvo;
        private String operacaoSalva;
    }
}
