package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioAutores;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;
public final class RepositorioAutoresMysql implements RepositorioAutores {
    private final DataSource fonte;
    public RepositorioAutoresMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Autor cadastrar(String nome) {
        String sql = "INSERT INTO autor(nome) VALUES (?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setString(1, nome);
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id do autor");
                return new Autor(chaves.getLong(1), nome);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel cadastrar o autor", erro);
        }
    }
    public Optional<Autor> consultar(long autorId) {
        String sql = "SELECT id, nome FROM autor WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, autorId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar o autor", erro);
        }
    }
    public List<Autor> listar() {
        String sql = "SELECT id, nome FROM autor ORDER BY id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql); var resultado = comando.executeQuery()) {
            var autores = new ArrayList<Autor>();
            while (resultado.next()) autores.add(mapear(resultado));
            return autores;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar os autores", erro);
        }
    }
    public void vincular(long autorId, long obraId) {
        String sql = "INSERT IGNORE INTO autor_obra(autor_id, obra_id) VALUES (?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, autorId);
            comando.setLong(2, obraId);
            comando.executeUpdate();
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel vincular autor e obra", erro);
        }
    }
    public List<Autor> listarPorObra(long obraId) {
        String sql = "SELECT a.id, a.nome FROM autor a JOIN autor_obra ao ON ao.autor_id = a.id WHERE ao.obra_id = ? ORDER BY a.id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, obraId);
            try (var resultado = comando.executeQuery()) {
                var autores = new ArrayList<Autor>();
                while (resultado.next()) autores.add(mapear(resultado));
                return autores;
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar autores da obra", erro);
        }
    }
    private Autor mapear(ResultSet resultado) throws SQLException {
        return new Autor(resultado.getLong("id"), resultado.getString("nome"));
    }
}
