package br.edu.scoa.financeiro.apresentacao.relatorios;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.relatorios.ConsultarRelatorioFinanceiro;
import br.edu.scoa.financeiro.aplicacao.relatorios.RepositorioRelatorioFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ControladorRelatorioFinanceiroTest {
    @Test
    void converteFiltrosDeDataEIdDaPessoa() {
        RepositorioRelatorioFinanceiro repositorio = (pessoaId, vencimentoInicio, vencimentoFim,
                recebimentoInicio, recebimentoFim) -> new br.edu.scoa.financeiro.aplicacao.relatorios.ResumoFinanceiro(
                        pessoaId, vencimentoInicio, vencimentoFim, recebimentoInicio, recebimentoFim,
                        new BigDecimal("70.00"), new BigDecimal("30.00"));
        AcessoFinanceiro acesso = (usuarioId, pessoaId) -> true;
        var caso = new ConsultarRelatorioFinanceiro(repositorio, acesso);
        var controlador = new ControladorRelatorioFinanceiro(caso, 7);

        var resumo = controlador.consultar("42", "2026-11-01", "2026-11-30", "2026-11-01", "2026-11-30");

        assertEquals(42, resumo.pessoaId());
        assertEquals(LocalDate.of(2026, 11, 1), resumo.vencimentoInicio());
        assertEquals(LocalDate.of(2026, 11, 30), resumo.recebimentoFim());
    }

    @Test
    void rejeitaDataOuPessoaInvalida() {
        RepositorioRelatorioFinanceiro repositorio = (pessoaId, vencimentoInicio, vencimentoFim,
                recebimentoInicio, recebimentoFim) -> new br.edu.scoa.financeiro.aplicacao.relatorios.ResumoFinanceiro(
                        pessoaId, vencimentoInicio, vencimentoFim, recebimentoInicio, recebimentoFim,
                        BigDecimal.ZERO, BigDecimal.ZERO);
        var caso = new ConsultarRelatorioFinanceiro(repositorio, (usuarioId, pessoaId) -> true);
        var controlador = new ControladorRelatorioFinanceiro(caso, 7);

        var falha = assertThrows(FalhaFinanceiro.class, () -> controlador.consultar("abc",
                "01/11/2026", "2026-11-30", "2026-11-01", "2026-11-30"));

        assertEquals(FalhaFinanceiro.Codigo.DADOS_INVALIDOS, falha.codigo());
    }
}
