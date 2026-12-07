package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.beneficios.RepositorioBeneficiosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoBeneficio;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public final class RepositorioBeneficiosFinanceirosMysql implements RepositorioBeneficiosFinanceiros {
    private final DataSource fonte;

    public RepositorioBeneficiosFinanceirosMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public Beneficio salvar(long usuarioId, String operacaoId, Beneficio beneficio) {
        if (usuarioId <= 0 || operacaoId == null || operacaoId.isBlank() || operacaoId.trim().length() > 120
                || beneficio == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String inserir = "INSERT INTO beneficio_financeiro(contrato_id, tipo, descricao, percentual, data_inicio, data_fim, categoria, fonte, taxa_juros, programa, agente, adimplente, operacao_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (var conexao = fonte.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                var existente = buscar(conexao, operacaoId);
                if (existente.isPresent()) {
                    if (!iguais(existente.get(), beneficio)) {
                        throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
                    }
                    conexao.commit();
                    return existente.get();
                }
                long id;
                try (var comando = conexao.prepareStatement(inserir, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    preencher(comando, beneficio, operacaoId.trim());
                    comando.executeUpdate();
                    try (var chaves = comando.getGeneratedKeys()) {
                        if (!chaves.next()) throw new SQLException("banco nao retornou o ID do beneficio");
                        id = chaves.getLong(1);
                    }
                }
                String auditoria = "INSERT INTO financeiro_auditoria(usuario_id, operacao, entidade, entidade_id) VALUES (?, 'CADASTRO', 'BENEFICIO', ?)";
                try (var comando = conexao.prepareStatement(auditoria)) {
                    comando.setLong(1, usuarioId);
                    comando.setLong(2, id);
                    comando.executeUpdate();
                }
                conexao.commit();
                return identificar(beneficio, id);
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
                var existente = consultarPorOperacao(operacaoId);
                if (existente.isPresent() && iguais(existente.get(), beneficio)) return existente.get();
                throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
            }
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel registrar o beneficio financeiro");
        }
    }

    @Override
    public List<Beneficio> consultarPorContrato(long contratoId) {
        if (contratoId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, contrato_id, tipo, descricao, percentual, data_inicio, data_fim, categoria, fonte, taxa_juros, programa, agente, adimplente FROM beneficio_financeiro WHERE contrato_id = ? ORDER BY data_inicio DESC, id DESC";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, contratoId);
            try (var resultado = comando.executeQuery()) {
                var lista = new ArrayList<Beneficio>();
                while (resultado.next()) lista.add(mapear(resultado));
                return List.copyOf(lista);
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar os beneficios financeiros");
        }
    }

    private void preencher(java.sql.PreparedStatement comando, Beneficio beneficio, String operacaoId)
            throws SQLException {
        comando.setLong(1, beneficio.contratoId());
        comando.setString(2, beneficio.tipo().name());
        comando.setString(3, beneficio.descricao());
        comando.setBigDecimal(4, beneficio.percentual());
        comando.setDate(5, java.sql.Date.valueOf(beneficio.inicio()));
        comando.setDate(6, java.sql.Date.valueOf(beneficio.fim()));
        comando.setString(7, beneficio.categoria());
        comando.setString(8, beneficio.fonte());
        if (beneficio.taxaJuros() == null) comando.setNull(9, Types.DECIMAL);
        else comando.setBigDecimal(9, beneficio.taxaJuros());
        comando.setString(10, beneficio.programa());
        comando.setString(11, beneficio.agente());
        comando.setBoolean(12, beneficio.adimplente());
        comando.setString(13, operacaoId);
    }

    private Optional<Beneficio> consultarPorOperacao(String operacaoId) {
        try (var conexao = fonte.getConnection()) {
            return buscar(conexao, operacaoId);
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar o beneficio existente");
        }
    }

    private Optional<Beneficio> buscar(java.sql.Connection conexao, String operacaoId) throws SQLException {
        String sql = "SELECT id, contrato_id, tipo, descricao, percentual, data_inicio, data_fim, categoria, fonte, taxa_juros, programa, agente, adimplente FROM beneficio_financeiro WHERE operacao_id = ?";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, operacaoId.trim());
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    private Beneficio mapear(java.sql.ResultSet resultado) throws SQLException {
        try {
            return new Beneficio(resultado.getLong("id"), resultado.getLong("contrato_id"),
                    TipoBeneficio.valueOf(resultado.getString("tipo")), resultado.getString("descricao"),
                    resultado.getBigDecimal("percentual"), resultado.getDate("data_inicio").toLocalDate(),
                    resultado.getDate("data_fim").toLocalDate(), resultado.getString("categoria"),
                    resultado.getString("fonte"), resultado.getBigDecimal("taxa_juros"),
                    resultado.getString("programa"), resultado.getString("agente"),
                    resultado.getBoolean("adimplente"));
        } catch (FalhaFinanceiro | IllegalArgumentException erro) {
            throw new SQLException("beneficio persistido invalido", erro);
        }
    }

    private boolean iguais(Beneficio atual, Beneficio novo) {
        return atual.contratoId() == novo.contratoId() && atual.tipo() == novo.tipo()
                && atual.descricao().equals(novo.descricao())
                && atual.percentual().compareTo(novo.percentual()) == 0
                && atual.inicio().equals(novo.inicio()) && atual.fim().equals(novo.fim())
                && java.util.Objects.equals(atual.categoria(), novo.categoria())
                && java.util.Objects.equals(atual.fonte(), novo.fonte())
                && iguais(atual.taxaJuros(), novo.taxaJuros())
                && java.util.Objects.equals(atual.programa(), novo.programa())
                && java.util.Objects.equals(atual.agente(), novo.agente())
                && atual.adimplente() == novo.adimplente();
    }

    private boolean iguais(java.math.BigDecimal atual, java.math.BigDecimal novo) {
        return atual == null ? novo == null : novo != null && atual.compareTo(novo) == 0;
    }

    private Beneficio identificar(Beneficio beneficio, long id) {
        return new Beneficio(id, beneficio.contratoId(), beneficio.tipo(), beneficio.descricao(),
                beneficio.percentual(), beneficio.inicio(), beneficio.fim(), beneficio.categoria(),
                beneficio.fonte(), beneficio.taxaJuros(), beneficio.programa(), beneficio.agente(),
                beneficio.adimplente());
    }
}
