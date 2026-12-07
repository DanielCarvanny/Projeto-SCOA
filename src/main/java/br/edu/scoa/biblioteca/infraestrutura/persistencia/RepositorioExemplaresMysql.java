package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;
public final class RepositorioExemplaresMysql implements RepositorioExemplares {
    private final DataSource fonte;
    public RepositorioExemplaresMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Exemplar cadastrar(String numeroTombo, long obraId) {
        String sql = "INSERT INTO exemplar(numero_tombo, disponivel, obra_id) VALUES (?, TRUE, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setString(1, numeroTombo);
            comando.setLong(2, obraId);
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id do exemplar");
                return new Exemplar(chaves.getLong(1), numeroTombo, true, obraId);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel cadastrar o exemplar", erro);
        }
    }
    public Optional<Exemplar> consultar(long exemplarId) {
        String sql = "SELECT id, numero_tombo, disponivel, obra_id FROM exemplar WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, exemplarId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar o exemplar", erro);
        }
    }
    public Optional<Exemplar> consultarPorTombo(String numeroTombo) {
        String sql = "SELECT id, numero_tombo, disponivel, obra_id FROM exemplar WHERE numero_tombo = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, numeroTombo);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar o exemplar", erro);
        }
    }
    public List<Exemplar> listar() {
        String sql = "SELECT id, numero_tombo, disponivel, obra_id FROM exemplar ORDER BY id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql); var resultado = comando.executeQuery()) {
            var exemplares = new ArrayList<Exemplar>();
            while (resultado.next()) exemplares.add(mapear(resultado));
            return exemplares;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar os exemplares", erro);
        }
    }
    public Exemplar atualizar(Exemplar exemplar) {
        String sql = "UPDATE exemplar SET numero_tombo = ?, disponivel = ?, obra_id = ? WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setString(1, exemplar.numeroTombo());
            comando.setBoolean(2, exemplar.disponivel());
            comando.setLong(3, exemplar.obraId());
            comando.setLong(4, exemplar.id());
            if (comando.executeUpdate() != 1) throw new SQLException("exemplar nao atualizado");
            return exemplar;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel atualizar o exemplar", erro);
        }
    }
    private Exemplar mapear(ResultSet resultado) throws SQLException {
        return new Exemplar(resultado.getLong("id"), resultado.getString("numero_tombo"), resultado.getBoolean("disponivel"), resultado.getLong("obra_id"));
    }
}
