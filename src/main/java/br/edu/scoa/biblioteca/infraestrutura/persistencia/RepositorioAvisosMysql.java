package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAvisos;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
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
public final class RepositorioAvisosMysql implements RepositorioAvisos {
    private final DataSource fonte;
    public RepositorioAvisosMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Aviso registrar(long emprestimoId, long pessoaId, LocalDate dataVencimento, LocalDate dataAviso, String resultado) {
        String sql = "INSERT INTO aviso(emprestimo_id, pessoa_id, data_vencimento, data_aviso, resultado) VALUES (?, ?, ?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, emprestimoId);
            comando.setLong(2, pessoaId);
            comando.setDate(3, Date.valueOf(dataVencimento));
            comando.setDate(4, Date.valueOf(dataAviso));
            comando.setString(5, resultado);
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id do aviso");
                return new Aviso(chaves.getLong(1), emprestimoId, pessoaId, dataVencimento, dataAviso, resultado);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel registrar o aviso", erro);
        }
    }
    public Optional<Aviso> consultar(long avisoId) {
        String sql = "SELECT id, emprestimo_id, pessoa_id, data_vencimento, data_aviso, resultado FROM aviso WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, avisoId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar o aviso", erro);
        }
    }
    public List<Aviso> listar() {
        return consultarLista("SELECT id, emprestimo_id, pessoa_id, data_vencimento, data_aviso, resultado FROM aviso ORDER BY id", 0, false);
    }
    public List<Aviso> listarPorEmprestimo(long emprestimoId) {
        return consultarLista("SELECT id, emprestimo_id, pessoa_id, data_vencimento, data_aviso, resultado FROM aviso WHERE emprestimo_id = ? ORDER BY id", emprestimoId, true);
    }
    public Aviso atualizar(Aviso aviso) {
        String sql = "UPDATE aviso SET emprestimo_id = ?, pessoa_id = ?, data_vencimento = ?, data_aviso = ?, resultado = ? WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, aviso.emprestimoId());
            comando.setLong(2, aviso.pessoaId());
            comando.setDate(3, Date.valueOf(aviso.dataVencimento()));
            comando.setDate(4, Date.valueOf(aviso.dataAviso()));
            comando.setString(5, aviso.resultado());
            comando.setLong(6, aviso.id());
            if (comando.executeUpdate() != 1) throw new SQLException("aviso nao atualizado");
            return aviso;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel atualizar o aviso", erro);
        }
    }
    private List<Aviso> consultarLista(String sql, long emprestimoId, boolean comFiltro) {
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            if (comFiltro) comando.setLong(1, emprestimoId);
            try (var resultado = comando.executeQuery()) {
                var avisos = new ArrayList<Aviso>();
                while (resultado.next()) avisos.add(mapear(resultado));
                return avisos;
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar os avisos", erro);
        }
    }
    private Aviso mapear(ResultSet resultado) throws SQLException {
        return new Aviso(resultado.getLong("id"), resultado.getLong("emprestimo_id"), resultado.getLong("pessoa_id"),
                resultado.getDate("data_vencimento").toLocalDate(), resultado.getDate("data_aviso").toLocalDate(), resultado.getString("resultado"));
    }
}
