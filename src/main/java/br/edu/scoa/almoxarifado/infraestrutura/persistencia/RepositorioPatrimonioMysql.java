package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.almoxarifado.aplicacao.RepositorioPatrimonio;
import br.edu.scoa.almoxarifado.dominio.BaixaBem;
import br.edu.scoa.almoxarifado.dominio.BemPatrimonial;
import br.edu.scoa.almoxarifado.dominio.SituacaoBem;
import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;
import br.edu.scoa.almoxarifado.dominio.TransferenciaBem;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class RepositorioPatrimonioMysql implements RepositorioPatrimonio {
    private static final String SQL_BEM = "SELECT b.id,b.produto_id,b.numero_tombo,b.setor_id,b.situacao," +
            "b.usuario_autor_id,b.instante_utc,b.origem,b.operacao_id,p.tipo " +
            "FROM bem_patrimonial b JOIN produto p ON p.id=b.produto_id ";
    private final ConfiguracaoBanco banco;

    public RepositorioPatrimonioMysql(ConfiguracaoBanco banco) {
        this.banco = java.util.Objects.requireNonNull(banco);
    }

    @Override
    public BemPatrimonial tombar(long produtoId, String numeroTombo, long setorId, long autor,
                                 Instant instanteUtc, String origem, String operacaoId) {
        String tombo = BemPatrimonial.normalizarTombo(numeroTombo);
        String origemNormalizada = BemPatrimonial.normalizar(origem, 120, "origem");
        String operacaoNormalizada = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        Instant instante = normalizarInstante(instanteUtc);
        return repetirDeadlock(() -> tombarUmaVez(produtoId, tombo, setorId, autor, instante,
                origemNormalizada, operacaoNormalizada));
    }

    private BemPatrimonial tombarUmaVez(long produtoId, String tombo, long setorId, long autor,
                                       Instant instante, String origem, String operacaoId) {
        try (var c = banco.abrir()) {
            c.setAutoCommit(false);
            try {
                BemPatrimonial existente = bemPorOperacao(c, operacaoId, true);
                if (existente != null) {
                    exigirMesmoTombamento(existente, produtoId, tombo, setorId, autor, origem);
                    c.commit();
                    return existente;
                }

                TipoProduto tipo;
                try (var q = c.prepareStatement("SELECT tipo,ativo FROM produto WHERE id=? FOR UPDATE")) {
                    q.setLong(1, produtoId);
                    try (var r = q.executeQuery()) {
                        if (!r.next()) throw new IllegalArgumentException("Produto não encontrado.");
                        if (!r.getBoolean("ativo")) throw new IllegalArgumentException("Produto inativo não pode ser tombado.");
                        tipo = TipoProduto.valueOf(r.getString("tipo"));
                    }
                }
                if (tipo != TipoProduto.MATERIAL_PERMANENTE) {
                    throw new IllegalArgumentException("Somente produto MATERIAL_PERMANENTE pode ser tombado.");
                }

                RepositorioMovimentacoesEstoqueMysql.movimentar(c, produtoId, TipoMovimentacao.SAIDA,
                        1, autor, instante, origem, "MT:" + operacaoId);

                long id;
                try (var q = c.prepareStatement("INSERT INTO bem_patrimonial " +
                        "(produto_id,numero_tombo,setor_id,situacao,usuario_autor_id,instante_utc,origem,operacao_id) " +
                        "VALUES(?,?,?,'DISPONIVEL',?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    q.setLong(1, produtoId);
                    q.setString(2, tombo);
                    q.setLong(3, setorId);
                    q.setLong(4, autor);
                    q.setTimestamp(5, Timestamp.from(instante));
                    q.setString(6, origem);
                    q.setString(7, operacaoId);
                    q.executeUpdate();
                    try (var keys = q.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID do bem tombado ausente.");
                        id = keys.getLong(1);
                    }
                }
                c.commit();
                return new BemPatrimonial(id, produtoId, tombo, setorId, SituacaoBem.DISPONIVEL,
                        autor, instante, origem, operacaoId, tipo);
            } catch (Exception e) {
                rollback(c, e);
                if (e instanceof SQLException sql && violacaoUnica(sql)) {
                    BemPatrimonial concorrente = consultarBemPorOperacao(operacaoId).orElse(null);
                    if (concorrente != null) {
                        exigirMesmoTombamento(concorrente, produtoId, tombo, setorId, autor, origem);
                        return concorrente;
                    }
                    if (sql.getMessage() != null && sql.getMessage().contains("uq_bem_numero_tombo")) {
                        throw new IllegalStateException("Número de tombo já cadastrado.", sql);
                    }
                }
                throw runtime(e);
            }
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    @Override
    public Optional<BemPatrimonial> consultarBem(long bemId) {
        try (var c = banco.abrir(); var q = c.prepareStatement(SQL_BEM + "WHERE b.id=?")) {
            q.setLong(1, bemId);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(bem(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<BemPatrimonial> consultarBemPorOperacao(String operacaoId) {
        try (var c = banco.abrir()) {
            BemPatrimonial bem = bemPorOperacao(c, BemPatrimonial.normalizar(operacaoId, 97, "operacaoId"), false);
            return Optional.ofNullable(bem);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public List<BemPatrimonial> listarBensPorSetor(long setorId) {
        try (var c = banco.abrir(); var q = c.prepareStatement(SQL_BEM + "WHERE b.setor_id=? ORDER BY b.numero_tombo,b.id")) {
            q.setLong(1, setorId);
            try (var r = q.executeQuery()) {
                var bens = new ArrayList<BemPatrimonial>();
                while (r.next()) bens.add(bem(r));
                return List.copyOf(bens);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public TransferenciaBem transferir(long bemId, long setorDestinoId, long autor,
                                       Instant instanteUtc, String origem, String operacaoId) {
        Instant instante = normalizarInstante(instanteUtc);
        String origemNormalizada = BemPatrimonial.normalizar(origem, 120, "origem");
        String operacaoNormalizada = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        return repetirDeadlock(() -> transferirUmaVez(bemId, setorDestinoId, autor, instante,
                origemNormalizada, operacaoNormalizada));
    }

    private TransferenciaBem transferirUmaVez(long bemId, long setorDestinoId, long autor,
                                               Instant instante, String origem, String operacaoId) {
        try (var c = banco.abrir()) {
            c.setAutoCommit(false);
            try {
                BemPatrimonial bem = bem(c, bemId, true);
                TransferenciaBem existente = transferenciaPorOperacao(c, operacaoId, true);
                if (existente != null) {
                    exigirMesmaTransferencia(existente, bemId, setorDestinoId, autor, origem);
                    c.commit();
                    return existente;
                }
                if (bem.situacao() != SituacaoBem.DISPONIVEL) {
                    throw new IllegalStateException("Bem baixado não pode ser transferido.");
                }
                TransferenciaBem transferencia = new TransferenciaBem(0, bemId, bem.setorId(),
                        setorDestinoId, autor, instante, origem, operacaoId);
                long id;
                try (var q = c.prepareStatement("INSERT INTO transferencia_bem " +
                        "(bem_id,setor_origem_id,setor_destino_id,usuario_autor_id,instante_utc,origem,operacao_id) " +
                        "VALUES(?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    q.setLong(1, bemId);
                    q.setLong(2, transferencia.setorOrigemId());
                    q.setLong(3, setorDestinoId);
                    q.setLong(4, autor);
                    q.setTimestamp(5, Timestamp.from(instante));
                    q.setString(6, origem);
                    q.setString(7, operacaoId);
                    q.executeUpdate();
                    try (var keys = q.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID da transferência ausente.");
                        id = keys.getLong(1);
                    }
                }
                try (var q = c.prepareStatement("UPDATE bem_patrimonial SET setor_id=? " +
                        "WHERE id=? AND situacao='DISPONIVEL'")) {
                    q.setLong(1, setorDestinoId);
                    q.setLong(2, bemId);
                    if (q.executeUpdate() != 1) throw new IllegalStateException("Conflito ao transferir bem.");
                }
                c.commit();
                return new TransferenciaBem(id, bemId, bem.setorId(), setorDestinoId, autor, instante, origem, operacaoId);
            } catch (Exception e) {
                rollback(c, e);
                if (e instanceof SQLException sql && violacaoUnica(sql)) {
                    TransferenciaBem concorrente = consultarTransferenciaPorOperacao(operacaoId).orElse(null);
                    if (concorrente != null) {
                        exigirMesmaTransferencia(concorrente, bemId, setorDestinoId, autor, origem);
                        return concorrente;
                    }
                }
                throw runtime(e);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<TransferenciaBem> consultarTransferenciaPorOperacao(String operacaoId) {
        try (var c = banco.abrir()) {
            return Optional.ofNullable(transferenciaPorOperacao(c,
                    BemPatrimonial.normalizar(operacaoId, 97, "operacaoId"), false));
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public List<TransferenciaBem> historicoTransferencias(long bemId) {
        return listarTransferencias("WHERE bem_id=?", bemId);
    }

    @Override
    public List<TransferenciaBem> historicoTransferenciasDoSetor(long setorId) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,bem_id,setor_origem_id,setor_destino_id," +
                "usuario_autor_id,instante_utc,origem,operacao_id FROM transferencia_bem " +
                "WHERE setor_origem_id=? OR setor_destino_id=? ORDER BY instante_utc,id")) {
            q.setLong(1, setorId);
            q.setLong(2, setorId);
            try (var r = q.executeQuery()) {
                var eventos = new ArrayList<TransferenciaBem>();
                while (r.next()) eventos.add(transferencia(r));
                return List.copyOf(eventos);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    private List<TransferenciaBem> listarTransferencias(String filtro, long id) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,bem_id,setor_origem_id,setor_destino_id," +
                "usuario_autor_id,instante_utc,origem,operacao_id FROM transferencia_bem " + filtro + " ORDER BY instante_utc,id")) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) {
                var eventos = new ArrayList<TransferenciaBem>();
                while (r.next()) eventos.add(transferencia(r));
                return List.copyOf(eventos);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public BaixaBem baixar(long bemId, String justificativa, long autor,
                           Instant instanteUtc, String origem, String operacaoId) {
        Instant instante = normalizarInstante(instanteUtc);
        String justificativaNormalizada = justificativa == null ? "" : justificativa.trim();
        String origemNormalizada = BemPatrimonial.normalizar(origem, 120, "origem");
        String operacaoNormalizada = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        BaixaBem validacao = new BaixaBem(0, bemId, justificativaNormalizada, autor, instante,
                origemNormalizada, operacaoNormalizada);
        return repetirDeadlock(() -> baixarUmaVez(validacao));
    }

    private BaixaBem baixarUmaVez(BaixaBem solicitada) {
        try (var c = banco.abrir()) {
            c.setAutoCommit(false);
            try {
                BemPatrimonial bem = bem(c, solicitada.bemId(), true);
                BaixaBem existente = baixaPorOperacao(c, solicitada.operacaoId(), true);
                if (existente != null) {
                    exigirMesmaBaixa(existente, solicitada);
                    c.commit();
                    return existente;
                }
                if (bem.situacao() != SituacaoBem.DISPONIVEL) throw new IllegalStateException("Bem já está baixado.");
                long id;
                try (var q = c.prepareStatement("INSERT INTO baixa_bem " +
                        "(bem_id,justificativa,usuario_autor_id,instante_utc,origem,operacao_id) VALUES(?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    q.setLong(1, solicitada.bemId());
                    q.setString(2, solicitada.justificativa());
                    q.setLong(3, solicitada.usuarioAutorId());
                    q.setTimestamp(4, Timestamp.from(solicitada.instanteUtc()));
                    q.setString(5, solicitada.origem());
                    q.setString(6, solicitada.operacaoId());
                    q.executeUpdate();
                    try (var keys = q.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID da baixa ausente.");
                        id = keys.getLong(1);
                    }
                }
                try (var q = c.prepareStatement("UPDATE bem_patrimonial SET situacao='BAIXADO' " +
                        "WHERE id=? AND situacao='DISPONIVEL'")) {
                    q.setLong(1, solicitada.bemId());
                    if (q.executeUpdate() != 1) throw new IllegalStateException("Conflito ao baixar bem.");
                }
                c.commit();
                return new BaixaBem(id, solicitada.bemId(), solicitada.justificativa(),
                        solicitada.usuarioAutorId(), solicitada.instanteUtc(), solicitada.origem(), solicitada.operacaoId());
            } catch (Exception e) {
                rollback(c, e);
                if (e instanceof SQLException sql && violacaoUnica(sql)) {
                    BaixaBem concorrente = consultarBaixaPorOperacao(solicitada.operacaoId()).orElse(null);
                    if (concorrente != null) {
                        exigirMesmaBaixa(concorrente, solicitada);
                        return concorrente;
                    }
                    if (sql.getMessage() != null && sql.getMessage().contains("uq_baixa_bem")) {
                        throw new IllegalStateException("Bem já possui baixa registrada.", sql);
                    }
                }
                throw runtime(e);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<BaixaBem> consultarBaixaPorOperacao(String operacaoId) {
        try (var c = banco.abrir()) {
            return Optional.ofNullable(baixaPorOperacao(c,
                    BemPatrimonial.normalizar(operacaoId, 97, "operacaoId"), false));
        } catch (SQLException e) { throw falha(e); }
    }

    private static BemPatrimonial bem(Connection c, long id, boolean bloquear) throws SQLException {
        try (var q = c.prepareStatement(SQL_BEM + "WHERE b.id=?" + (bloquear ? " FOR UPDATE" : ""))) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Bem patrimonial não encontrado.");
                return bem(r);
            }
        }
    }

    private static BemPatrimonial bemPorOperacao(Connection c, String operacaoId, boolean bloquear) throws SQLException {
        try (var q = c.prepareStatement(SQL_BEM + "WHERE b.operacao_id=?" + (bloquear ? " FOR UPDATE" : ""))) {
            q.setString(1, operacaoId);
            try (var r = q.executeQuery()) { return r.next() ? bem(r) : null; }
        }
    }

    private static TransferenciaBem transferenciaPorOperacao(Connection c, String operacaoId,
                                                              boolean bloquear) throws SQLException {
        try (var q = c.prepareStatement("SELECT id,bem_id,setor_origem_id,setor_destino_id,usuario_autor_id," +
                "instante_utc,origem,operacao_id FROM transferencia_bem WHERE operacao_id=?" +
                (bloquear ? " FOR UPDATE" : ""))) {
            q.setString(1, operacaoId);
            try (var r = q.executeQuery()) { return r.next() ? transferencia(r) : null; }
        }
    }

    private static BaixaBem baixaPorOperacao(Connection c, String operacaoId, boolean bloquear) throws SQLException {
        try (var q = c.prepareStatement("SELECT id,bem_id,justificativa,usuario_autor_id,instante_utc,origem,operacao_id " +
                "FROM baixa_bem WHERE operacao_id=?" + (bloquear ? " FOR UPDATE" : ""))) {
            q.setString(1, operacaoId);
            try (var r = q.executeQuery()) { return r.next() ? baixa(r) : null; }
        }
    }

    private static BemPatrimonial bem(ResultSet r) throws SQLException {
        return new BemPatrimonial(r.getLong("id"), r.getLong("produto_id"), r.getString("numero_tombo"),
                r.getLong("setor_id"), SituacaoBem.valueOf(r.getString("situacao")),
                r.getLong("usuario_autor_id"), r.getTimestamp("instante_utc").toInstant(),
                r.getString("origem"), r.getString("operacao_id"), TipoProduto.valueOf(r.getString("tipo")));
    }

    private static TransferenciaBem transferencia(ResultSet r) throws SQLException {
        return new TransferenciaBem(r.getLong("id"), r.getLong("bem_id"), r.getLong("setor_origem_id"),
                r.getLong("setor_destino_id"), r.getLong("usuario_autor_id"),
                r.getTimestamp("instante_utc").toInstant(), r.getString("origem"), r.getString("operacao_id"));
    }

    private static BaixaBem baixa(ResultSet r) throws SQLException {
        return new BaixaBem(r.getLong("id"), r.getLong("bem_id"), r.getString("justificativa"),
                r.getLong("usuario_autor_id"), r.getTimestamp("instante_utc").toInstant(),
                r.getString("origem"), r.getString("operacao_id"));
    }

    private static void exigirMesmoTombamento(BemPatrimonial existente, long produtoId, String tombo,
                                               long setorId, long autor, String origem) {
        if (existente.produtoId() != produtoId || !existente.numeroTombo().equals(tombo)
                || existente.setorId() != setorId || existente.usuarioAutorId() != autor
                || !existente.origem().equals(origem)) {
            throw new IllegalStateException("Operação de tombamento reutilizada com dados diferentes.");
        }
    }

    private static void exigirMesmaTransferencia(TransferenciaBem existente, long bemId,
                                                  long setorDestino, long autor, String origem) {
        if (existente.bemId() != bemId || existente.setorDestinoId() != setorDestino
                || existente.usuarioAutorId() != autor || !existente.origem().equals(origem)) {
            throw new IllegalStateException("Operação de transferência reutilizada com dados diferentes.");
        }
    }

    private static void exigirMesmaBaixa(BaixaBem existente, BaixaBem solicitada) {
        if (existente.bemId() != solicitada.bemId() || !existente.justificativa().equals(solicitada.justificativa())
                || existente.usuarioAutorId() != solicitada.usuarioAutorId()
                || !existente.origem().equals(solicitada.origem())) {
            throw new IllegalStateException("Operação de baixa reutilizada com dados diferentes.");
        }
    }

    private static Instant normalizarInstante(Instant instante) {
        if (instante == null) throw new IllegalArgumentException("Instante UTC obrigatório.");
        return instante.truncatedTo(ChronoUnit.MICROS);
    }

    private static void rollback(Connection c, Exception erro) {
        try { c.rollback(); } catch (SQLException rollback) { erro.addSuppressed(rollback); }
    }

    private static boolean violacaoUnica(SQLException e) {
        return e.getErrorCode() == 1062 && e.getSQLState() != null && e.getSQLState().startsWith("23");
    }

    private static boolean deadlock(Throwable erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof SQLException sql && (sql.getErrorCode() == 1213 || sql.getErrorCode() == 1205
                    || "40001".equals(sql.getSQLState()))) return true;
        }
        return false;
    }

    private static <T> T repetirDeadlock(Supplier<T> operacao) {
        for (int tentativa = 1; ; tentativa++) {
            try { return operacao.get(); }
            catch (RuntimeException e) {
                if (tentativa >= 3 || !deadlock(e)) throw e;
            }
        }
    }

    private static RuntimeException runtime(Exception e) {
        return e instanceof RuntimeException runtime ? runtime : falha((SQLException) e);
    }

    private static RuntimeException falha(SQLException e) {
        if (e.getErrorCode() == 1452) return new IllegalArgumentException("Produto ou bem relacionado não encontrado.", e);
        if ("23000".equals(e.getSQLState())) return new IllegalStateException("Conflito de integridade no patrimônio.", e);
        return new IllegalStateException("Falha na persistência patrimonial.", e);
    }
}
