package br.edu.scoa.financeiro.aplicacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import br.edu.scoa.financeiro.dominio.TipoBeneficio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConsultarBeneficiosFinanceirosTest {
    @Test
    void consultaBeneficiosAposAutorizarPessoaDoContrato() {
        var dados = new Dados();
        var beneficio = beneficio();
        var caso = caso(dados, contrato(), List.of(beneficio), true);

        var lista = caso.executar(7, 15);

        assertEquals(List.of(beneficio), lista);
        assertEquals(42, dados.pessoaAutorizada);
        assertEquals(15, dados.contratoConsultado);
    }

    @Test
    void recusaConsultaSemPermissaoEnaoBuscaBeneficios() {
        var dados = new Dados();
        var caso = caso(dados, contrato(), List.of(beneficio()), false);

        var falha = assertThrows(FalhaFinanceiro.class, () -> caso.executar(7, 15));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertEquals(0, dados.consultasBeneficios);
    }

    @Test
    void naoConsultaContratoInexistente() {
        var dados = new Dados();
        var caso = caso(dados, null, List.of(), true);

        var falha = assertThrows(FalhaFinanceiro.class, () -> caso.executar(7, 15));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertEquals(0, dados.checarPermissao);
        assertEquals(0, dados.consultasBeneficios);
    }

    @Test
    void rejeitaIdentificadoresInvalidos() {
        var dados = new Dados();
        var caso = caso(dados, contrato(), List.of(), true);

        var falha = assertThrows(FalhaFinanceiro.class, () -> caso.executar(0, 15));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, dados.consultasContrato);
    }

    private ConsultarBeneficiosFinanceiros caso(Dados dados, ContratoFinanceiro contrato,
            List<Beneficio> lista, boolean permitido) {
        RepositorioContratosFinanceiros contratos = new RepositorioContratosFinanceiros() {
            @Override
            public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro novo) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<ContratoFinanceiro> consultar(long contratoId) {
                dados.consultasContrato++;
                return Optional.ofNullable(contrato);
            }
        };
        RepositorioBeneficiosFinanceiros beneficios = new RepositorioBeneficiosFinanceiros() {
            @Override
            public Beneficio salvar(long usuarioId, String operacaoId, Beneficio novo) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<Beneficio> consultarPorContrato(long contratoId) {
                dados.consultasBeneficios++;
                dados.contratoConsultado = contratoId;
                return lista;
            }
        };
        AcessoBeneficiosFinanceiros acesso = (usuarioId, pessoaId) -> {
            dados.checarPermissao++;
            dados.pessoaAutorizada = pessoaId;
            return permitido;
        };
        return new ConsultarBeneficiosFinanceiros(contratos, beneficios, acesso);
    }

    private ContratoFinanceiro contrato() {
        return new ContratoFinanceiro(15, 42, null, LocalDate.of(2026, 1, 1), null, true,
                ModalidadeCobranca.fixa(new BigDecimal("250.00"), null));
    }

    private Beneficio beneficio() {
        return new Beneficio(1, 15, TipoBeneficio.BOLSA_PROUNI, "Bolsa de estudo",
                new BigDecimal("50.00"), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
                null, "Programa", null, null, null, false);
    }

    private static final class Dados {
        private int consultasContrato;
        private int consultasBeneficios;
        private int checarPermissao;
        private long pessoaAutorizada;
        private long contratoConsultado;
    }
}
