package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioMultas;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.sql.DataSource;
public final class RepositorioMultasMysql implements RepositorioMultas {
    private final DataSource fonte;
    public RepositorioMultasMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Multa registrar(long emprestimoId, long pessoaId, BigDecimal valor, TipoMulta tipo, LocalDate data) {
        String sql = "INSERT INTO multa(emprestimo_id, pessoa_id, valor, tipo, data) VALUES (?, ?, ?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, emprestimoId);
            comando.setLong(2, pessoaId);
            comando.setBigDecimal(3, valor);
            comando.setString(4, tipo.name());
            comando.setDate(5, Date.valueOf(data));
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id da multa");
                return new Multa(chaves.getLong(1), emprestimoId, pessoaId, valor, tipo, data);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel registrar a multa", erro);
        }
    }
    public Optional<Multa> consultar(long multaId) {
        String sql = "SELECT id, emprestimo_id, pessoa_id, valor, tipo, data FROM multa WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, multaId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar a multa", erro);
        }
    }
    public List<Multa> listar() {
        return consultarLista("SELECT id, emprestimo_id, pessoa_id, valor, tipo, data FROM multa ORDER BY id", 0, false);
    }
    public List<Multa> listarPorPessoa(long pessoaId) {
        return consultarLista("SELECT id, emprestimo_id, pessoa_id, valor, tipo, data FROM multa WHERE pessoa_id = ? ORDER BY id", pessoaId, true);
    }
    private List<Multa> consultarLista(String sql, long pessoaId, boolean comFiltro) {
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            if (comFiltro) comando.setLong(1, pessoaId);
            try (var resultado = comando.executeQuery()) {
                var multas = new ArrayList<Multa>();
                while (resultado.next()) multas.add(mapear(resultado));
                return multas;
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar as multas", erro);
        }
    }
    private Multa mapear(ResultSet resultado) throws SQLException {
        return new Multa(resultado.getLong("id"), resultado.getLong("emprestimo_id"), resultado.getLong("pessoa_id"),
                resultado.getBigDecimal("valor"), TipoMulta.valueOf(resultado.getString("tipo")), resultado.getDate("data").toLocalDate());
    }
}
