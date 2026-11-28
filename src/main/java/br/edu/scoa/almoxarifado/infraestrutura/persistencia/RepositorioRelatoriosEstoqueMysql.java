package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.almoxarifado.aplicacao.BemPatrimonialComHistorico;
import br.edu.scoa.almoxarifado.aplicacao.FiltroMovimentacoesEstoque;
import br.edu.scoa.almoxarifado.aplicacao.LinhaRelatorioSaldo;
import br.edu.scoa.almoxarifado.aplicacao.MovimentacaoEstoqueRelatorio;
import br.edu.scoa.almoxarifado.aplicacao.RepositorioRelatoriosEstoque;
import br.edu.scoa.almoxarifado.dominio.BemPatrimonial;
import br.edu.scoa.almoxarifado.dominio.SituacaoBem;
import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;
import br.edu.scoa.almoxarifado.dominio.TransferenciaBem;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

public final class RepositorioRelatoriosEstoqueMysql implements RepositorioRelatoriosEstoque {
    private final ConfiguracaoBanco banco;

    public RepositorioRelatoriosEstoqueMysql(ConfiguracaoBanco banco) {
        this.banco = Objects.requireNonNull(banco);
    }

    @Override
    public List<LinhaRelatorioSaldo> consultarSaldos() {
        String sql = "SELECT p.id,p.nome,p.tipo,p.saldo,p.estoque_minimo,p.estoque_maximo," +
                "COALESCE(SUM(CASE WHEN m.tipo='ENTRADA' THEN m.quantidade ELSE 0 END),0) AS entradas," +
                "COALESCE(SUM(CASE WHEN m.tipo='SAIDA' THEN m.quantidade ELSE 0 END),0) AS saidas " +
                "FROM produto p LEFT JOIN movimentacao_estoque m ON m.produto_id=p.id " +
                "GROUP BY p.id,p.nome,p.tipo,p.saldo,p.estoque_minimo,p.estoque_maximo ORDER BY p.id";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql); var r = q.executeQuery()) {
            var linhas = new ArrayList<LinhaRelatorioSaldo>();
            while (r.next()) {
                linhas.add(new LinhaRelatorioSaldo(r.getLong("id"), r.getString("nome"),
                        TipoProduto.valueOf(r.getString("tipo")), r.getInt("saldo"),
                        r.getInt("estoque_minimo"), r.getInt("estoque_maximo"),
                        r.getLong("entradas"), r.getLong("saidas")));
            }
            return List.copyOf(linhas);
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    @Override
    public List<MovimentacaoEstoqueRelatorio> consultarMovimentacoes(FiltroMovimentacoesEstoque filtro) {
        Objects.requireNonNull(filtro);
        var condicoes = new ArrayList<String>();
        if (filtro.produtoId() != null) condicoes.add("m.produto_id=?");
        if (filtro.tipo() != null) condicoes.add("m.tipo=?");
        if (filtro.desdeInclusivo() != null) condicoes.add("m.instante_utc>=?");
        if (filtro.ateExclusivo() != null) condicoes.add("m.instante_utc<?");
        String sql = "SELECT m.id,m.produto_id,p.nome AS nome_produto,m.tipo,m.quantidade,m.usuario_autor_id," +
                "m.instante_utc,m.origem,m.operacao_id,m.saldo_resultante " +
                "FROM movimentacao_estoque m JOIN produto p ON p.id=m.produto_id" +
                (condicoes.isEmpty() ? "" : " WHERE " + String.join(" AND ", condicoes)) +
                " ORDER BY m.instante_utc,m.id";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql)) {
            int indice = 1;
            if (filtro.produtoId() != null) q.setLong(indice++, filtro.produtoId());
            if (filtro.tipo() != null) q.setString(indice++, filtro.tipo().name());
            if (filtro.desdeInclusivo() != null) q.setTimestamp(indice++, Timestamp.from(filtro.desdeInclusivo()));
            if (filtro.ateExclusivo() != null) q.setTimestamp(indice, Timestamp.from(filtro.ateExclusivo()));
            try (var r = q.executeQuery()) {
                var itens = new ArrayList<MovimentacaoEstoqueRelatorio>();
                while (r.next()) itens.add(movimentacao(r));
                return List.copyOf(itens);
            }
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    @Override
    public List<BemPatrimonialComHistorico> consultarBensDoSetor(long setorId) {
        String sql = "SELECT b.id AS bem_id,b.produto_id,b.numero_tombo,b.setor_id,b.situacao," +
                "b.usuario_autor_id,b.instante_utc AS tombado_em,b.origem AS origem_tombo," +
                "b.operacao_id AS operacao_tombo,t.id AS transferencia_id,t.setor_origem_id," +
                "t.setor_destino_id,t.usuario_autor_id AS autor_transferencia,t.instante_utc AS transferido_em," +
                "t.origem AS origem_transferencia,t.operacao_id AS operacao_transferencia " +
                "FROM bem_patrimonial b LEFT JOIN transferencia_bem t ON t.bem_id=b.id " +
                "WHERE b.setor_id=? ORDER BY b.numero_tombo,b.id,t.instante_utc,t.id";
        try (var c = banco.abrir(); var q = c.prepareStatement(sql)) {
            q.setLong(1, setorId);
            try (var r = q.executeQuery()) {
                var acumulados = new LinkedHashMap<Long, BemAcumulado>();
                while (r.next()) {
                    long bemId = r.getLong("bem_id");
                    BemAcumulado acumulado = acumulados.computeIfAbsent(bemId, ignored -> {
                        try { return new BemAcumulado(bem(r)); }
                        catch (SQLException e) { throw new FalhaLeitura(e); }
                    });
                    if (r.getObject("transferencia_id") != null) acumulado.transferencias.add(transferencia(r));
                }
                return acumulados.values().stream()
                        .map(item -> new BemPatrimonialComHistorico(item.bem, item.transferencias)).toList();
            }
        } catch (FalhaLeitura e) {
            throw falha(e.sql);
        } catch (SQLException e) {
            throw falha(e);
        }
    }

    private static MovimentacaoEstoqueRelatorio movimentacao(ResultSet r) throws SQLException {
        return new MovimentacaoEstoqueRelatorio(r.getLong("id"), r.getLong("produto_id"),
                r.getString("nome_produto"), TipoMovimentacao.valueOf(r.getString("tipo")),
                r.getInt("quantidade"), r.getLong("usuario_autor_id"),
                r.getTimestamp("instante_utc").toInstant(), r.getString("origem"),
                r.getString("operacao_id"), r.getInt("saldo_resultante"));
    }

    private static BemPatrimonial bem(ResultSet r) throws SQLException {
        return new BemPatrimonial(r.getLong("bem_id"), r.getLong("produto_id"), r.getString("numero_tombo"),
                r.getLong("setor_id"), SituacaoBem.valueOf(r.getString("situacao")),
                r.getLong("usuario_autor_id"), r.getTimestamp("tombado_em").toInstant(),
                r.getString("origem_tombo"), r.getString("operacao_tombo"), TipoProduto.MATERIAL_PERMANENTE);
    }

    private static TransferenciaBem transferencia(ResultSet r) throws SQLException {
        return new TransferenciaBem(r.getLong("transferencia_id"), r.getLong("bem_id"),
                r.getLong("setor_origem_id"), r.getLong("setor_destino_id"),
                r.getLong("autor_transferencia"), r.getTimestamp("transferido_em").toInstant(),
                r.getString("origem_transferencia"), r.getString("operacao_transferencia"));
    }

    private static IllegalStateException falha(SQLException e) {
        return new IllegalStateException("Falha ao consultar relatórios de Almoxarifado.", e);
    }

    private static final class BemAcumulado {
        private final BemPatrimonial bem;
        private final List<TransferenciaBem> transferencias = new ArrayList<>();
        private BemAcumulado(BemPatrimonial bem) { this.bem = bem; }
    }

    private static final class FalhaLeitura extends RuntimeException {
        private final SQLException sql;
        private FalhaLeitura(SQLException sql) { super(sql); this.sql = sql; }
    }
}
