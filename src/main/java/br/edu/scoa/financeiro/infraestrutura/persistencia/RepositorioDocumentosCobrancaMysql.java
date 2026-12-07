package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioDocumentosCobranca;
import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.NaturezaDocumento;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public final class RepositorioDocumentosCobrancaMysql implements RepositorioDocumentosCobranca {
    private final DataSource fonte;

    public RepositorioDocumentosCobrancaMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento) {
        if (usuarioId <= 0 || documento == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String inserir = "INSERT INTO documento_cobranca(cobranca_id, codigo_barras, data_emissao, data_vencimento, valor, natureza) VALUES (?, ?, ?, ?, ?, ?)";
        try (var conexao = fonte.getConnection()) {
            conexao.setAutoCommit(false);
            try {
                var existente = buscarPorCodigo(conexao, documento.codigoBarras());
                if (existente.isPresent()) {
                    if (!iguais(existente.get(), documento)) {
                        throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
                    }
                    conexao.commit();
                    return existente.get();
                }
                long id;
                try (var comando = conexao.prepareStatement(inserir, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                    comando.setLong(1, documento.cobrancaId());
                    comando.setString(2, documento.codigoBarras());
                    comando.setDate(3, java.sql.Date.valueOf(documento.emissao()));
                    comando.setDate(4, java.sql.Date.valueOf(documento.vencimento()));
                    comando.setBigDecimal(5, documento.valor());
                    comando.setString(6, documento.natureza().name());
                    comando.executeUpdate();
                    try (var chaves = comando.getGeneratedKeys()) {
                        if (!chaves.next()) throw new SQLException("banco nao retornou o ID do documento");
                        id = chaves.getLong(1);
                    }
                }
                registrarAuditoria(conexao, usuarioId, id);
                conexao.commit();
                return new DocumentoCobranca(id, documento.cobrancaId(), documento.codigoBarras(),
                        documento.emissao(), documento.vencimento(), documento.valor(), documento.natureza());
            } catch (SQLException | RuntimeException erro) {
                try {
                    conexao.rollback();
                } catch (SQLException falhaRollback) {
                    erro.addSuppressed(falhaRollback);
                }
                throw erro;
            }
        } catch (SQLException erro) {
            if ("23000".equals(erro.getSQLState()) || "40001".equals(erro.getSQLState())) {
                var existente = consultarPorCodigo(documento.codigoBarras());
                if (existente.isPresent()) {
                    if (iguais(existente.get(), documento)) return existente.get();
                    throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
                }
                if ("23000".equals(erro.getSQLState())) {
                    throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO);
                }
            }
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel salvar o documento de cobranca");
        }
    }

    @Override
    public List<DocumentoCobranca> listarPorCobranca(long cobrancaId) {
        if (cobrancaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, cobranca_id, codigo_barras, data_emissao, data_vencimento, valor, natureza FROM documento_cobranca WHERE cobranca_id = ? ORDER BY data_emissao, id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, cobrancaId);
            try (var resultado = comando.executeQuery()) {
                var documentos = new ArrayList<DocumentoCobranca>();
                while (resultado.next()) {
                    documentos.add(mapear(resultado));
                }
                return List.copyOf(documentos);
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar os documentos da cobranca");
        }
    }

    private Optional<DocumentoCobranca> buscarPorCodigo(java.sql.Connection conexao, String codigo)
            throws SQLException {
        String sql = "SELECT id, cobranca_id, codigo_barras, data_emissao, data_vencimento, valor, natureza FROM documento_cobranca WHERE codigo_barras = ? FOR UPDATE";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, codigo);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    private Optional<DocumentoCobranca> consultarPorCodigo(String codigo) {
        String sql = "SELECT id, cobranca_id, codigo_barras, data_emissao, data_vencimento, valor, natureza FROM documento_cobranca WHERE codigo_barras = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, codigo);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "nao foi possivel consultar o documento existente");
        }
    }

    private DocumentoCobranca mapear(java.sql.ResultSet resultado) throws SQLException {
        try {
            return new DocumentoCobranca(resultado.getLong("id"), resultado.getLong("cobranca_id"),
                    resultado.getString("codigo_barras"), resultado.getDate("data_emissao").toLocalDate(),
                    resultado.getDate("data_vencimento").toLocalDate(), resultado.getBigDecimal("valor"),
                    NaturezaDocumento.valueOf(resultado.getString("natureza")));
        } catch (FalhaFinanceiro | IllegalArgumentException erro) {
            throw new SQLException("documento de cobranca persistido invalido", erro);
        }
    }

    private void registrarAuditoria(java.sql.Connection conexao, long usuarioId, long documentoId)
            throws SQLException {
        String sql = "INSERT INTO financeiro_auditoria(usuario_id, operacao, entidade, entidade_id) VALUES (?, 'EMISSAO', 'DOCUMENTO_COBRANCA', ?)";
        try (var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, usuarioId);
            comando.setLong(2, documentoId);
            comando.executeUpdate();
        }
    }

    private boolean iguais(DocumentoCobranca atual, DocumentoCobranca novo) {
        return atual.cobrancaId() == novo.cobrancaId()
                && atual.codigoBarras().equals(novo.codigoBarras())
                && atual.emissao().equals(novo.emissao())
                && atual.vencimento().equals(novo.vencimento())
                && atual.valor().compareTo(novo.valor()) == 0
                && atual.natureza() == novo.natureza();
    }
}
