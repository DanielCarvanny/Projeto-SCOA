package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.CatalogoAdministrativo;
import br.edu.scoa.administrativo.aplicacao.CentroCustoParaAlmoxarifado;
import br.edu.scoa.administrativo.aplicacao.RepositorioAdministrativo;
import br.edu.scoa.administrativo.aplicacao.SetorParaAlmoxarifado;
import br.edu.scoa.administrativo.dominio.CentroCusto;
import br.edu.scoa.administrativo.dominio.Funcionario;
import br.edu.scoa.administrativo.dominio.Recurso;
import br.edu.scoa.administrativo.dominio.Setor;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RepositorioAdministrativoMysql implements RepositorioAdministrativo, CatalogoAdministrativo {
    private enum TabelaAtiva {
        SETOR("setor", "Setor"),
        CENTRO_CUSTO("centro_custo", "Centro de custo"),
        FUNCIONARIO("funcionario", "Funcionário"),
        RECURSO("recurso", "Recurso");

        private final String nome;
        private final String descricao;

        TabelaAtiva(String nome, String descricao) {
            this.nome = nome;
            this.descricao = descricao;
        }
    }

    private final ConfiguracaoBanco banco;

    public RepositorioAdministrativoMysql(ConfiguracaoBanco banco) {
        this.banco = java.util.Objects.requireNonNull(banco);
    }

    @Override
    public Setor salvar(Setor setor) {
        String sql = "INSERT INTO setor (codigo,nome,descricao,ativo) VALUES (?,?,?,?)";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            q.setString(1, setor.codigo()); q.setString(2, setor.nome()); q.setString(3, setor.descricao()); q.setBoolean(4, setor.estaAtivo());
            q.executeUpdate();
            try (var keys = q.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Banco não retornou o ID do setor.");
                return new Setor(keys.getLong(1), setor.codigo(), setor.nome(), setor.descricao(), setor.estaAtivo());
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<Setor> consultarSetor(long id) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,codigo,nome,descricao,ativo FROM setor WHERE id=?")) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(setor(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Setor alterarAtivoSetor(long id, boolean estaAtivo) {
        atualizarAtivo(TabelaAtiva.SETOR, id, estaAtivo);
        return consultarSetor(id).orElseThrow(() -> new IllegalArgumentException("Setor não encontrado."));
    }

    @Override
    public List<Setor> listarSetores() {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,codigo,nome,descricao,ativo FROM setor ORDER BY codigo,id");
             var r = q.executeQuery()) {
            var itens = new ArrayList<Setor>();
            while (r.next()) itens.add(setor(r));
            return List.copyOf(itens);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public CentroCusto salvar(CentroCusto centro) {
        String sql = "INSERT INTO centro_custo (codigo,nome,setor_id,ativo) VALUES (?,?,?,?)";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            q.setString(1, centro.codigo()); q.setString(2, centro.nome()); q.setLong(3, centro.setorId()); q.setBoolean(4, centro.estaAtivo());
            q.executeUpdate();
            try (var keys = q.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Banco não retornou o ID do centro de custo.");
                return new CentroCusto(keys.getLong(1), centro.codigo(), centro.nome(), centro.setorId(), centro.estaAtivo());
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<CentroCusto> consultarCentroCusto(long id) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,codigo,nome,setor_id,ativo FROM centro_custo WHERE id=?")) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(centroCusto(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public CentroCusto alterarAtivoCentroCusto(long id, boolean estaAtivo) {
        atualizarAtivo(TabelaAtiva.CENTRO_CUSTO, id, estaAtivo);
        return consultarCentroCusto(id).orElseThrow(() -> new IllegalArgumentException("Centro de custo não encontrado."));
    }

    @Override
    public List<CentroCusto> listarCentrosCusto() {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,codigo,nome,setor_id,ativo FROM centro_custo ORDER BY codigo,id");
             var r = q.executeQuery()) {
            var itens = new ArrayList<CentroCusto>();
            while (r.next()) itens.add(centroCusto(r));
            return List.copyOf(itens);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Funcionario salvar(Funcionario funcionario) {
        String sql = "INSERT INTO funcionario (pessoa_id,centro_custo_id,ativo,tipo_vinculo) VALUES (?,?,?,?)";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            q.setLong(1, funcionario.pessoaId()); q.setLong(2, funcionario.centroCustoId()); q.setBoolean(3, funcionario.estaAtivo()); q.setString(4, funcionario.tipoVinculo().name());
            q.executeUpdate();
            try (var keys = q.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Banco não retornou o ID do funcionário.");
                return new Funcionario(keys.getLong(1), funcionario.pessoaId(), funcionario.centroCustoId(), funcionario.estaAtivo(), funcionario.tipoVinculo());
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<Funcionario> consultarFuncionario(long id) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,pessoa_id,centro_custo_id,ativo,tipo_vinculo FROM funcionario WHERE id=?")) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(funcionario(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Funcionario alterarAtivoFuncionario(long id, boolean estaAtivo) {
        atualizarAtivo(TabelaAtiva.FUNCIONARIO, id, estaAtivo);
        return consultarFuncionario(id).orElseThrow(() -> new IllegalArgumentException("Funcionário não encontrado."));
    }

    @Override
    public Optional<Funcionario> consultarFuncionarioPorPessoa(long pessoaId) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,pessoa_id,centro_custo_id,ativo,tipo_vinculo FROM funcionario WHERE pessoa_id=?")) {
            q.setLong(1, pessoaId);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(funcionario(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public List<Funcionario> listarFuncionarios() {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,pessoa_id,centro_custo_id,ativo,tipo_vinculo FROM funcionario ORDER BY pessoa_id,id");
             var r = q.executeQuery()) {
            var itens = new ArrayList<Funcionario>();
            while (r.next()) itens.add(funcionario(r));
            return List.copyOf(itens);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Recurso salvar(Recurso recurso) {
        String sql = "INSERT INTO recurso (codigo,nome,categoria,ativo) VALUES (?,?,?,?)";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            q.setString(1, recurso.codigo()); q.setString(2, recurso.nome()); q.setString(3, recurso.categoria()); q.setBoolean(4, recurso.estaAtivo());
            q.executeUpdate();
            try (var keys = q.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Banco não retornou o ID do recurso.");
                return new Recurso(keys.getLong(1), recurso.codigo(), recurso.nome(), recurso.categoria(), recurso.estaAtivo());
            }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<Recurso> consultarRecurso(long id) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,codigo,nome,categoria,ativo FROM recurso WHERE id=?")) {
            q.setLong(1, id);
            try (var r = q.executeQuery()) { return r.next() ? Optional.of(recurso(r)) : Optional.empty(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Recurso alterarAtivoRecurso(long id, boolean estaAtivo) {
        atualizarAtivo(TabelaAtiva.RECURSO, id, estaAtivo);
        return consultarRecurso(id).orElseThrow(() -> new IllegalArgumentException("Recurso não encontrado."));
    }

    @Override
    public List<Recurso> listarRecursos() {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT id,codigo,nome,categoria,ativo FROM recurso ORDER BY codigo,id");
             var r = q.executeQuery()) {
            var itens = new ArrayList<Recurso>();
            while (r.next()) itens.add(recurso(r));
            return List.copyOf(itens);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<SetorParaAlmoxarifado> consultarSetorParaAlmoxarifado(long setorId) {
        return consultarSetor(setorId).map(s -> new SetorParaAlmoxarifado(s.id(), s.codigo(), s.nome(), s.estaAtivo()));
    }

    @Override
    public Optional<CentroCustoParaAlmoxarifado> consultarCentroCustoParaAlmoxarifado(long centroId) {
        String sql = "SELECT c.id,c.codigo,c.nome,c.ativo,s.id setor_id,s.codigo setor_codigo,s.nome setor_nome,s.ativo setor_ativo " +
                "FROM centro_custo c JOIN setor s ON s.id=c.setor_id WHERE c.id=?";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql)) {
            q.setLong(1, centroId);
            try (var r = q.executeQuery()) {
                if (!r.next()) return Optional.empty();
                return Optional.of(new CentroCustoParaAlmoxarifado(
                        r.getLong("id"), r.getString("codigo"), r.getString("nome"), r.getBoolean("ativo"),
                        r.getLong("setor_id"), r.getString("setor_codigo"), r.getString("setor_nome"), r.getBoolean("setor_ativo")));
            }
        } catch (SQLException e) { throw falha(e); }
    }

    private static Setor setor(ResultSet r) throws SQLException {
        return new Setor(r.getLong("id"), r.getString("codigo"), r.getString("nome"), r.getString("descricao"), r.getBoolean("ativo"));
    }

    private static CentroCusto centroCusto(ResultSet r) throws SQLException {
        return new CentroCusto(r.getLong("id"), r.getString("codigo"), r.getString("nome"), r.getLong("setor_id"), r.getBoolean("ativo"));
    }

    private static Funcionario funcionario(ResultSet r) throws SQLException {
        return new Funcionario(r.getLong("id"), r.getLong("pessoa_id"), r.getLong("centro_custo_id"), r.getBoolean("ativo"),
                br.edu.scoa.administrativo.dominio.TipoVinculoFuncionario.valueOf(r.getString("tipo_vinculo")));
    }

    private static Recurso recurso(ResultSet r) throws SQLException {
        return new Recurso(r.getLong("id"), r.getString("codigo"), r.getString("nome"), r.getString("categoria"), r.getBoolean("ativo"));
    }

    private void atualizarAtivo(TabelaAtiva tabela, long id, boolean estaAtivo) {
        try (var c = banco.abrir(); var q = c.prepareStatement("UPDATE " + tabela.nome + " SET ativo=? WHERE id=?")) {
            q.setBoolean(1, estaAtivo);
            q.setLong(2, id);
            if (q.executeUpdate() == 0 && !existe(c, tabela, id)) {
                throw new IllegalArgumentException(tabela.descricao + " não encontrado.");
            }
        } catch (SQLException e) { throw falha(e); }
    }

    private static boolean existe(java.sql.Connection conexao, TabelaAtiva tabela, long id) throws SQLException {
        try (var q = conexao.prepareStatement("SELECT 1 FROM " + tabela.nome + " WHERE id=?")) {
            q.setLong(1, id);
            try (var resultado = q.executeQuery()) { return resultado.next(); }
        }
    }

    private static RuntimeException falha(SQLException e) {
        if (e.getErrorCode() == 1062) return new IllegalStateException("Código ou vínculo já cadastrado.", e);
        if (e.getErrorCode() == 1452) return new IllegalArgumentException("Referência administrativa inexistente.", e);
        return new IllegalStateException("Falha ao acessar persistência Administrativa.", e);
    }
}
