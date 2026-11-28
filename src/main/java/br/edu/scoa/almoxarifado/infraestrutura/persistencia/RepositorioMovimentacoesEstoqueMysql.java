package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.almoxarifado.aplicacao.RepositorioMovimentacoesEstoque;
import br.edu.scoa.almoxarifado.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class RepositorioMovimentacoesEstoqueMysql implements RepositorioMovimentacoesEstoque {
    private final ConfiguracaoBanco banco;
    public RepositorioMovimentacoesEstoqueMysql(ConfiguracaoBanco banco) { this.banco = java.util.Objects.requireNonNull(banco); }

    @Override public MovimentacaoEstoque movimentar(long produtoId, TipoMovimentacao tipo, int quantidade,
                                                     long autor, Instant instanteUtc, String origem, String operacaoId) {
        var solicitada = new MovimentacaoEstoque(0, produtoId, tipo, quantidade, autor,
                instanteUtc == null ? null : instanteUtc.truncatedTo(ChronoUnit.MICROS), origem, operacaoId, 0);
        String prefixoReservado = solicitada.operacaoId().toUpperCase(java.util.Locale.ROOT);
        if (prefixoReservado.startsWith("MR:") || prefixoReservado.startsWith("MD:")
                || prefixoReservado.startsWith("MT:")) {
            throw new IllegalArgumentException("O identificador usa um prefixo reservado a operação interna do Almoxarifado.");
        }
        try (var conexao = banco.abrir()) {
            conexao.setAutoCommit(false);
            try {
                var movimentacao = movimentar(conexao, produtoId, tipo, quantidade, autor,
                        solicitada.instanteUtc(), solicitada.origem(), solicitada.operacaoId());
                conexao.commit();
                return movimentacao;
            } catch (Exception e) {
                conexao.rollback();
                if (e instanceof SQLException sql && violacaoUnicaOperacao(sql)) {
                    var concorrente = consultarOperacao(operacaoId);
                    if (mesmaOperacao(concorrente, solicitada)) return concorrente;
                    if (concorrente != null) throw new IllegalStateException("Identificador de operação já utilizado com dados diferentes.", e);
                }
                if (e instanceof RuntimeException runtime) throw runtime;
                throw falha((SQLException) e);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    /** Aplica saldo e evento sobre uma conexão/transação já aberta pelo caso de uso chamador. */
    static MovimentacaoEstoque movimentar(java.sql.Connection conexao, long produtoId, TipoMovimentacao tipo,
            int quantidade, long autor, Instant instanteUtc, String origem, String operacaoId) throws SQLException {
        return movimentar(conexao, produtoId, tipo, quantidade, autor, instanteUtc, origem, operacaoId, true);
    }

    static MovimentacaoEstoque movimentar(java.sql.Connection conexao, long produtoId, TipoMovimentacao tipo,
            int quantidade, long autor, Instant instanteUtc, String origem, String operacaoId,
            boolean exigirProdutoAtivo) throws SQLException {
        instanteUtc = instanteUtc.truncatedTo(ChronoUnit.MICROS);
        origem = origem.trim();
        operacaoId = operacaoId.trim();
        try (var existente = conexao.prepareStatement("SELECT id,produto_id,tipo,quantidade,usuario_autor_id,instante_utc,origem,operacao_id,saldo_resultante FROM movimentacao_estoque WHERE operacao_id=? FOR UPDATE")) {
            existente.setString(1, operacaoId);
            try (var r = existente.executeQuery()) {
                if (r.next()) {
                    boolean igual = r.getLong("produto_id") == produtoId && r.getString("tipo").equals(tipo.name())
                            && r.getInt("quantidade") == quantidade && r.getLong("usuario_autor_id") == autor
                            && r.getString("origem").equals(origem);
                    if (!igual) throw new IllegalStateException("Operação de estoque já usada com dados diferentes.");
                    return new MovimentacaoEstoque(r.getLong("id"), produtoId, tipo, quantidade, autor, r.getTimestamp("instante_utc").toInstant(),
                            origem, operacaoId, r.getInt("saldo_resultante"));
                }
            }
        }
        int saldo;
        String sqlProduto = exigirProdutoAtivo ? "SELECT saldo FROM produto WHERE id=? AND ativo=TRUE FOR UPDATE" : "SELECT saldo FROM produto WHERE id=? FOR UPDATE";
        try (var comando = conexao.prepareStatement(sqlProduto)) {
            comando.setLong(1, produtoId);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) throw new IllegalArgumentException("Produto não encontrado.");
                saldo = resultado.getInt(1);
            }
        }
        long novo = tipo == TipoMovimentacao.ENTRADA ? (long) saldo + quantidade : (long) saldo - quantidade;
        if (novo < 0) throw new IllegalStateException("Saldo insuficiente.");
        if (novo > Integer.MAX_VALUE) throw new IllegalArgumentException("Saldo excede limite suportado.");
        try (var comando = conexao.prepareStatement("UPDATE produto SET saldo = ? WHERE id = ?")) {
            comando.setInt(1, (int) novo); comando.setLong(2, produtoId); comando.executeUpdate();
        }
        try (var comando = conexao.prepareStatement("INSERT INTO movimentacao_estoque (produto_id,tipo,quantidade,usuario_autor_id,instante_utc,origem,operacao_id,saldo_resultante) VALUES (?,?,?,?,?,?,?,?)", java.sql.Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1,produtoId); comando.setString(2,tipo.name()); comando.setInt(3,quantidade); comando.setLong(4,autor);
            comando.setTimestamp(5,Timestamp.from(instanteUtc)); comando.setString(6,origem); comando.setString(7,operacaoId); comando.setInt(8,(int)novo);
            comando.executeUpdate(); try(var keys=comando.getGeneratedKeys()) { if(!keys.next()) throw new SQLException("ID de movimentação ausente."); return new MovimentacaoEstoque(keys.getLong(1),produtoId,tipo,quantidade,autor,instanteUtc,origem,operacaoId,(int)novo); }
        }
    }

    @Override public SituacaoEstoque consultarSituacao(long produtoId) {
        try (var conexao = banco.abrir(); var comando = conexao.prepareStatement("SELECT saldo, estoque_minimo, estoque_maximo FROM produto WHERE id = ?")) {
            comando.setLong(1, produtoId);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) throw new IllegalArgumentException("Produto não encontrado.");
                int saldo = resultado.getInt(1), minimo = resultado.getInt(2), maximo = resultado.getInt(3);
                return new SituacaoEstoque(produtoId, saldo, minimo, maximo, SituacaoEstoque.calcularAlerta(saldo, minimo, maximo));
            }
        } catch (SQLException e) { throw falha(e); }
    }

    private static MovimentacaoEstoque porOperacao(java.sql.Connection conexao, String operacaoId) throws SQLException {
        try (var comando = conexao.prepareStatement("SELECT id, produto_id, tipo, quantidade, usuario_autor_id, instante_utc, origem, operacao_id, saldo_resultante FROM movimentacao_estoque WHERE operacao_id = ? FOR UPDATE")) {
            comando.setString(1, operacaoId);
            try (var r = comando.executeQuery()) {
                return r.next() ? new MovimentacaoEstoque(r.getLong(1), r.getLong(2), TipoMovimentacao.valueOf(r.getString(3)),
                        r.getInt(4), r.getLong(5), r.getTimestamp(6).toInstant(), r.getString(7), r.getString(8), r.getInt(9)) : null;
            }
        }
    }

    private MovimentacaoEstoque consultarOperacao(String operacaoId) throws SQLException {
        try (var conexao = banco.abrir()) { return porOperacao(conexao, operacaoId); }
    }

    private static boolean mesmaOperacao(MovimentacaoEstoque existente, MovimentacaoEstoque solicitada) {
        return existente != null && existente.produtoId() == solicitada.produtoId()
                && existente.tipo() == solicitada.tipo() && existente.quantidade() == solicitada.quantidade()
                && existente.usuarioAutorId() == solicitada.usuarioAutorId()
                && existente.origem().equals(solicitada.origem());
    }

    static boolean violacaoUnicaOperacao(SQLException e) {
        return e.getErrorCode() == 1062 && e.getSQLState() != null && e.getSQLState().startsWith("23")
                && e.getMessage() != null && e.getMessage().contains("uq_movimentacao_operacao");
    }

    private static IllegalStateException falha(SQLException e) {
        if ("23000".equals(e.getSQLState())) return new IllegalStateException("Identificador de operação duplicado ou conflito de integridade.", e);
        return new IllegalStateException("Falha na persistência de estoque.", e);
    }
}
