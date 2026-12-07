package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancas;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancaPorId;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioMensalidades;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public final class RepositorioCobrancasMysql implements RepositorioCobrancas, RepositorioMensalidades,
        RepositorioCobrancaPorId {
    private final DataSource fonte;

    public RepositorioCobrancasMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public List<Cobranca> listarPorPessoa(long pessoaId) {
        if (pessoaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE pessoa_id = ? ORDER BY data_vencimento, id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, pessoaId);
            try (var resultado = comando.executeQuery()) {
                var cobrancas = new ArrayList<Cobranca>();
                while (resultado.next()) {
                    cobrancas.add(mapear(resultado));
                }
                return List.copyOf(cobrancas);
            }
        } catch (SQLException e) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL, "consulta de cobrancas indisponivel");
        }
    }

    @Override
    public Optional<Cobranca> consultar(long cobrancaId) {
        if (cobrancaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "consulta de cobranca indisponivel");
        }
    }

    @Override
    public Cobranca salvar(long usuarioId, Cobranca cobranca) {
        if (usuarioId <= 0 || cobranca == null || cobranca.origem() != OrigemCobranca.MENSALIDADE
                || cobranca.contratoId() == null || cobranca.contratoId() <= 0 || cobranca.multaId() != null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String consultar = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE contrato_id = ? AND competencia = ? AND origem = 'MENSALIDADE' FOR UPDATE";
        String inserir = "INSERT INTO cobranca(pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa) VALUES (?, ?, NULL, 'MENSALIDADE', ?, ?, ?, ?, ?, ?, ?, ?)";
        String auditoria = "INSERT INTO financeiro_auditoria(usuario_id, operacao, entidade, entidade_id) VALUES (?, 'CADASTRO', 'COBRANCA', ?)";
        try (var conexao = fonte.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                var existente = buscar(conexao, consultar, cobranca.contratoId(), cobranca.competencia());
                if (existente.isPresent()) {
                    if (!iguais(existente.get(), cobranca)) {
                        throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
                    }
                    conexao.commit();
                    return existente.get();
                }
                long id;
                try (var comando = conexao.prepareStatement(inserir, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    preencher(comando, cobranca);
                    comando.executeUpdate();
                    try (var chaves = comando.getGeneratedKeys()) {
                        if (!chaves.next()) throw new SQLException("Banco não retornou o ID da cobrança.");
                        id = chaves.getLong(1);
                    }
                }
                try (var comando = conexao.prepareStatement(auditoria)) {
                    comando.setLong(1, usuarioId);
                    comando.setLong(2, id);
                    comando.executeUpdate();
                }
                conexao.commit();
                return identificada(cobranca, id);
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
                var existente = consultarExistente(cobranca);
                if (existente.isPresent() && iguais(existente.get(), cobranca)) {
                    return existente.get();
                }
                throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
            }
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel salvar a cobranca");
        }
    }

    private void preencher(java.sql.PreparedStatement comando, Cobranca cobranca) throws SQLException {
        comando.setLong(1, cobranca.pessoaId());
        comando.setLong(2, cobranca.contratoId());
        comando.setString(3, cobranca.competencia());
        comando.setDate(4, java.sql.Date.valueOf(cobranca.vencimento()));
        comando.setBigDecimal(5, cobranca.valorBruto());
        comando.setBigDecimal(6, cobranca.valorLiquido());
        comando.setBigDecimal(7, cobranca.saldo());
        comando.setString(8, cobranca.situacao().name());
        if (cobranca.cargaHoraria() == null) comando.setNull(9, Types.INTEGER);
        else comando.setInt(9, cobranca.cargaHoraria());
        if (cobranca.tarifa() == null) comando.setNull(10, Types.DECIMAL);
        else comando.setBigDecimal(10, cobranca.tarifa());
    }

    private Optional<Cobranca> buscar(java.sql.Connection conexao, String sql, long contratoId, String competencia)
            throws SQLException {
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, contratoId);
            comando.setString(2, competencia);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    private Optional<Cobranca> consultarExistente(Cobranca cobranca) {
        String sql = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE contrato_id = ? AND competencia = ? AND origem = 'MENSALIDADE'";
        try (var conexao = fonte.getConnection()) {
            return buscar(conexao, sql, cobranca.contratoId(), cobranca.competencia());
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar a cobranca existente");
        }
    }

    private boolean iguais(Cobranca atual, Cobranca nova) {
        return atual.pessoaId() == nova.pessoaId()
                && atual.contratoId().equals(nova.contratoId())
                && atual.origem() == nova.origem()
                && atual.competencia().equals(nova.competencia())
                && atual.vencimento().equals(nova.vencimento())
                && atual.valorBruto().compareTo(nova.valorBruto()) == 0
                && atual.valorLiquido().compareTo(nova.valorLiquido()) == 0
                && atual.saldo().compareTo(nova.saldo()) == 0
                && atual.situacao() == nova.situacao()
                && java.util.Objects.equals(atual.cargaHoraria(), nova.cargaHoraria())
                && iguais(atual.tarifa(), nova.tarifa())
                && java.util.Objects.equals(atual.multaId(), nova.multaId());
    }

    private boolean iguais(java.math.BigDecimal atual, java.math.BigDecimal nova) {
        return atual == null ? nova == null : nova != null && atual.compareTo(nova) == 0;
    }

    private Cobranca identificada(Cobranca cobranca, long id) {
        return new Cobranca(id, cobranca.pessoaId(), cobranca.contratoId(), cobranca.origem(), cobranca.competencia(),
                cobranca.vencimento(), cobranca.valorBruto(), cobranca.valorLiquido(), cobranca.saldo(),
                cobranca.situacao(), cobranca.cargaHoraria(), cobranca.tarifa(), cobranca.multaId());
    }

    private Cobranca mapear(ResultSet resultado) throws SQLException {
        long contratoId = resultado.getLong("contrato_id");
        Long contrato = resultado.wasNull() ? null : contratoId;
        long multaId = resultado.getLong("multa_id");
        Long multa = resultado.wasNull() ? null : multaId;
        Integer carga = resultado.getObject("carga_horaria") == null ? null : resultado.getInt("carga_horaria");
        try {
            var origem = OrigemCobranca.valueOf(resultado.getString("origem"));
            var situacao = SituacaoCobranca.valueOf(resultado.getString("situacao"));
            return new Cobranca(resultado.getLong("id"), resultado.getLong("pessoa_id"), contrato, origem,
                    resultado.getString("competencia"), resultado.getDate("data_vencimento").toLocalDate(),
                    resultado.getBigDecimal("valor_bruto"), resultado.getBigDecimal("valor_liquido"),
                    resultado.getBigDecimal("saldo"), situacao, carga,
                    resultado.getBigDecimal("tarifa"), multa);
        } catch (FalhaFinanceiro | IllegalArgumentException e) {
            throw new SQLException("cobranca persistida invalida", e);
        }
    }
}
