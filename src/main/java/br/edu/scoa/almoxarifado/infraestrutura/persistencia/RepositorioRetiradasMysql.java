package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.almoxarifado.aplicacao.RepositorioRetiradas;
import br.edu.scoa.almoxarifado.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import java.sql.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class RepositorioRetiradasMysql implements RepositorioRetiradas {
    private final ConfiguracaoBanco banco;

    public RepositorioRetiradasMysql(ConfiguracaoBanco banco) {
        this.banco = java.util.Objects.requireNonNull(banco);
    }

    @Override
    public RetiradaMaterial retirar(long produto, long responsavel, int quantidade, LocalDate data, LocalDate prazo,
                                    long autor, Instant instante, String origem, String operacao, LocalDate hoje) {
        return repetirDeadlock(() -> retirarUmaVez(produto, responsavel, quantidade, data, prazo, autor, instante, origem, operacao, hoje));
    }

    private RetiradaMaterial retirarUmaVez(long produto, long responsavel, int quantidade, LocalDate data, LocalDate prazo,
                                           long autor, Instant instante, String origem, String operacao, LocalDate hoje) {
        instante = instante.truncatedTo(ChronoUnit.MICROS);
        origem = normalizar(origem, 120, "origem");
        operacao = normalizar(operacao, 97, "operacaoId");
        String operacaoRetirada = "R:" + operacao;
        String operacaoMovimentacao = "MR:" + operacao;

        try (var c = banco.abrir()) {
            c.setAutoCommit(false);
            try {
                RetiradaMaterial anterior = retiradaPorOperacao(c, operacaoRetirada);
                if (anterior != null) {
                    verificarIgual(anterior, produto, responsavel, quantidade, data, prazo, autor, origem);
                    c.commit();
                    return anterior;
                }

                String tipo;
                try (var q = c.prepareStatement("SELECT tipo FROM produto WHERE id=? AND ativo=TRUE FOR UPDATE")) {
                    q.setLong(1, produto);
                    try (var r = q.executeQuery()) {
                        if (!r.next()) {
                            throw new IllegalArgumentException("Produto ativo não encontrado.");
                        }
                        tipo = r.getString(1);
                    }
                }

                try (var q = c.prepareStatement(
                        "SELECT id FROM retirada_material " +
                        "WHERE responsavel_id = ? AND situacao = 'ABERTA' " +
                        "AND quantidade_devolvida < quantidade AND prazo_devolucao < ? " +
                        "FOR UPDATE")) {
                    q.setLong(1, responsavel);
                    q.setDate(2, Date.valueOf(hoje));
                    try (var r = q.executeQuery()) {
                        while (r.next()) {
                            if (tipoProduto(c, r.getLong(1)).equals(TipoProduto.MATERIAL_PERMANENTE.name())) {
                                throw new IllegalStateException("Responsável possui retirada permanente vencida pendente.");
                            }
                        }
                    }
                }

                RepositorioMovimentacoesEstoqueMysql.movimentar(
                        c, produto, TipoMovimentacao.SAIDA, quantidade, autor, instante, origem, operacaoMovimentacao);

                long id;
                try (var q = c.prepareStatement(
                        "INSERT INTO retirada_material(produto_id,responsavel_id,quantidade,data_retirada,prazo_devolucao,usuario_autor_id,instante_utc,origem,operacao_id) " +
                        "VALUES(?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    q.setLong(1, produto);
                    q.setLong(2, responsavel);
                    q.setInt(3, quantidade);
                    q.setDate(4, Date.valueOf(data));
                    q.setDate(5, Date.valueOf(prazo));
                    q.setLong(6, autor);
                    q.setTimestamp(7, Timestamp.from(instante));
                    q.setString(8, origem);
                    q.setString(9, operacaoRetirada);
                    q.executeUpdate();
                    try (var keys = q.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getLong(1);
                    }
                }

                c.commit();
                return new RetiradaMaterial(id, produto, responsavel, quantidade, 0, data, prazo, autor, instante, origem, operacao, tipo);
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException sql && violacaoOperacao(sql, "uq_retirada_operacao")) {
                    RetiradaMaterial concorrente = consultarRetiradaPorOperacao(operacaoRetirada);
                    if (concorrente != null) {
                        verificarIgual(concorrente, produto, responsavel, quantidade, data, prazo, autor, origem);
                        return concorrente;
                    }
                }
                throw runtime(e);
            }
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    @Override
    public RetiradaMaterial devolver(long retiradaId, int quantidade, long autor, Instant instante, String origem, String operacao) {
        return repetirDeadlock(() -> devolverUmaVez(retiradaId, quantidade, autor, instante, origem, operacao));
    }

    @Override
    public List<RetiradaMaterial> listarPendentes() {
        String sql = "SELECT r.id,r.produto_id,r.responsavel_id,r.quantidade,r.quantidade_devolvida," +
                "r.data_retirada,r.prazo_devolucao,r.usuario_autor_id,r.instante_utc,r.origem,r.operacao_id,p.tipo " +
                "FROM retirada_material r JOIN produto p ON p.id=r.produto_id " +
                "WHERE r.quantidade_devolvida < r.quantidade ORDER BY r.prazo_devolucao,r.id";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql); var r = q.executeQuery()) {
            var pendentes = new ArrayList<RetiradaMaterial>();
            while (r.next()) pendentes.add(map(r));
            return List.copyOf(pendentes);
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    private RetiradaMaterial devolverUmaVez(long retiradaId, int quantidade, long autor, Instant instante, String origem, String operacao) {
        instante = instante.truncatedTo(ChronoUnit.MICROS);
        origem = normalizar(origem, 120, "origem");
        operacao = normalizar(operacao, 97, "operacaoId");
        String operacaoDevolucao = "D:" + operacao;
        String operacaoMovimentacao = "MD:" + operacao;

        try (var c = banco.abrir()) {
            c.setAutoCommit(false);
            try {
                DevolucaoExistente existente = devolucaoPorOperacao(c, operacaoDevolucao, false);
                long retiradaBloqueada = existente == null ? retiradaId : existente.retiradaId();
                long produtoBloqueado = produtoDaRetirada(c, retiradaBloqueada);
                bloquearProduto(c, produtoBloqueado);
                RetiradaMaterial retirada = retirada(c, retiradaBloqueada);

                existente = devolucaoPorOperacao(c, operacaoDevolucao, true);
                if (existente != null) {
                    if (existente.retiradaId() != retiradaId || existente.quantidade() != quantidade
                            || existente.autorId() != autor || !existente.origem().equals(origem)) {
                        throw new IllegalStateException("Operação de devolução reutilizada com dados diferentes.");
                    }
                    RetiradaMaterial resultado = resultadoRegistrado(retirada, existente.quantidadeDevolvidaResultante());
                    c.commit();
                    return resultado;
                }

                if (retiradaBloqueada != retiradaId) {
                    throw new IllegalStateException("Operação de devolução reutilizada com dados diferentes.");
                }

                if (quantidade > retirada.pendente()) {
                    throw new IllegalArgumentException("Devolução excede a quantidade pendente.");
                }

                RepositorioMovimentacoesEstoqueMysql.movimentar(
                        c, retirada.produtoId(), TipoMovimentacao.ENTRADA, quantidade, autor, instante, origem, operacaoMovimentacao, false);

                int quantidadeDevolvidaResultante = retirada.quantidadeDevolvida() + quantidade;

                try (var q = c.prepareStatement(
                        "INSERT INTO devolucao_material(retirada_id,quantidade,quantidade_devolvida_resultante,usuario_autor_id,instante_utc,origem,operacao_id) " +
                        "VALUES(?,?,?,?,?,?,?)")) {
                    q.setLong(1, retiradaId);
                    q.setInt(2, quantidade);
                    q.setInt(3, quantidadeDevolvidaResultante);
                    q.setLong(4, autor);
                    q.setTimestamp(5, Timestamp.from(instante));
                    q.setString(6, origem);
                    q.setString(7, operacaoDevolucao);
                    q.executeUpdate();
                }

                try (var q = c.prepareStatement(
                        "UPDATE retirada_material " +
                        "SET quantidade_devolvida = quantidade_devolvida + ?, " +
                        "    situacao = IF(quantidade_devolvida = quantidade, 'DEVOLVIDA', 'ABERTA') " +
                        "WHERE id = ? AND quantidade_devolvida + ? <= quantidade")) {
                    q.setInt(1, quantidade);
                    q.setLong(2, retiradaId);
                    q.setInt(3, quantidade);
                    if (q.executeUpdate() != 1) {
                        throw new IllegalStateException("Conflito na devolução.");
                    }
                }

                c.commit();
                return retirada(c, retiradaId);
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException sql && (violacaoOperacao(sql, "uq_devolucao_operacao") || violacaoOperacao(sql, "uq_movimentacao_operacao"))) {
                    DevolucaoExistente concorrente = consultarDevolucaoPorOperacao(operacaoDevolucao);
                    if (concorrente != null) {
                        if (concorrente.retiradaId() != retiradaId || concorrente.quantidade() != quantidade
                                || concorrente.autorId() != autor || !concorrente.origem().equals(origem)) {
                            throw new IllegalStateException("Operação de devolução reutilizada com dados diferentes.", sql);
                        }
                        return resultadoRegistrado(consultarRetirada(retiradaId), concorrente.quantidadeDevolvidaResultante());
                    }
                }
                throw runtime(e);
            }
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    private static RetiradaMaterial retirada(Connection c, long id) throws SQLException {
        try (var q = c.prepareStatement(
                "SELECT r.id,r.produto_id,r.responsavel_id,r.quantidade,r.quantidade_devolvida,r.data_retirada,r.prazo_devolucao,r.usuario_autor_id,r.instante_utc,r.origem,r.operacao_id,p.tipo " +
                "FROM retirada_material r JOIN produto p ON p.id=r.produto_id WHERE r.id=? FOR UPDATE")) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) {
                if (!r.next()) {
                    throw new IllegalArgumentException("Retirada não encontrada.");
                }
                return map(r);
            }
        }
    }

    private static RetiradaMaterial retiradaPorOperacao(Connection c, String op) throws SQLException {
        String legado = op.startsWith("R:") ? op.substring(2) : op;
        try (var q = c.prepareStatement("SELECT id FROM retirada_material WHERE operacao_id=? OR operacao_id=? " +
                "ORDER BY (operacao_id=?) DESC LIMIT 1")) {
            q.setString(1, op);
            q.setString(2, legado);
            q.setString(3, op);
            try (var r = q.executeQuery()) {
                if (!r.next()) {
                    return null;
                }
                long id = r.getLong(1);
                try (var consulta = c.prepareStatement(
                        "SELECT r.id,r.produto_id,r.responsavel_id,r.quantidade,r.quantidade_devolvida,r.data_retirada,r.prazo_devolucao,r.usuario_autor_id,r.instante_utc,r.origem,r.operacao_id,p.tipo " +
                        "FROM retirada_material r JOIN produto p ON p.id=r.produto_id WHERE r.id=?")) {
                    consulta.setLong(1, id);
                    try (var resultado = consulta.executeQuery()) {
                        return resultado.next() ? map(resultado) : null;
                    }
                }
            }
        }
    }

    private record DevolucaoExistente(long retiradaId, int quantidade, int quantidadeDevolvidaResultante, long autorId, String origem) {}

    private static DevolucaoExistente devolucaoPorOperacao(Connection c, String op, boolean bloquear) throws SQLException {
        String legado = op.startsWith("D:") ? op.substring(2) : op;
        try (var q = c.prepareStatement(
                "SELECT retirada_id, quantidade, quantidade_devolvida_resultante, usuario_autor_id, origem " +
                "FROM devolucao_material WHERE operacao_id = ? OR operacao_id = ? " +
                "ORDER BY (operacao_id = ?) DESC LIMIT 1" + (bloquear ? " FOR UPDATE" : ""))) {
            q.setString(1, op);
            q.setString(2, legado);
            q.setString(3, op);
            try (var r = q.executeQuery()) {
                return r.next()
                        ? new DevolucaoExistente(r.getLong(1), r.getInt(2), r.getInt(3), r.getLong(4), r.getString(5))
                        : null;
            }
        }
    }

    private static void verificarIgual(RetiradaMaterial r, long p, long resp, int qtd, LocalDate data, LocalDate prazo, long autor, String origem) {
        if (r.produtoId() != p || r.responsavelId() != resp || r.quantidade() != qtd
                || !r.dataRetirada().equals(data) || !r.prazoDevolucao().equals(prazo)
                || r.usuarioAutorId() != autor || !r.origem().equals(origem)) {
            throw new IllegalStateException("Operação já utilizada com dados diferentes.");
        }
    }

    private static String normalizar(String valor, int limite, String campo) {
        if (valor == null || valor.trim().isEmpty() || valor.trim().length() > limite) {
            throw new IllegalArgumentException(campo + " inválido.");
        }
        return valor.trim();
    }

    private static long produtoDaRetirada(Connection c, long retiradaId) throws SQLException {
        try (var q = c.prepareStatement("SELECT produto_id FROM retirada_material WHERE id = ?")) {
            q.setLong(1, retiradaId);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Retirada não encontrada.");
                return r.getLong(1);
            }
        }
    }

    private static void bloquearProduto(Connection c, long produtoId) throws SQLException {
        try (var q = c.prepareStatement("SELECT id FROM produto WHERE id = ? FOR UPDATE")) {
            q.setLong(1, produtoId);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Produto não encontrado.");
            }
        }
    }

    private static String tipoProduto(Connection c, long retiradaId) throws SQLException {
        try (var q = c.prepareStatement("SELECT p.tipo FROM produto p JOIN retirada_material r ON r.produto_id = p.id WHERE r.id = ?")) {
            q.setLong(1, retiradaId);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Retirada não encontrada.");
                return r.getString(1);
            }
        }
    }

    private RetiradaMaterial consultarRetirada(long id) {
        try (var c = banco.abrir()) {
            return retirada(c, id);
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    private RetiradaMaterial consultarRetiradaPorOperacao(String operacao) {
        try (var c = banco.abrir()) {
            return retiradaPorOperacao(c, operacao);
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    private DevolucaoExistente consultarDevolucaoPorOperacao(String operacao) {
        try (var c = banco.abrir()) {
            return devolucaoPorOperacao(c, operacao, false);
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    private static boolean violacaoOperacao(SQLException e, String constraint) {
        return e.getErrorCode() == 1062
                && e.getSQLState() != null && e.getSQLState().startsWith("23")
                && e.getMessage() != null && e.getMessage().contains(constraint);
    }

    private static RetiradaMaterial map(ResultSet r) throws SQLException {
        String operacaoInterna = r.getString(11);
        String operacaoExterna = operacaoInterna.startsWith("R:") ? operacaoInterna.substring(2) : operacaoInterna;
        return new RetiradaMaterial(
                r.getLong(1), r.getLong(2), r.getLong(3), r.getInt(4), r.getInt(5),
                r.getDate(6).toLocalDate(), r.getDate(7).toLocalDate(), r.getLong(8),
                r.getTimestamp(9).toInstant(), r.getString(10), operacaoExterna, r.getString(12));
    }

    private static RetiradaMaterial resultadoRegistrado(RetiradaMaterial atual, int quantidadeDevolvida) {
        return new RetiradaMaterial(
                atual.id(), atual.produtoId(), atual.responsavelId(), atual.quantidade(),
                quantidadeDevolvida, atual.dataRetirada(), atual.prazoDevolucao(),
                atual.usuarioAutorId(), atual.instanteUtc(), atual.origem(), atual.operacaoId(), atual.tipoProduto());
    }

    private static RuntimeException runtime(Exception e) {
        return e instanceof RuntimeException x ? x : falha((SQLException) e);
    }

    private static IllegalStateException falha(SQLException e) {
        return new IllegalStateException("Falha na persistência de retirada/devolução.", e);
    }

    private static <T> T repetirDeadlock(Supplier<T> operacao) {
        for (int tentativa = 1; ; tentativa++) {
            try {
                return operacao.get();
            } catch (RuntimeException e) {
                if (tentativa >= 3 || !deadlockTransitorio(e)) throw e;
            }
        }
    }

    private static boolean deadlockTransitorio(Throwable erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql && (sql.getErrorCode() == 1213 || sql.getErrorCode() == 1205
                    || "40001".equals(sql.getSQLState()))) return true;
        }
        return false;
    }
}
