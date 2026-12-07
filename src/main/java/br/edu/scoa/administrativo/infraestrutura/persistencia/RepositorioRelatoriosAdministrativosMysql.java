package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.RelatorioDistribuicoesCentro;
import br.edu.scoa.administrativo.aplicacao.RelatorioFolhaCentro;
import br.edu.scoa.administrativo.aplicacao.RelatorioFuncionariosCentro;
import br.edu.scoa.administrativo.aplicacao.RepositorioRelatoriosAdministrativos;
import br.edu.scoa.administrativo.dominio.CompetenciaFolha;
import br.edu.scoa.administrativo.dominio.EstadoDistribuicaoRecurso;
import br.edu.scoa.administrativo.dominio.Funcionario;
import br.edu.scoa.administrativo.dominio.TipoVinculoFuncionario;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Consultas exclusivamente SELECT; não consulta tabelas de outros módulos. */
public final class RepositorioRelatoriosAdministrativosMysql implements RepositorioRelatoriosAdministrativos {
    private final ConfiguracaoBanco banco;

    public RepositorioRelatoriosAdministrativosMysql(ConfiguracaoBanco banco) {
        this.banco = Objects.requireNonNull(banco);
    }

    @Override
    public boolean centroCustoExiste(long centroCustoId) {
        try (var c = banco.abrir(); var q = c.prepareStatement("SELECT 1 FROM centro_custo WHERE id=?")) {
            q.setLong(1, centroCustoId);
            try (var r = q.executeQuery()) { return r.next(); }
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public RelatorioFuncionariosCentro funcionarios(long centroCustoId, Boolean ativos) {
        String sql = "SELECT id,pessoa_id,centro_custo_id,ativo,tipo_vinculo FROM funcionario " +
                "WHERE centro_custo_id=?" + (ativos == null ? "" : " AND ativo=?") + " ORDER BY pessoa_id,id";
        var funcionarios = new ArrayList<Funcionario>();
        try (var c = banco.abrir(); var q = c.prepareStatement(sql)) {
            q.setLong(1, centroCustoId);
            if (ativos != null) q.setBoolean(2, ativos);
            try (var r = q.executeQuery()) {
                while (r.next()) funcionarios.add(funcionario(r));
            }
            long totalAtivos = funcionarios.stream().filter(Funcionario::estaAtivo).count();
            return new RelatorioFuncionariosCentro(centroCustoId, funcionarios, totalAtivos,
                    funcionarios.size() - totalAtivos);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public RelatorioDistribuicoesCentro distribuicoes(long centroCustoId, EstadoDistribuicaoRecurso estado,
                                                       String categoriaRecurso, LocalDate desde, LocalDate ate) {
        var sql = new StringBuilder("SELECT d.id,d.recurso_id,r.codigo recurso_codigo,r.nome recurso_nome,r.categoria recurso_categoria, " +
                "d.centro_origem_id,d.centro_destino_id,d.quantidade,d.estado,d.solicitante_id,d.instante_solicitacao_utc, " +
                "d.decisor_id,d.instante_decisao_utc,d.resultado_decisao,d.justificativa_decisao, " +
                "d.executor_id,d.instante_execucao_utc " +
                "FROM distribuicao_recurso d JOIN recurso r ON r.id=d.recurso_id " +
                "WHERE (d.centro_origem_id=? OR d.centro_destino_id=?)");
        if (estado != null) sql.append(" AND d.estado=?");
        if (categoriaRecurso != null) sql.append(" AND r.categoria=?");
        if (desde != null) sql.append(" AND DATE(d.instante_solicitacao_utc)>=?");
        if (ate != null) sql.append(" AND DATE(d.instante_solicitacao_utc)<=?");
        sql.append(" ORDER BY d.instante_solicitacao_utc,d.id");

        var totais = new EnumMap<EstadoDistribuicaoRecurso, RelatorioDistribuicoesCentro.TotaisEstado>(EstadoDistribuicaoRecurso.class);
        for (var item : EstadoDistribuicaoRecurso.values())
            totais.put(item, new RelatorioDistribuicoesCentro.TotaisEstado(0, 0));
        var distribuicoes = new ArrayList<RelatorioDistribuicoesCentro.Item>();
        long total = 0;
        long executada = 0;
        try (var c = banco.abrir(); var q = c.prepareStatement(sql.toString())) {
            int parametro = 1;
            q.setLong(parametro++, centroCustoId);
            q.setLong(parametro++, centroCustoId);
            if (estado != null) q.setString(parametro++, estado.name());
            if (categoriaRecurso != null) q.setString(parametro++, categoriaRecurso);
            if (desde != null) q.setDate(parametro++, Date.valueOf(desde));
            if (ate != null) q.setDate(parametro, Date.valueOf(ate));
            try (var r = q.executeQuery()) {
                while (r.next()) {
                    EstadoDistribuicaoRecurso estadoLinha = EstadoDistribuicaoRecurso.valueOf(r.getString("estado"));
                    var item = new RelatorioDistribuicoesCentro.Item(r.getLong("id"), r.getLong("recurso_id"),
                            r.getString("recurso_codigo"), r.getString("recurso_nome"), r.getString("recurso_categoria"),
                            r.getLong("centro_origem_id"), r.getLong("centro_destino_id"), r.getInt("quantidade"),
                            estadoLinha, r.getLong("solicitante_id"), r.getTimestamp("instante_solicitacao_utc").toInstant(),
                            getLong(r, "decisor_id"), instante(r, "instante_decisao_utc"),
                            valorEstado(r.getString("resultado_decisao")), r.getString("justificativa_decisao"),
                            getLong(r, "executor_id"), instante(r, "instante_execucao_utc"));
                    distribuicoes.add(item);
                    var anterior = totais.get(estadoLinha);
                    totais.put(estadoLinha, new RelatorioDistribuicoesCentro.TotaisEstado(
                            anterior.solicitacoes() + 1, anterior.quantidadeSolicitada() + item.quantidade()));
                    total++;
                    if (estadoLinha == EstadoDistribuicaoRecurso.EXECUTADA) executada += item.quantidade();
                }
            }
            return new RelatorioDistribuicoesCentro(centroCustoId, desde, ate, estado, categoriaRecurso,
                    totais, total, executada, distribuicoes);
        } catch (SQLException e) { throw falha(e); }
    }

    @Override
    public Optional<RelatorioFolhaCentro> folhaValidada(CompetenciaFolha competencia, long centroCustoId) {
        LocalDate data = competencia.valor().atDay(1);
        String sql = "SELECT c.id calculo_id,c.versao,r.funcionario_id,r.pessoa_id,r.bruto,r.total_descontos,r.liquido " +
                "FROM competencia_folha cf " +
                "JOIN calculo_folha c ON c.competencia=cf.competencia AND c.ativo=TRUE " +
                "JOIN validacao_folha v ON v.competencia=c.competencia AND v.calculo_id=c.id " +
                "LEFT JOIN resultado_folha_funcionario r ON r.calculo_id=c.id AND r.elegivel=TRUE " +
                "AND EXISTS (SELECT 1 FROM funcionario f WHERE f.id=r.funcionario_id AND f.centro_custo_id=?) " +
                "WHERE cf.competencia=? AND cf.validada=TRUE " +
                "ORDER BY r.funcionario_id";
        var itens = new ArrayList<RelatorioFolhaCentro.Item>();
        Long calculoId = null;
        Integer versao = null;
        BigDecimal bruto = BigDecimal.ZERO.setScale(2);
        BigDecimal descontos = BigDecimal.ZERO.setScale(2);
        BigDecimal liquido = BigDecimal.ZERO.setScale(2);
        try (var c = banco.abrir(); var q = c.prepareStatement(sql)) {
            q.setLong(1, centroCustoId);
            q.setDate(2, Date.valueOf(data));
            try (var r = q.executeQuery()) {
                while (r.next()) {
                    calculoId = r.getLong("calculo_id");
                    versao = r.getInt("versao");
                    long funcionarioId = r.getLong("funcionario_id");
                    if (r.wasNull()) continue;
                    var item = new RelatorioFolhaCentro.Item(funcionarioId, r.getLong("pessoa_id"),
                            r.getBigDecimal("bruto"), r.getBigDecimal("total_descontos"), r.getBigDecimal("liquido"));
                    itens.add(item);
                    bruto = bruto.add(item.bruto());
                    descontos = descontos.add(item.descontos());
                    liquido = liquido.add(item.liquido());
                }
            }
            if (calculoId == null) return Optional.empty();
            return Optional.of(new RelatorioFolhaCentro(centroCustoId, competencia, calculoId, versao,
                    itens, bruto, descontos, liquido));
        } catch (SQLException e) { throw falha(e); }
    }

    private static Funcionario funcionario(ResultSet r) throws SQLException {
        return new Funcionario(r.getLong("id"), r.getLong("pessoa_id"), r.getLong("centro_custo_id"),
                r.getBoolean("ativo"), TipoVinculoFuncionario.valueOf(r.getString("tipo_vinculo")));
    }

    private static Long getLong(ResultSet r, String coluna) throws SQLException {
        long valor = r.getLong(coluna);
        return r.wasNull() ? null : valor;
    }

    private static java.time.Instant instante(ResultSet r, String coluna) throws SQLException {
        Timestamp valor = r.getTimestamp(coluna);
        return valor == null ? null : valor.toInstant();
    }

    private static EstadoDistribuicaoRecurso valorEstado(String valor) {
        return valor == null ? null : EstadoDistribuicaoRecurso.valueOf(valor);
    }

    private static RuntimeException falha(SQLException e) {
        return new IllegalStateException("Falha ao consultar relatórios do Administrativo.", e);
    }
}
