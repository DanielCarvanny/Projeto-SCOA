package br.edu.scoa.financeiro.aplicacao.relatorios;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConsultarRelatorioFinanceiroTest {
    @Test
    void consultaResumoDepoisDeAutorizarPessoa() {
        var dados = new Dados();
        RepositorioRelatorioFinanceiro repositorio = (pessoaId, vencimentoInicio, vencimentoFim,
                recebimentoInicio, recebimentoFim) -> new ResumoFinanceiro(pessoaId, vencimentoInicio,
                        vencimentoFim, recebimentoInicio, recebimentoFim, new BigDecimal("70.00"),
                        new BigDecimal("30.00"));
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> {
            dados.usuario = usuarioId;
            dados.pessoa = pessoaId;
            return true;
        };
        var caso = new ConsultarRelatorioFinanceiro(repositorio, acesso);

        var resumo = caso.executar(7, 42, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertEquals(7, dados.usuario);
        assertEquals(42, dados.pessoa);
        assertEquals(0, new BigDecimal("70.00").compareTo(resumo.saldoEmAberto()));
        assertEquals(0, new BigDecimal("30.00").compareTo(resumo.totalRecebido()));
    }

    @Test
    void bloqueiaAcessoIndevidoAntesDaConsulta() {
        var consultas = new int[]{0};
        RepositorioRelatorioFinanceiro repositorio = (pessoaId, vencimentoInicio, vencimentoFim,
                recebimentoInicio, recebimentoFim) -> {
                    consultas[0]++;
                    return new ResumoFinanceiro(pessoaId, vencimentoInicio, vencimentoFim,
                            recebimentoInicio, recebimentoFim, BigDecimal.ZERO, BigDecimal.ZERO);
                };
        var caso = new ConsultarRelatorioFinanceiro(repositorio, (usuarioId, pessoaId) -> false);

        var falha = assertThrows(FalhaFinanceiro.class, () -> caso.executar(7, 42,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));

        assertEquals(FalhaFinanceiro.Codigo.NAO_AUTORIZADO, falha.codigo());
        assertEquals(0, consultas[0]);
    }

    @Test
    void recusaIntervaloInvertidoAntesDaConsulta() {
        var consultas = new int[]{0};
        RepositorioRelatorioFinanceiro repositorio = (pessoaId, vencimentoInicio, vencimentoFim,
                recebimentoInicio, recebimentoFim) -> {
                    consultas[0]++;
                    return new ResumoFinanceiro(pessoaId, vencimentoInicio, vencimentoFim,
                            recebimentoInicio, recebimentoFim, BigDecimal.ZERO, BigDecimal.ZERO);
                };
        var caso = new ConsultarRelatorioFinanceiro(repositorio, (usuarioId, pessoaId) -> true);

        var falha = assertThrows(FalhaFinanceiro.class, () -> caso.executar(7, 42,
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
        assertEquals(0, consultas[0]);
    }

    private static final class Dados {
        private long usuario;
        private long pessoa;
    }
}
