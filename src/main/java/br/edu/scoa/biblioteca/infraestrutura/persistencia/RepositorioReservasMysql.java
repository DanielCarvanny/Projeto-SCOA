package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioReservas;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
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
public final class RepositorioReservasMysql implements RepositorioReservas {
    private final DataSource fonte;
    public RepositorioReservasMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Reserva registrar(long obraId, long pessoaId, LocalDate dataReserva, String status) {
        String sql = "INSERT INTO reserva(obra_id, pessoa_id, data_reserva, status) VALUES (?, ?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, obraId);
            comando.setLong(2, pessoaId);
            comando.setDate(3, Date.valueOf(dataReserva));
            comando.setString(4, status);
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id da reserva");
                return new Reserva(chaves.getLong(1), obraId, pessoaId, dataReserva, status);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel registrar a reserva", erro);
        }
    }
    public Optional<Reserva> consultar(long reservaId) {
        String sql = "SELECT id, obra_id, pessoa_id, data_reserva, status FROM reserva WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, reservaId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar a reserva", erro);
        }
    }
    public List<Reserva> listar() {
        String sql = "SELECT id, obra_id, pessoa_id, data_reserva, status FROM reserva ORDER BY id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql); var resultado = comando.executeQuery()) {
            var reservas = new ArrayList<Reserva>();
            while (resultado.next()) reservas.add(mapear(resultado));
            return reservas;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar as reservas", erro);
        }
    }
    private Reserva mapear(ResultSet resultado) throws SQLException {
        return new Reserva(resultado.getLong("id"), resultado.getLong("obra_id"), resultado.getLong("pessoa_id"),
                resultado.getDate("data_reserva").toLocalDate(), resultado.getString("status"));
    }
}
