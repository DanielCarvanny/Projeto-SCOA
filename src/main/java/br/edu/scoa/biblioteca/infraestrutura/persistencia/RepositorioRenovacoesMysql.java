package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioRenovacoes;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.sql.DataSource;
public final class RepositorioRenovacoesMysql implements RepositorioRenovacoes {
    private final DataSource fonte;
    public RepositorioRenovacoesMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Renovacao registrar(long emprestimoId, LocalDate dataAnterior, LocalDate dataNova, LocalDate dataRenovacao) {
        String sql = "INSERT INTO renovacao(emprestimo_id, data_anterior, data_nova, data_renovacao) VALUES (?, ?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, emprestimoId);
            comando.setDate(2, Date.valueOf(dataAnterior));
            comando.setDate(3, Date.valueOf(dataNova));
            comando.setDate(4, Date.valueOf(dataRenovacao));
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id da renovacao");
                return new Renovacao(chaves.getLong(1), emprestimoId, dataAnterior, dataNova, dataRenovacao);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel registrar a renovacao", erro);
        }
    }
    public List<Renovacao> listar() {
        return consultarLista("SELECT id, emprestimo_id, data_anterior, data_nova, data_renovacao FROM renovacao ORDER BY id", 0, false);
    }
    public List<Renovacao> listarPorEmprestimo(long emprestimoId) {
        return consultarLista("SELECT id, emprestimo_id, data_anterior, data_nova, data_renovacao FROM renovacao WHERE emprestimo_id = ? ORDER BY id", emprestimoId, true);
    }
    private List<Renovacao> consultarLista(String sql, long emprestimoId, boolean comFiltro) {
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            if (comFiltro) comando.setLong(1, emprestimoId);
            try (var resultado = comando.executeQuery()) {
                var renovacoes = new ArrayList<Renovacao>();
                while (resultado.next()) renovacoes.add(mapear(resultado));
                return renovacoes;
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar as renovacoes", erro);
        }
    }
    private Renovacao mapear(ResultSet resultado) throws SQLException {
        return new Renovacao(resultado.getLong("id"), resultado.getLong("emprestimo_id"),
                resultado.getDate("data_anterior").toLocalDate(), resultado.getDate("data_nova").toLocalDate(),
                resultado.getDate("data_renovacao").toLocalDate());
    }
}
