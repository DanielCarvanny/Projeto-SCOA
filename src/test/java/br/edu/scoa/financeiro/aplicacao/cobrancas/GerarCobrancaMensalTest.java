package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.academico.InscricaoValidaFinanceira;
import br.edu.scoa.financeiro.aplicacao.academico.MemoriaCargaHoraria;
import br.edu.scoa.financeiro.aplicacao.academico.SituacaoInscricaoFinanceira;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GerarCobrancaMensalTest {
    @Test
    void geraCobrancaFixaEEnviaParaPersistencia() {
        var dados = new Dados();
        var caso = caso(dados, contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 1, 1), null, null), true);

        var cobranca = caso.executar(7, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), null);

        assertEquals(42, dados.pessoaAutorizada);
        assertEquals(7, dados.usuarioSalvo);
        assertEquals(OrigemCobranca.MENSALIDADE, cobranca.origem());
        assertEquals("2026-03", cobranca.competencia());
        assertEquals(LocalDate.of(2026, 3, 20), cobranca.vencimento());
        assertEquals(0, new BigDecimal("250.00").compareTo(cobranca.valorBruto()));
        assertEquals(cobranca.valorBruto(), cobranca.saldo());
        assertEquals(SituacaoCobranca.ABERTA, cobranca.situacao());
        assertNull(cobranca.cargaHoraria());
        assertEquals(0, new BigDecimal("250.00").compareTo(dados.memoriaSalva.valorBase()));
    }

    @Test
    void guardaCargaHorariaUsadaNoCalculo() {
        var dados = new Dados();
        var contrato = contrato(ModalidadeCobranca.cargaHoraria(new BigDecimal("12.50")),
                LocalDate.of(2026, 1, 1), null, 42L);
        var caso = caso(dados, contrato, true);
        var carga = new MemoriaCargaHoraria(8, java.util.List.of(new InscricaoValidaFinanceira(
                1, 10, 2026, 42, 22, 8, SituacaoInscricaoFinanceira.ATIVA, 3)));

        var cobranca = caso.executar(7, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), carga);

        assertEquals(8, cobranca.cargaHoraria());
        assertEquals(0, new BigDecimal("12.50").compareTo(cobranca.tarifa()));
        assertEquals(0, new BigDecimal("100.00").compareTo(cobranca.valorLiquido()));
        assertEquals(1, dados.memoriaSalva.cargaHoraria().inscricoes().size());
        assertEquals(3, dados.memoriaSalva.cargaHoraria().inscricoes().getFirst().versao());
    }

    @Test
    void recusaAcessoAntesDeCalcularOuSalvar() {
        var dados = new Dados();
        var caso = caso(dados, contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 1, 1), null, null), false);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), null));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertEquals(0, dados.salvamentos);
    }

    @Test
    void naoGeraCobrancaParaContratoInexistente() {
        var dados = new Dados();
        var caso = caso(dados, null, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), null));

        assertEquals(FalhaFinanceiro.Codigo.NAO_ENCONTRADO, falha.codigo());
        assertEquals(0, dados.salvamentos);
    }

    @Test
    void naoGeraCobrancaQuandoVigenciaDoContratoEParcial() {
        var dados = new Dados();
        var contrato = contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 3, 10), null, null);
        var caso = caso(dados, contrato, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), null));

        assertEquals(FalhaFinanceiro.Codigo.CONFLITO, falha.codigo());
        assertEquals(0, dados.salvamentos);
    }

    @Test
    void exigeMemoriaAcademicaParaContratoPorCargaHoraria() {
        var dados = new Dados();
        var contrato = contrato(ModalidadeCobranca.cargaHoraria(new BigDecimal("12.50")),
                LocalDate.of(2026, 1, 1), null, 42L);
        var caso = caso(dados, contrato, true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(7, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), null));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, dados.salvamentos);
    }

    @Test
    void rejeitaEntradaInvalidaAntesDaConsulta() {
        var dados = new Dados();
        var caso = caso(dados, contrato(ModalidadeCobranca.fixa(new BigDecimal("250.00"), null),
                LocalDate.of(2026, 1, 1), null, null), true);

        var falha = assertThrows(FalhaFinanceiro.class,
                () -> caso.executar(0, 15, YearMonth.of(2026, 3), LocalDate.of(2026, 3, 20), null));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, dados.consultas);
    }

    private GerarCobrancaMensal caso(Dados dados, ContratoFinanceiro contrato, boolean autorizado) {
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
        RepositorioMensalidades mensalidades = (usuarioId, cobranca, memoria) -> {
            dados.salvamentos++;
            dados.usuarioSalvo = usuarioId;
            dados.memoriaSalva = memoria;
            return cobranca;
        };
        AcessoGerarCobrancaMensal acesso = (usuarioId, pessoaId) -> {
            dados.pessoaAutorizada = pessoaId;
            return autorizado;
        };
        return new GerarCobrancaMensal(contratos, mensalidades, acesso, (matriculaId, periodoId) -> java.util.List.of());
    }

    private ContratoFinanceiro contrato(ModalidadeCobranca modalidade, LocalDate inicio, LocalDate fim,
            Long alunoId) {
        return new ContratoFinanceiro(15, 42, alunoId, inicio, fim, true, modalidade);
    }

    private static final class Dados {
        private int consultas;
        private int salvamentos;
        private long usuarioSalvo;
        private long pessoaAutorizada;
        private MemoriaCalculoMensalidade memoriaSalva;
    }
}
