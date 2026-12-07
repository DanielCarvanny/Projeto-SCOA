package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioPagamentos;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.FormaPagamento;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public final class RepositorioPagamentosMysql implements RepositorioPagamentos {
    private final DataSource fonte;

    public RepositorioPagamentosMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public Optional<Cobranca> consultarCobranca(long cobrancaId) {
        if (cobrancaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapearCobranca(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar a cobranca");
        }
    }

    @Override
    public List<Pagamento> listarPorCobranca(long cobrancaId) {
        if (cobrancaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, cobranca_id, data_pagamento, valor, forma, comprovante, responsavel_id FROM pagamento WHERE cobranca_id = ? ORDER BY data_pagamento, id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            try (var resultado = comando.executeQuery()) {
                var pagamentos = new ArrayList<Pagamento>();
                while (resultado.next()) {
                    pagamentos.add(mapearPagamento(resultado));
                }
                return List.copyOf(pagamentos);
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar os pagamentos");
        }
    }

    @Override
    public Pagamento salvar(long usuarioId, Pagamento pagamento) {
        if (usuarioId <= 0 || pagamento == null || pagamento.responsavelId() != usuarioId) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try (var conexao = fonte.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                var cobranca = buscarCobranca(conexao, pagamento.cobrancaId());
                var existente = buscarPagamento(conexao, pagamento.forma(), pagamento.comprovante());
                if (existente.isPresent()) {
                    if (!iguais(existente.get(), pagamento)) {
                        throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
                    }
                    conexao.commit();
                    return existente.get();
                }
                cobranca.abater(pagamento.valor());
                var salvo = inserirPagamento(conexao, pagamento);
                atualizarCobranca(conexao, cobranca);
                registrarAuditoria(conexao, usuarioId, "PAGAMENTO", salvo.id());
                registrarAuditoria(conexao, usuarioId, "COBRANCA", cobranca.id());
                conexao.commit();
                return salvo;
            } catch (SQLException | RuntimeException erro) {
                try {
                    conexao.rollback();
                } catch (SQLException falhaRollback) {
                    erro.addSuppressed(falhaRollback);
                }
                throw erro;
            }
        } catch (SQLException erro) {
            if ("23000".equals(erro.getSQLState())) {
                throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
            }
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel registrar o pagamento");
        }
    }

    private Cobranca buscarCobranca(java.sql.Connection conexao, long cobrancaId) throws SQLException {
        String sql = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE id = ? FOR UPDATE";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO);
                }
                return mapearCobranca(resultado);
            }
        }
    }

    private Cobranca mapearCobranca(java.sql.ResultSet resultado) throws SQLException {
        long contratoId = resultado.getLong("contrato_id");
        Long contrato = resultado.wasNull() ? null : contratoId;
        long multaId = resultado.getLong("multa_id");
        Long multa = resultado.wasNull() ? null : multaId;
        Integer carga = resultado.getObject("carga_horaria") == null ? null : resultado.getInt("carga_horaria");
        try {
            return new Cobranca(resultado.getLong("id"), resultado.getLong("pessoa_id"), contrato,
                    OrigemCobranca.valueOf(resultado.getString("origem")), resultado.getString("competencia"),
                    resultado.getDate("data_vencimento").toLocalDate(), resultado.getBigDecimal("valor_bruto"),
                    resultado.getBigDecimal("valor_liquido"), resultado.getBigDecimal("saldo"),
                    SituacaoCobranca.valueOf(resultado.getString("situacao")), carga,
                    resultado.getBigDecimal("tarifa"), multa);
        } catch (FalhaFinanceiro | IllegalArgumentException erro) {
            throw new SQLException("cobranca persistida invalida", erro);
        }
    }

    private Optional<Pagamento> buscarPagamento(java.sql.Connection conexao, FormaPagamento forma,
            String comprovante) throws SQLException {
        String sql = "SELECT id, cobranca_id, data_pagamento, valor, forma, comprovante, responsavel_id FROM pagamento WHERE forma = ? AND comprovante = ?";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, forma.name());
            comando.setString(2, comprovante);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) return Optional.empty();
                return Optional.of(mapearPagamento(resultado));
            }
        }
    }

    private Pagamento mapearPagamento(java.sql.ResultSet resultado) throws SQLException {
        try {
            return new Pagamento(resultado.getLong("id"), resultado.getLong("cobranca_id"),
                    resultado.getDate("data_pagamento").toLocalDate(), resultado.getBigDecimal("valor"),
                    FormaPagamento.valueOf(resultado.getString("forma")), resultado.getString("comprovante"),
                    resultado.getLong("responsavel_id"));
        } catch (FalhaFinanceiro | IllegalArgumentException erro) {
            throw new SQLException("pagamento persistido invalido", erro);
        }
    }

    private Pagamento inserirPagamento(java.sql.Connection conexao, Pagamento pagamento) throws SQLException {
        String sql = "INSERT INTO pagamento(cobranca_id, data_pagamento, valor, forma, comprovante, responsavel_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (var comando = conexao.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, pagamento.cobrancaId());
            comando.setDate(2, java.sql.Date.valueOf(pagamento.data()));
            comando.setBigDecimal(3, pagamento.valor());
            comando.setString(4, pagamento.forma().name());
            comando.setString(5, pagamento.comprovante());
            comando.setLong(6, pagamento.responsavelId());
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o ID do pagamento");
                return new Pagamento(chaves.getLong(1), pagamento.cobrancaId(), pagamento.data(), pagamento.valor(),
                        pagamento.forma(), pagamento.comprovante(), pagamento.responsavelId());
            }
        }
    }

    private void atualizarCobranca(java.sql.Connection conexao, Cobranca cobranca) throws SQLException {
        String sql = "UPDATE cobranca SET saldo = ?, situacao = ? WHERE id = ?";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setBigDecimal(1, cobranca.saldo());
            comando.setString(2, cobranca.situacao().name());
            comando.setLong(3, cobranca.id());
            if (comando.executeUpdate() != 1) throw new SQLException("cobranca nao atualizada");
        }
    }

    private void registrarAuditoria(java.sql.Connection conexao, long usuarioId, String entidade, long entidadeId)
            throws SQLException {
        String sql = "INSERT INTO financeiro_auditoria(usuario_id, operacao, entidade, entidade_id) VALUES (?, 'RECEBIMENTO', ?, ?)";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, usuarioId);
            comando.setString(2, entidade);
            comando.setLong(3, entidadeId);
            comando.executeUpdate();
        }
    }

    private boolean iguais(Pagamento atual, Pagamento novo) {
        return atual.cobrancaId() == novo.cobrancaId()
                && atual.data().equals(novo.data())
                && atual.valor().compareTo(novo.valor()) == 0
                && atual.forma() == novo.forma()
                && atual.comprovante().equals(novo.comprovante());
    }
}
