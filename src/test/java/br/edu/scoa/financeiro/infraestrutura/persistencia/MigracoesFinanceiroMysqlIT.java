package br.edu.scoa.financeiro.infraestrutura.persistencia;

import com.mysql.cj.jdbc.MysqlDataSource;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MigracoesFinanceiroMysqlIT {
    private static MysqlDataSource fonte;

    @BeforeAll
    static void prepararEsquema() throws Exception {
        var ambiente = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(ambiente.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(ambiente.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(ambiente.get("SCOA_TEST_USER"))) {
            throw new IllegalStateException("Integração requer banco descartável local exclusivo na porta 3308.");
        }
        fonte = new MysqlDataSource();
        fonte.setURL(ambiente.get("SCOA_TEST_URL"));
        fonte.setUser(ambiente.get("SCOA_TEST_USER"));
        fonte.setPassword(ambiente.get("SCOA_TEST_PASSWORD"));
        try (var conexao = fonte.getConnection()) {
            assertEquals("scoa_test", conexao.getCatalog());
        }
        MigracoesFinanceiro.executar(fonte);
    }

    @Test
    void instalaTabelasFinanceirasEReexecutaSemAlteracoes() throws Exception {
        assertEquals(0, MigracoesFinanceiro.configurar(fonte).migrate().migrationsExecuted);
        try (var conexao = fonte.getConnection(); var consulta = conexao.createStatement();
             var resultado = consulta.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name IN ('contrato_financeiro', 'modalidade_cobranca', 'cobranca')")) {
            resultado.next();
            assertEquals(3, resultado.getInt(1));
        }
    }

    @Test
    void rejeitaModalidadeComValorIncompativel() throws Exception {
        try (var conexao = fonte.getConnection(); var consulta = conexao.createStatement()) {
            var pessoaId = 900_000_000 + Math.floorMod((int) System.nanoTime(), 900_000_000);
            assertThrows(SQLException.class, () -> consulta.executeUpdate("INSERT INTO contrato_financeiro(pessoa_id, data_inicio, data_fim) VALUES (" + pessoaId + ", '2026-01-01', '2025-12-31')"));
            consulta.executeUpdate("INSERT INTO contrato_financeiro(pessoa_id, data_inicio) VALUES (" + pessoaId + ", '2026-01-01')");
            var id = 0;
            try (var resultado = consulta.executeQuery("SELECT id FROM contrato_financeiro WHERE pessoa_id = " + pessoaId)) {
                resultado.next();
                id = resultado.getInt(1);
            }
            var contratoId = id;
            assertThrows(SQLException.class, () -> consulta.executeUpdate("INSERT INTO modalidade_cobranca(contrato_id, tipo, valor) VALUES (" + contratoId + ", 'CARGA_HORARIA', 0)"));
        }
    }
}
