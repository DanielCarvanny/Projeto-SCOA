package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;
public final class RepositorioObrasMysql implements RepositorioObras {
    private final DataSource fonte;
    public RepositorioObrasMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Obra cadastrar(int codigo, String titulo, int anoPublicacao) {
        String sql = "INSERT INTO obra(codigo, titulo, ano_publicacao) VALUES (?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setInt(1, codigo);
            comando.setString(2, titulo);
            comando.setInt(3, anoPublicacao);
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id da obra");
                return new Obra(chaves.getLong(1), codigo, titulo, anoPublicacao);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel cadastrar a obra", erro);
        }
    }
    public Optional<Obra> consultar(long obraId) {
        return buscar("SELECT id, codigo, titulo, ano_publicacao FROM obra WHERE id = ?", obraId);
    }
    public Optional<Obra> consultarPorCodigo(int codigo) {
        return buscar("SELECT id, codigo, titulo, ano_publicacao FROM obra WHERE codigo = ?", codigo);
    }
    public List<Obra> listar() {
        String sql = "SELECT id, codigo, titulo, ano_publicacao FROM obra ORDER BY id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql); var resultado = comando.executeQuery()) {
            var obras = new ArrayList<Obra>();
            while (resultado.next()) obras.add(mapear(resultado));
            return obras;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar as obras", erro);
        }
    }
    private Optional<Obra> buscar(String sql, long chave) {
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, chave);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar a obra", erro);
        }
    }
    private Obra mapear(ResultSet resultado) throws SQLException {
        return new Obra(resultado.getLong("id"), resultado.getInt("codigo"), resultado.getString("titulo"), resultado.getInt("ano_publicacao"));
    }
}
