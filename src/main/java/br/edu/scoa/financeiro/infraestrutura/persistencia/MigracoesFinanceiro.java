package br.edu.scoa.financeiro.infraestrutura.persistencia;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

public final class MigracoesFinanceiro {
    private MigracoesFinanceiro() {}

    public static Flyway configurar(DataSource fonte) {
        return Flyway.configure()
                .dataSource(fonte)
                .locations("classpath:db/financeiro")
                .table("flyway_financeiro_schema_history")
                .baselineVersion("0")
                .baselineOnMigrate(true)
                .cleanDisabled(true)
                .load();
    }

    public static void executar(DataSource fonte) {
        configurar(fonte).migrate();
    }
}
