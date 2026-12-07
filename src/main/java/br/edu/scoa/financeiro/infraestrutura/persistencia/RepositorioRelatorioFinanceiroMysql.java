package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.relatorios.RepositorioRelatorioFinanceiro;
import br.edu.scoa.financeiro.aplicacao.relatorios.ResumoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import javax.sql.DataSource;

public final class RepositorioRelatorioFinanceiroMysql implements RepositorioRelatorioFinanceiro {
    private final DataSource fonte;

    public RepositorioRelatorioFinanceiroMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public ResumoFinanceiro consultar(long pessoaId, LocalDate vencimentoInicio, LocalDate vencimentoFim,
            LocalDate recebimentoInicio, LocalDate recebimentoFim) {
        if (pessoaId <= 0 || vencimentoInicio == null || vencimentoFim == null || recebimentoInicio == null
                || recebimentoFim == null || vencimentoFim.isBefore(vencimentoInicio)
                || recebimentoFim.isBefore(recebimentoInicio)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try (var conexao = fonte.getConnection()) {
            conexao.setTransactionIsolation(java.sql.Connection.TRANSACTION_REPEATABLE_READ);
            conexao.setAutoCommit(false);
            try {
                var saldo = consultarSaldo(conexao, pessoaId, vencimentoInicio, vencimentoFim);
                var recebido = consultarRecebido(conexao, pessoaId, recebimentoInicio, recebimentoFim);
                conexao.commit();
                return new ResumoFinanceiro(pessoaId, vencimentoInicio, vencimentoFim, recebimentoInicio,
                        recebimentoFim, saldo, recebido);
            } catch (SQLException | RuntimeException erro) {
                try {
                    conexao.rollback();
                } catch (SQLException falhaRollback) {
                    erro.addSuppressed(falhaRollback);
                }
                throw erro;
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar o relatorio financeiro");
        }
    }

    private BigDecimal consultarSaldo(java.sql.Connection conexao, long pessoaId, LocalDate inicio, LocalDate fim)
            throws SQLException {
        String sql = "SELECT COALESCE(SUM(saldo), 0.00) FROM cobranca WHERE pessoa_id = ? AND data_vencimento BETWEEN ? AND ? AND situacao IN ('ABERTA', 'PARCIALMENTE_PAGA', 'VENCIDA')";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, pessoaId);
            comando.setDate(2, java.sql.Date.valueOf(inicio));
            comando.setDate(3, java.sql.Date.valueOf(fim));
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                return resultado.getBigDecimal(1);
            }
        }
    }

    private BigDecimal consultarRecebido(java.sql.Connection conexao, long pessoaId, LocalDate inicio,
            LocalDate fim) throws SQLException {
        String sql = "SELECT COALESCE(SUM(p.valor), 0.00) FROM pagamento p JOIN cobranca c ON c.id = p.cobranca_id WHERE c.pessoa_id = ? AND p.data_pagamento BETWEEN ? AND ?";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, pessoaId);
            comando.setDate(2, java.sql.Date.valueOf(inicio));
            comando.setDate(3, java.sql.Date.valueOf(fim));
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                return resultado.getBigDecimal(1);
            }
        }
    }
}
