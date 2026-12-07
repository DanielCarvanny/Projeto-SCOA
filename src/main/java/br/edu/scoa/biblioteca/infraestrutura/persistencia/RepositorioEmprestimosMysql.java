package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioEmprestimos;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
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
public final class RepositorioEmprestimosMysql implements RepositorioEmprestimos {
    private final DataSource fonte;
    public RepositorioEmprestimosMysql(DataSource fonte) {
        this.fonte = Objects.requireNonNull(fonte);
    }
    public Emprestimo registrar(long exemplarId, long pessoaId, LocalDate dataEmprestimo, LocalDate dataDevolucao) {
        String sql = "INSERT INTO emprestimo(exemplar_id, pessoa_id, data_emprestimo, data_devolucao) VALUES (?, ?, ?, ?)";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            comando.setLong(1, exemplarId);
            comando.setLong(2, pessoaId);
            comando.setDate(3, Date.valueOf(dataEmprestimo));
            comando.setDate(4, Date.valueOf(dataDevolucao));
            comando.executeUpdate();
            try (var chaves = comando.getGeneratedKeys()) {
                if (!chaves.next()) throw new SQLException("banco nao retornou o id do emprestimo");
                return new Emprestimo(chaves.getLong(1), exemplarId, pessoaId, dataEmprestimo, dataDevolucao, null);
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel registrar o emprestimo", erro);
        }
    }
    public Optional<Emprestimo> consultar(long emprestimoId) {
        String sql = "SELECT id, exemplar_id, pessoa_id, data_emprestimo, data_devolucao, data_devolucao_real FROM emprestimo WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, emprestimoId);
            try (var resultado = comando.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel consultar o emprestimo", erro);
        }
    }
    public List<Emprestimo> listar() {
        String sql = "SELECT id, exemplar_id, pessoa_id, data_emprestimo, data_devolucao, data_devolucao_real FROM emprestimo ORDER BY id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql); var resultado = comando.executeQuery()) {
            var emprestimos = new ArrayList<Emprestimo>();
            while (resultado.next()) emprestimos.add(mapear(resultado));
            return emprestimos;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel listar os emprestimos", erro);
        }
    }
    public Emprestimo atualizar(Emprestimo emprestimo) {
        String sql = "UPDATE emprestimo SET exemplar_id = ?, pessoa_id = ?, data_emprestimo = ?, data_devolucao = ?, data_devolucao_real = ? WHERE id = ?";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, emprestimo.exemplarId());
            comando.setLong(2, emprestimo.pessoaId());
            comando.setDate(3, Date.valueOf(emprestimo.dataEmprestimo()));
            comando.setDate(4, Date.valueOf(emprestimo.dataDevolucao()));
            if (emprestimo.dataDevolucaoReal() == null) comando.setNull(5, java.sql.Types.DATE);
            else comando.setDate(5, Date.valueOf(emprestimo.dataDevolucaoReal()));
            comando.setLong(6, emprestimo.id());
            if (comando.executeUpdate() != 1) throw new SQLException("emprestimo nao atualizado");
            return emprestimo;
        } catch (SQLException erro) {
            throw new FalhaPersistencia("nao foi possivel atualizar o emprestimo", erro);
        }
    }
    private Emprestimo mapear(ResultSet resultado) throws SQLException {
        Date real = resultado.getDate("data_devolucao_real");
        return new Emprestimo(resultado.getLong("id"), resultado.getLong("exemplar_id"), resultado.getLong("pessoa_id"),
                resultado.getDate("data_emprestimo").toLocalDate(), resultado.getDate("data_devolucao").toLocalDate(),
                real == null ? null : real.toLocalDate());
    }
}
