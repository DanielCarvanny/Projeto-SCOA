package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Optional;
import javax.sql.DataSource;

public final class RepositorioContratosFinanceirosMysql implements RepositorioContratosFinanceiros {
    private final DataSource fonte;

    public RepositorioContratosFinanceirosMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public Optional<ContratoFinanceiro> consultar(long contratoId) {
        if (contratoId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT c.id, c.pessoa_id, c.aluno_id, c.data_inicio, c.data_fim, c.ativo, m.tipo, m.valor, m.criterio FROM contrato_financeiro c JOIN modalidade_cobranca m ON m.contrato_id = c.id WHERE c.id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, contratoId);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) return Optional.empty();
                long aluno = resultado.getLong("aluno_id");
                Long alunoId = resultado.wasNull() ? null : aluno;
                var tipo = TipoModalidade.valueOf(resultado.getString("tipo"));
                var valor = resultado.getBigDecimal("valor");
                var criterio = resultado.getString("criterio");
                var modalidade = tipo == TipoModalidade.CARGA_HORARIA
                        ? ModalidadeCobranca.cargaHoraria(valor)
                        : ModalidadeCobranca.fixa(valor, criterio);
                var contrato = new ContratoFinanceiro(resultado.getLong("id"), resultado.getLong("pessoa_id"), alunoId,
                        resultado.getDate("data_inicio").toLocalDate(),
                        resultado.getDate("data_fim") == null ? null : resultado.getDate("data_fim").toLocalDate(),
                        resultado.getBoolean("ativo"), modalidade);
                return Optional.of(contrato);
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "não foi possível consultar o contrato financeiro");
        } catch (RuntimeException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "não foi possível consultar o contrato financeiro");
        }
    }

    @Override
    public ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato) {
        if (usuarioId <= 0 || contrato == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String inserirContrato = "INSERT INTO contrato_financeiro(pessoa_id, aluno_id, data_inicio, data_fim, ativo) VALUES (?, ?, ?, ?, ?)";
        String inserirModalidade = "INSERT INTO modalidade_cobranca(contrato_id, tipo, valor, criterio) VALUES (?, ?, ?, ?)";
        String inserirAuditoria = "INSERT INTO financeiro_auditoria(usuario_id, operacao, entidade, entidade_id) VALUES (?, 'CADASTRO', 'CONTRATO_FINANCEIRO', ?)";
        try (var conexao = fonte.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                long id;
                try (var comando = conexao.prepareStatement(inserirContrato, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    comando.setLong(1, contrato.pessoaId());
                    if (contrato.alunoId() == null) comando.setNull(2, Types.INTEGER);
                    else comando.setLong(2, contrato.alunoId());
                    comando.setDate(3, java.sql.Date.valueOf(contrato.inicio()));
                    if (contrato.fim() == null) comando.setNull(4, Types.DATE);
                    else comando.setDate(4, java.sql.Date.valueOf(contrato.fim()));
                    comando.setBoolean(5, contrato.ativo());
                    comando.executeUpdate();
                    try (var chaves = comando.getGeneratedKeys()) {
                        if (!chaves.next()) throw new SQLException("Banco não retornou o ID do contrato.");
                        id = chaves.getLong(1);
                    }
                }
                var modalidade = contrato.modalidade();
                try (var comando = conexao.prepareStatement(inserirModalidade)) {
                    comando.setLong(1, id);
                    comando.setString(2, modalidade.tipo().name());
                    comando.setBigDecimal(3, modalidade.valor());
                    comando.setString(4, modalidade.criterio());
                    comando.executeUpdate();
                }
                try (var comando = conexao.prepareStatement(inserirAuditoria)) {
                    comando.setLong(1, usuarioId);
                    comando.setLong(2, id);
                    comando.executeUpdate();
                }
                conexao.commit();
                return new ContratoFinanceiro(id, contrato.pessoaId(), contrato.alunoId(), contrato.inicio(),
                        contrato.fim(), contrato.ativo(), modalidade);
            } catch (SQLException | RuntimeException erro) {
                try {
                    conexao.rollback();
                } catch (SQLException falhaRollback) {
                    erro.addSuppressed(falhaRollback);
                }
                throw erro;
            }
        } catch (SQLException erro) {
            var codigo = "23000".equals(erro.getSQLState())
                    ? FalhaFinanceiro.Codigo.CONFLITO
                    : FalhaFinanceiro.Codigo.INDISPONIVEL;
            throw new FalhaFinanceiro(codigo, "não foi possível salvar o contrato financeiro");
        }
    }
}
