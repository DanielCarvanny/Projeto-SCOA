package br.edu.scoa.financeiro.infraestrutura.persistencia;

import br.edu.scoa.financeiro.aplicacao.cobrancas.RepositorioCobrancas;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

public final class RepositorioCobrancasMysql implements RepositorioCobrancas {
    private final DataSource fonte;

    public RepositorioCobrancasMysql(DataSource fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    @Override
    public List<Cobranca> listarPorPessoa(long pessoaId) {
        if (pessoaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        String sql = "SELECT id, pessoa_id, contrato_id, multa_id, origem, competencia, data_vencimento, valor_bruto, valor_liquido, saldo, situacao, carga_horaria, tarifa FROM cobranca WHERE pessoa_id = ? ORDER BY data_vencimento, id";
        try (var conexao = fonte.getConnection(); var comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, pessoaId);
            try (var resultado = comando.executeQuery()) {
                var cobrancas = new ArrayList<Cobranca>();
                while (resultado.next()) {
                    cobrancas.add(mapear(resultado));
                }
                return List.copyOf(cobrancas);
            }
        } catch (SQLException e) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL, "consulta de cobrancas indisponivel");
        }
    }

    private Cobranca mapear(ResultSet resultado) throws SQLException {
        long contratoId = resultado.getLong("contrato_id");
        Long contrato = resultado.wasNull() ? null : contratoId;
        long multaId = resultado.getLong("multa_id");
        Long multa = resultado.wasNull() ? null : multaId;
        Integer carga = resultado.getObject("carga_horaria") == null ? null : resultado.getInt("carga_horaria");
        try {
            var origem = OrigemCobranca.valueOf(resultado.getString("origem"));
            var situacao = SituacaoCobranca.valueOf(resultado.getString("situacao"));
            return new Cobranca(resultado.getLong("id"), resultado.getLong("pessoa_id"), contrato, origem,
                    resultado.getString("competencia"), resultado.getDate("data_vencimento").toLocalDate(),
                    resultado.getBigDecimal("valor_bruto"), resultado.getBigDecimal("valor_liquido"),
                    resultado.getBigDecimal("saldo"), situacao, carga,
                    resultado.getBigDecimal("tarifa"), multa);
        } catch (FalhaFinanceiro | IllegalArgumentException e) {
            throw new SQLException("cobranca persistida invalida", e);
        }
    }
}
