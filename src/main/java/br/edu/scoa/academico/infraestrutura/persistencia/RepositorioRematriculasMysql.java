package br.edu.scoa.academico.infraestrutura.persistencia;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import br.edu.scoa.academico.aplicacao.rematriculas.GestaoRematricula;
import br.edu.scoa.academico.aplicacao.rematriculas.GestaoRematricula.Confirmacao;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

public final class RepositorioRematriculasMysql implements GestaoRematricula.Repositorio {
    private static final String CONSULTA = """
            SELECT matricula_id, periodo_id, operacao_id, autor_id, confirmada_em FROM rematricula
            """;
    private final ConfiguracaoBanco banco;

    public RepositorioRematriculasMysql(ConfiguracaoBanco banco) {
        this.banco = banco;
    }

    @Override public Optional<Confirmacao> consultar(long matriculaId, long periodoId) {
        return consultar("WHERE matricula_id = ? AND periodo_id = ?", matriculaId, periodoId);
    }

    @Override public Optional<Confirmacao> porOperacao(UUID operacao) {
        return consultar("WHERE operacao_id = ?", operacao.toString());
    }

    private Optional<Confirmacao> consultar(String filtro, Object... parametros) {
        try (var conexao = banco.abrir(); var consulta = conexao.prepareStatement(CONSULTA + filtro)) {
            for (int i = 0; i < parametros.length; i++) consulta.setObject(i + 1, parametros[i]);
            try (var linhas = consulta.executeQuery()) {
                if (!linhas.next()) return Optional.empty();
                return Optional.of(new Confirmacao(linhas.getLong(1), linhas.getLong(2),
                        UUID.fromString(linhas.getString(3)), linhas.getLong(4), linhas.getTimestamp(5).toInstant()));
            }
        } catch (SQLException erro) {
            throw new PersistenciaAcademicaException(erro);
        }
    }

    @Override public Confirmacao registrar(Confirmacao confirmacao) {
        var sql = """
                INSERT INTO rematricula (matricula_id, periodo_id, operacao_id, autor_id, confirmada_em)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (var conexao = banco.abrir(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, confirmacao.matriculaId());
            comando.setLong(2, confirmacao.periodoId());
            comando.setString(3, confirmacao.operacao().toString());
            comando.setLong(4, confirmacao.autorId());
            comando.setTimestamp(5, Timestamp.from(confirmacao.instante()));
            comando.executeUpdate();
            return confirmacao;
        } catch (SQLIntegrityConstraintViolationException erro) {
            if (erro.getErrorCode() != 1062) throw new PersistenciaAcademicaException(erro);
            return porOperacao(confirmacao.operacao())
                    .map(existente -> GestaoRematricula.verificarRepeticao(existente,
                            confirmacao.matriculaId(), confirmacao.periodoId()))
                    .or(() -> consultar(confirmacao.matriculaId(), confirmacao.periodoId()))
                    .orElseThrow(() -> new PersistenciaAcademicaException(erro));
        } catch (SQLException erro) {
            throw new PersistenciaAcademicaException(erro);
        }
    }
}