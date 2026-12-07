package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAtendimentos;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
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
public final class RepositorioAtendimentosMysql implements RepositorioAtendimentos {
    private final DataSource fonte;
    public RepositorioAtendimentosMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Atendimento registrar(long emprestimoId, long atendenteId, LocalDate data) {
        String sql = "INSERT INTO atendimento(emprestimo_id, atendente_id, data) VALUES (?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, emprestimoId);
            comando.setLong(2, atendenteId);
            comando.setDate(3, Date.valueOf(data));
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id do atendimento");
                return new Atendimento(chaves.getLong(1), emprestimoId, atendenteId, data);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel registrar o atendimento", erro);
        }
    }
    public Optional<Atendimento> consultar(long atendimentoId) {
        String sql = "SELECT id, emprestimo_id, atendente_id, data FROM atendimento WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, atendimentoId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar o atendimento", erro);
        }
    }
    public List<Atendimento> listar() {
        return consultarLista("SELECT id, emprestimo_id, atendente_id, data FROM atendimento ORDER BY id", 0, false);
    }
    public List<Atendimento> listarPorEmprestimo(long emprestimoId) {
        return consultarLista("SELECT id, emprestimo_id, atendente_id, data FROM atendimento WHERE emprestimo_id = ? ORDER BY id", emprestimoId, true);
    }
    private List<Atendimento> consultarLista(String sql, long emprestimoId, boolean comFiltro) {
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            if (comFiltro) comando.setLong(1, emprestimoId);
            try (var resultado = comando.executeQuery()) {
                var atendimentos = new ArrayList<Atendimento>();
                while (resultado.next()) atendimentos.add(mapear(resultado));
                return atendimentos;
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar os atendimentos", erro);
        }
    }
    private Atendimento mapear(ResultSet resultado) throws SQLException {
        return new Atendimento(resultado.getLong("id"), resultado.getLong("emprestimo_id"), resultado.getLong("atendente_id"), resultado.getDate("data").toLocalDate());
    }
}
