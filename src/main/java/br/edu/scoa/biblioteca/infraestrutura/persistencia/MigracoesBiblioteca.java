package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
public final class MigracoesBiblioteca {
    private MigracoesBiblioteca() {}
    public static Flyway configurar(DataSource fonte) {
        return Flyway.configure()
                .dataSource(fonte)
                .locations("classpath:db/biblioteca")
                .table("flyway_biblioteca_schema_history")
                .baselineVersion("0")
                .baselineOnMigrate(true)
                .cleanDisabled(true)
                .load();
    }
    public static void executar(DataSource fonte) {
        configurar(fonte).migrate();
    }
}
