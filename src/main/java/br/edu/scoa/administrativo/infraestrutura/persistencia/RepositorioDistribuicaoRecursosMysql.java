package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.RepositorioDistribuicaoRecursos;
import br.edu.scoa.administrativo.dominio.CentroCusto;
import br.edu.scoa.administrativo.dominio.DistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.LimiteRecurso;
import br.edu.scoa.administrativo.dominio.NovaDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.Recurso;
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
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public final class RepositorioDistribuicaoRecursosMysql implements RepositorioDistribuicaoRecursos {
    private static final int TENTATIVAS_RECUPERACAO_IDEMPOTENCIA = 5;
    private static final long INTERVALO_RECUPERACAO_IDEMPOTENCIA_MS = 20;
    private static final String COLUNAS_DISTRIBUICAO = "id,recurso_id,centro_origem_id,centro_destino_id,quantidade," +
            "estado,solicitante_id,instante_solicitacao_utc,operacao_solicitacao_id,decisor_id," +
            "instante_decisao_utc,resultado_decisao,justificativa_decisao,operacao_decisao_id," +
            "executor_id,instante_execucao_utc,operacao_execucao_id";
    private final ConfiguracaoBanco banco;

    public RepositorioDistribuicaoRecursosMysql(ConfiguracaoBanco banco) {
        this.banco = Objects.requireNonNull(banco);
    }

    @Override
    public Optional<Recurso> consultarRecurso(long recursoId) {
        try (var c = banco.abrir(); var q = c.prepareStatement(
                "SELECT id,codigo,nome,categoria,ativo FROM recurso WHERE id=?")) {
            q.setLong(1, recursoId);
            try (var r = q.executeQuery()) {
                return r.next() ? Optional.of(new Recurso(r.getLong("id"), r.getString("codigo"),
                        r.getString("nome"), r.getString("categoria"), r.getBoolean("ativo"))) : Optional.empty();
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<CentroCusto> consultarCentroCusto(long centroId) {
        try (var c = banco.abrir(); var q = c.prepareStatement(
                "SELECT id,codigo,nome,setor_id,ativo FROM centro_custo WHERE id=?")) {
            q.setLong(1, centroId);
            try (var r = q.executeQuery()) {
                return r.next() ? Optional.of(new CentroCusto(r.getLong("id"), r.getString("codigo"),
                        r.getString("nome"), r.getLong("setor_id"), r.getBoolean("ativo"))) : Optional.empty();
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<LimiteRecurso> consultarLimite(long recursoId) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT recurso_id,quantidade_maxima," +
                "usuario_autor_id,instante_utc,operacao_id FROM limite_recurso WHERE recurso_id=?")) {
            q.setLong(1, recursoId);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(limite(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<DistribuicaoRecurso> consultarSolicitacaoPorOperacao(String operacaoId) {
        String op = LimiteRecurso.normalizarOperacao(operacaoId);
        try (var c = banco.abrir()) {
            Evento evento = eventoPorId(c, op, false);
            if (evento == null) return Optional.empty();
            if (!evento.acao.equals("SOLICITACAO")) throw conflitoOperacao();
            return Optional.ofNullable(distribuicao(c, evento.distribuicaoId, false));
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<DistribuicaoRecurso> consultarDistribuicao(long distribuicaoId) {
        try (var c = banco.abrir()) {
            return Optional.ofNullable(distribuicao(c, distribuicaoId, false));
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public LimiteRecurso definirLimite(LimiteRecurso limite) {
        Objects.requireNonNull(limite);
        Evento esperado = Evento.limite(limite);
        try {
            return transacao(c -> {
                Evento anterior = eventoPorId(c, limite.operacaoId(), false);
                if (anterior != null) {
                    exigirMesmoEvento(anterior, esperado);
                    return new LimiteRecurso(limite.recursoId(), limite.quantidadeMaxima(),
                            limite.usuarioAutorId(), anterior.instanteUtc, limite.operacaoId());
                }
                bloquearRecursoAtivo(c, limite.recursoId());
                String sql = "INSERT INTO limite_recurso(recurso_id,quantidade_maxima,usuario_autor_id,instante_utc,operacao_id) " +
                        "VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE quantidade_maxima=VALUES(quantidade_maxima)," +
                        "usuario_autor_id=VALUES(usuario_autor_id),instante_utc=VALUES(instante_utc),operacao_id=VALUES(operacao_id)";
                try (var q = c.prepareStatement(sql)) {
                    q.setLong(1, limite.recursoId()); q.setInt(2, limite.quantidadeMaxima());
                    q.setLong(3, limite.usuarioAutorId()); q.setTimestamp(4, Timestamp.from(limite.instanteUtc()));
                    q.setString(5, limite.operacaoId()); q.executeUpdate();
                }
                inserirEvento(c, esperado);
                return limite;
            });
        } catch (RuntimeException erro) {
            if (violacaoUnica(erro)) return resolverLimiteConcorrente(esperado, erro);
            throw erro;
        }
    }

    @Override
    public DistribuicaoRecurso solicitar(NovaDistribuicaoRecurso solicitacao) {
        Objects.requireNonNull(solicitacao);
        Evento esperado = Evento.solicitacao(solicitacao);
        try {
            return transacao(c -> {
                Evento anterior = eventoPorId(c, solicitacao.operacaoSolicitacaoId(), false);
                if (anterior != null) return resolverSolicitacaoExistente(c, anterior, esperado);

                bloquearRecursoAtivo(c, solicitacao.recursoId());
                bloquearCentrosAtivos(c, solicitacao.centroOrigemId(), solicitacao.centroDestinoId());
                int limite = bloquearLimite(c, solicitacao.recursoId());
                if (solicitacao.quantidade() > limite) {
                    throw new IllegalArgumentException("Quantidade excede o limite configurado para o recurso.");
                }

                String sql = "INSERT INTO distribuicao_recurso(recurso_id,centro_origem_id,centro_destino_id,quantidade," +
                        "estado,solicitante_id,instante_solicitacao_utc,operacao_solicitacao_id) " +
                        "VALUES(?,?,?,?,'SOLICITADA',?,?,?)";
                long id;
                try (var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    q.setLong(1, solicitacao.recursoId()); q.setLong(2, solicitacao.centroOrigemId());
                    q.setLong(3, solicitacao.centroDestinoId()); q.setInt(4, solicitacao.quantidade());
                    q.setLong(5, solicitacao.solicitanteId()); q.setTimestamp(6, Timestamp.from(solicitacao.instanteSolicitacaoUtc()));
                    q.setString(7, solicitacao.operacaoSolicitacaoId()); q.executeUpdate();
                    try (var keys = q.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID da distribuição ausente.");
                        id = keys.getLong(1);
                    }
                }
                Evento evento = esperado.comDistribuicao(id);
                inserirEvento(c, evento);
                return solicitacao.comoDistribuicao(id);
            });
        } catch (RuntimeException erro) {
            if (violacaoUnica(erro)) return resolverSolicitacaoConcorrente(esperado, erro);
            throw erro;
        }
    }

    @Override
    public DistribuicaoRecurso decidir(long distribuicaoId, EstadoDistribuicaoRecurso decisao,
                                       long decisorId, Instant instanteUtc, String justificativa, String operacaoId) {
        if (decisao != EstadoDistribuicaoRecurso.APROVADA && decisao != EstadoDistribuicaoRecurso.RECUSADA) {
            throw new IllegalArgumentException("Decisão deve aprovar ou recusar.");
        }
        String op = LimiteRecurso.normalizarOperacao(operacaoId);
        Instant instante = normalizarInstante(instanteUtc);
        String motivo = justificativa == null ? "" : justificativa.trim();
        Evento[] esperado = new Evento[1];
        try {
            return transacao(c -> {
                DistribuicaoRecurso atual = exigirDistribuicao(c, distribuicaoId, true);
                if (op.equals(atual.operacaoDecisaoId())) {
                    if (atual.decisorId() != decisorId || atual.resultadoDecisao() != decisao
                            || !atual.justificativaDecisao().equals(motivo)) throw conflitoOperacao();
                    return atual;
                }
                Evento existente = eventoPorId(c, op, false);
                if (existente != null) {
                    esperado[0] = Evento.decisao(distribuicaoId, decisao, decisorId, motivo, op, instante);
                    exigirMesmoEvento(existente, esperado[0]);
                    return exigirDistribuicao(c, distribuicaoId, false);
                }
                DistribuicaoRecurso proxima = decisao == EstadoDistribuicaoRecurso.APROVADA
                        ? atual.aprovar(decisorId, instante, motivo, op)
                        : atual.recusar(decisorId, instante, motivo, op);
                atualizarDecisao(c, proxima);
                esperado[0] = Evento.decisao(distribuicaoId, decisao, decisorId, motivo, op, instante);
                inserirEvento(c, esperado[0]);
                return proxima;
            });
        } catch (RuntimeException erro) {
            if (violacaoUnica(erro) && esperado[0] != null) return resolverDecisaoConcorrente(distribuicaoId, esperado[0], erro);
            throw erro;
        }
    }

    @Override
    public DistribuicaoRecurso executar(long distribuicaoId, long executorId, Instant instanteUtc, String operacaoId) {
        String op = LimiteRecurso.normalizarOperacao(operacaoId);
        Instant instante = normalizarInstante(instanteUtc);
        Evento[] esperado = new Evento[1];
        try {
            return transacao(c -> {
                DistribuicaoRecurso atual = exigirDistribuicao(c, distribuicaoId, true);
                if (op.equals(atual.operacaoExecucaoId())) {
                    if (!Objects.equals(atual.executorId(), executorId)) throw conflitoOperacao();
                    return atual;
                }
                Evento existente = eventoPorId(c, op, false);
                if (existente != null) {
                    esperado[0] = Evento.execucao(distribuicaoId, executorId, op, instante);
                    exigirMesmoEvento(existente, esperado[0]);
                    return exigirDistribuicao(c, distribuicaoId, false);
                }
                DistribuicaoRecurso proxima = atual.executar(executorId, instante, op);
                try (var q = c.prepareStatement("UPDATE distribuicao_recurso SET estado='EXECUTADA',executor_id=?," +
                        "instante_execucao_utc=?,operacao_execucao_id=? WHERE id=? AND estado='APROVADA'")) {
                    q.setLong(1, executorId); q.setTimestamp(2, Timestamp.from(instante));
                    q.setString(3, op); q.setLong(4, distribuicaoId);
                    if (q.executeUpdate() != 1) throw new IllegalStateException("Distribuição não está aprovada para execução.");
                }
                esperado[0] = Evento.execucao(distribuicaoId, executorId, op, instante);
                inserirEvento(c, esperado[0]);
                return proxima;
            });
        } catch (RuntimeException erro) {
            if (violacaoUnica(erro) && esperado[0] != null) return resolverExecucaoConcorrente(distribuicaoId, esperado[0], erro);
            throw erro;
        }
    }

    private LimiteRecurso resolverLimiteConcorrente(Evento esperado, RuntimeException erro) {
        Evento existente = consultarEventoSeguro(esperado.operacaoId);
        if (existente == null) throw conflitoUnicidade(erro);
        exigirMesmoEvento(existente, esperado);
        return new LimiteRecurso(esperado.recursoId, esperado.quantidadeMaxima, esperado.usuarioId,
                existente.instanteUtc, esperado.operacaoId);
    }

    private DistribuicaoRecurso resolverSolicitacaoConcorrente(Evento esperado, RuntimeException erro) {
        Evento existente = consultarEventoConcorrente(esperado.operacaoId, erro);
        try (var c = banco.abrir()) { return resolverSolicitacaoExistente(c, existente, esperado); }
        catch (SQLException e) { throw falha(e); }
    }

    private DistribuicaoRecurso resolverDecisaoConcorrente(long id, Evento esperado, RuntimeException erro) {
        Evento existente = consultarEventoConcorrente(esperado.operacaoId, erro);
        exigirMesmoEvento(existente, esperado);
        if (!Objects.equals(existente.distribuicaoId, id)) throw conflitoOperacao();
        return consultarDistribuicao(id).orElseThrow(() -> conflitoUnicidade(erro));
    }

    private DistribuicaoRecurso resolverExecucaoConcorrente(long id, Evento esperado, RuntimeException erro) {
        Evento existente = consultarEventoConcorrente(esperado.operacaoId, erro);
        exigirMesmoEvento(existente, esperado);
        if (!Objects.equals(existente.distribuicaoId, id)) throw conflitoOperacao();
        return consultarDistribuicao(id).orElseThrow(() -> conflitoUnicidade(erro));
    }

    private Evento consultarEventoConcorrente(String op, RuntimeException erroOriginal) {
        for (int tentativa = 1; tentativa <= TENTATIVAS_RECUPERACAO_IDEMPOTENCIA; tentativa++) {
            Evento evento = consultarEventoSeguro(op);
            if (evento != null) return evento;
            if (tentativa < TENTATIVAS_RECUPERACAO_IDEMPOTENCIA) aguardarRecuperacao(erroOriginal);
        }
        throw erroOriginal;
    }

    private static void aguardarRecuperacao(RuntimeException erroOriginal) {
        try {
            Thread.sleep(INTERVALO_RECUPERACAO_IDEMPOTENCIA_MS);
        } catch (InterruptedException interrompido) {
            Thread.currentThread().interrupt();
            erroOriginal.addSuppressed(interrompido);
            throw erroOriginal;
        }
    }

    private Evento consultarEventoSeguro(String op) {
        try (var c = banco.abrir()) { return eventoPorId(c, op, false); }
        catch (SQLException e) { throw falha(e); }
    }

    private static DistribuicaoRecurso resolverSolicitacaoExistente(Connection c, Evento anterior,
                                                                     Evento esperada) throws SQLException {
        exigirMesmoEvento(anterior, esperada);
        if (anterior.distribuicaoId == null) throw conflitoOperacao();
        return exigirDistribuicao(c, anterior.distribuicaoId, false);
    }

    private static void exigirMesmoEvento(Evento existente, Evento esperado) {
        if (!existente.mesmoComando(esperado)) throw conflitoOperacao();
    }

    private static void bloquearRecursoAtivo(Connection c, long recursoId) throws SQLException {
        try (var q = c.prepareStatement("SELECT ativo FROM recurso WHERE id=? FOR UPDATE")) {
            q.setLong(1, recursoId);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Recurso não encontrado.");
                if (!r.getBoolean(1)) throw new IllegalArgumentException("Recurso inativo.");
            }
        }
    }

    private static void bloquearCentrosAtivos(Connection c, long origem, long destino) throws SQLException {
        long primeiro = Math.min(origem, destino), segundo = Math.max(origem, destino);
        try (var q = c.prepareStatement("SELECT id,ativo FROM centro_custo WHERE id IN (?,?) ORDER BY id FOR UPDATE")) {
            q.setLong(1, primeiro); q.setLong(2, segundo);
            try (var r = q.executeQuery()) {
                int encontrados = 0;
                while (r.next()) {
                    encontrados++;
                    if (!r.getBoolean("ativo")) throw new IllegalArgumentException("Centro de custo inativo.");
                }
                if (encontrados != 2) throw new IllegalArgumentException("Centro de custo não encontrado.");
            }
        }
    }

    private static int bloquearLimite(Connection c, long recursoId) throws SQLException {
        try (var q = c.prepareStatement("SELECT quantidade_maxima FROM limite_recurso WHERE recurso_id=? FOR UPDATE")) {
            q.setLong(1, recursoId);
            try (var r = q.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Limite do recurso não configurado.");
                return r.getInt(1);
            }
        }
    }

    private static void atualizarDecisao(Connection c, DistribuicaoRecurso distribuicao) throws SQLException {
        String sql = "UPDATE distribuicao_recurso SET estado=?,decisor_id=?,instante_decisao_utc=?," +
                "resultado_decisao=?,justificativa_decisao=?,operacao_decisao_id=? WHERE id=? AND estado='SOLICITADA'";
        try (var q = c.prepareStatement(sql)) {
            q.setString(1, distribuicao.estado().name()); q.setLong(2, distribuicao.decisorId());
            q.setTimestamp(3, Timestamp.from(distribuicao.instanteDecisaoUtc()));
            q.setString(4, distribuicao.resultadoDecisao().name()); q.setString(5, distribuicao.justificativaDecisao());
            q.setString(6, distribuicao.operacaoDecisaoId()); q.setLong(7, distribuicao.id());
            if (q.executeUpdate() != 1) throw new IllegalStateException("Distribuição já recebeu decisão.");
        }
    }

    private static void inserirEvento(Connection c, Evento e) throws SQLException {
        String sql = "INSERT INTO operacao_distribuicao(operacao_id,acao,recurso_id,distribuicao_id," +
                "centro_origem_id,centro_destino_id,quantidade,quantidade_maxima,usuario_id,resultado,justificativa,instante_utc) " +
                "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)";
        try (var q = c.prepareStatement(sql)) {
            q.setString(1, e.operacaoId); q.setString(2, e.acao);
            setLong(q, 3, e.recursoId); setLong(q, 4, e.distribuicaoId);
            setLong(q, 5, e.centroOrigemId); setLong(q, 6, e.centroDestinoId);
            setInteger(q, 7, e.quantidade); setInteger(q, 8, e.quantidadeMaxima);
            q.setLong(9, e.usuarioId); setString(q, 10, e.resultado);
            q.setString(11, e.justificativa); q.setTimestamp(12, Timestamp.from(e.instanteUtc));
            q.executeUpdate();
        }
    }

    private static void setLong(java.sql.PreparedStatement q, int indice, Long valor) throws SQLException {
        if (valor == null) q.setNull(indice, java.sql.Types.BIGINT); else q.setLong(indice, valor);
    }
    private static void setInteger(java.sql.PreparedStatement q, int indice, Integer valor) throws SQLException {
        if (valor == null) q.setNull(indice, java.sql.Types.INTEGER); else q.setInt(indice, valor);
    }
    private static void setString(java.sql.PreparedStatement q, int indice, String valor) throws SQLException {
        if (valor == null) q.setNull(indice, java.sql.Types.VARCHAR); else q.setString(indice, valor);
    }

    private static Evento eventoPorId(Connection c, String op, boolean bloquear) throws SQLException {
        String sql = "SELECT operacao_id,acao,recurso_id,distribuicao_id,centro_origem_id,centro_destino_id," +
                "quantidade,quantidade_maxima,usuario_id,resultado,justificativa,instante_utc " +
                "FROM operacao_distribuicao WHERE operacao_id=?" + (bloquear ? " FOR UPDATE" : "");
        try (var q = c.prepareStatement(sql)) {
            q.setString(1, op);
            try (var r = q.executeQuery()) { return r.next() ? evento(r) : null; }
        }
    }

    private static Evento evento(ResultSet r) throws SQLException {
        return new Evento(r.getString("operacao_id"), r.getString("acao"), getLong(r, "recurso_id"),
                getLong(r, "distribuicao_id"), getLong(r, "centro_origem_id"), getLong(r, "centro_destino_id"),
                getInteger(r, "quantidade"), getInteger(r, "quantidade_maxima"), r.getLong("usuario_id"),
                r.getString("resultado"), r.getString("justificativa"), r.getTimestamp("instante_utc").toInstant());
    }

    private static Long getLong(ResultSet r, String coluna) throws SQLException {
        long valor = r.getLong(coluna); return r.wasNull() ? null : valor;
    }
    private static Integer getInteger(ResultSet r, String coluna) throws SQLException {
        int valor = r.getInt(coluna); return r.wasNull() ? null : valor;
    }

    private static LimiteRecurso limite(ResultSet r) throws SQLException {
        return new LimiteRecurso(r.getLong("recurso_id"), r.getInt("quantidade_maxima"),
                r.getLong("usuario_autor_id"), r.getTimestamp("instante_utc").toInstant(), r.getString("operacao_id"));
    }

    private static DistribuicaoRecurso exigirDistribuicao(Connection c, long id, boolean bloquear) throws SQLException {
        DistribuicaoRecurso resultado = distribuicao(c, id, bloquear);
        if (resultado == null) throw new IllegalArgumentException("Distribuição não encontrada.");
        return resultado;
    }

    private static DistribuicaoRecurso distribuicao(Connection c, long id, boolean bloquear) throws SQLException {
        String sql = "SELECT " + COLUNAS_DISTRIBUICAO + " FROM distribuicao_recurso WHERE id=?" +
                (bloquear ? " FOR UPDATE" : "");
        try (var q = c.prepareStatement(sql)) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) { return r.next() ? distribuicao(r) : null; }
        }
    }

    private static DistribuicaoRecurso distribuicao(ResultSet r) throws SQLException {
        String resultado = r.getString("resultado_decisao");
        return new DistribuicaoRecurso(r.getLong("id"), r.getLong("recurso_id"),
                r.getLong("centro_origem_id"), r.getLong("centro_destino_id"), r.getInt("quantidade"),
                EstadoDistribuicaoRecurso.valueOf(r.getString("estado")), r.getLong("solicitante_id"),
                r.getTimestamp("instante_solicitacao_utc").toInstant(), r.getString("operacao_solicitacao_id"),
                getLong(r, "decisor_id"), instante(r, "instante_decisao_utc"),
                resultado == null ? null : EstadoDistribuicaoRecurso.valueOf(resultado),
                r.getString("justificativa_decisao"), r.getString("operacao_decisao_id"),
                getLong(r, "executor_id"), instante(r, "instante_execucao_utc"), r.getString("operacao_execucao_id"));
    }

    private static Instant instante(ResultSet r, String coluna) throws SQLException {
        Timestamp timestamp = r.getTimestamp(coluna);
        return timestamp == null ? null : timestamp.toInstant();
    }

    private <T> T transacao(Trabalho<T> trabalho) {
        try (var c = banco.abrir()) {
            c.setAutoCommit(false);
            try {
                T resultado = trabalho.executar(c);
                c.commit();
                return resultado;
            } catch (SQLException | RuntimeException erro) {
                try { c.rollback(); } catch (SQLException rollback) { erro.addSuppressed(rollback); }
                if (erro instanceof RuntimeException runtime) throw runtime;
                throw falha((SQLException) erro);
            }
        } catch (SQLException e) { throw falha(e); }
    }

    private static Instant normalizarInstante(Instant instante) {
        if (instante == null) throw new IllegalArgumentException("Instante UTC obrigatório.");
        return instante.truncatedTo(ChronoUnit.MICROS);
    }

    private static boolean violacaoUnica(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof SQLException sql && sql.getErrorCode() == 1062) return true;
        }
        return false;
    }

    private static RuntimeException conflitoUnicidade(RuntimeException causa) {
        return new IllegalStateException("Operação de distribuição conflitante.", causa);
    }

    private static IllegalStateException conflitoOperacao() {
        return new IllegalStateException("Identificador de operação reutilizado com dados diferentes.");
    }

    private static RuntimeException falha(SQLException e) {
        if (e.getErrorCode() == 1062) return new IllegalStateException("Código ou identificador de operação já utilizado.", e);
        if (e.getErrorCode() == 1452) return new IllegalArgumentException("Recurso ou centro de custo não encontrado.", e);
        return new IllegalStateException("Falha na persistência de distribuição de recursos.", e);
    }

    @FunctionalInterface private interface Trabalho<T> { T executar(Connection c) throws SQLException; }

    private record Evento(String operacaoId, String acao, Long recursoId, Long distribuicaoId,
                          Long centroOrigemId, Long centroDestinoId, Integer quantidade,
                          Integer quantidadeMaxima, long usuarioId, String resultado,
                          String justificativa, Instant instanteUtc) {
        private static Evento limite(LimiteRecurso l) {
            return new Evento(l.operacaoId(), "LIMITE", l.recursoId(), null, null, null,
                    null, l.quantidadeMaxima(), l.usuarioAutorId(), null, "", l.instanteUtc());
        }
        private static Evento solicitacao(NovaDistribuicaoRecurso s) {
            return new Evento(s.operacaoSolicitacaoId(), "SOLICITACAO", s.recursoId(), null,
                    s.centroOrigemId(), s.centroDestinoId(), s.quantidade(), null,
                    s.solicitanteId(), null, "", s.instanteSolicitacaoUtc());
        }
        private Evento comDistribuicao(long id) {
            return new Evento(operacaoId, acao, recursoId, id, centroOrigemId, centroDestinoId,
                    quantidade, quantidadeMaxima, usuarioId, resultado, justificativa, instanteUtc);
        }
        private static Evento decisao(long id, EstadoDistribuicaoRecurso decisao, long ator,
                                      String justificativa, String op, Instant instante) {
            return new Evento(op, decisao == EstadoDistribuicaoRecurso.APROVADA ? "APROVACAO" : "RECUSA",
                    null, id, null, null, null, null, ator, decisao.name(), justificativa, instante);
        }
        private static Evento execucao(long id, long ator, String op, Instant instante) {
            return new Evento(op, "EXECUCAO", null, id, null, null, null, null, ator, null, "", instante);
        }
        private boolean mesmoComando(Evento outro) {
            return operacaoId.equals(outro.operacaoId) && acao.equals(outro.acao)
                    && Objects.equals(recursoId, outro.recursoId)
                    && (Objects.equals(distribuicaoId, outro.distribuicaoId)
                        || ("SOLICITACAO".equals(acao) && (distribuicaoId == null || outro.distribuicaoId == null)))
                    && Objects.equals(centroOrigemId, outro.centroOrigemId)
                    && Objects.equals(centroDestinoId, outro.centroDestinoId)
                    && Objects.equals(quantidade, outro.quantidade)
                    && Objects.equals(quantidadeMaxima, outro.quantidadeMaxima)
                    && usuarioId == outro.usuarioId && Objects.equals(resultado, outro.resultado)
                    && Objects.equals(justificativa, outro.justificativa);
        }
    }
}
