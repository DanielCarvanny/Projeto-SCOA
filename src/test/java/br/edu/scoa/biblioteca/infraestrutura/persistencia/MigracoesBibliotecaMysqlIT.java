package br.edu.scoa.biblioteca.infraestrutura.persistencia;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import com.mysql.cj.jdbc.MysqlDataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class MigracoesBibliotecaMysqlIT {
    private static MysqlDataSource fonte;
    @BeforeAll
    static void prepararEsquema() throws Exception {
        var ambiente = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(ambiente.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(ambiente.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(ambiente.get("SCOA_TEST_USER"))) {
            throw new IllegalStateException("Integracao requer banco descartavel local exclusivo na porta 3308.");
        }
        fonte = new MysqlDataSource();
        fonte.setURL(ambiente.get("SCOA_TEST_URL"));
        fonte.setUser(ambiente.get("SCOA_TEST_USER"));
        fonte.setPassword(ambiente.get("SCOA_TEST_PASSWORD"));
        try (var conexao = fonte.getConnection()) {
            assertEquals("scoa_test", conexao.getCatalog());
        }
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.execute("CREATE TABLE tabela_preexistente (id INT NOT NULL PRIMARY KEY)");
        }
        MigracoesBiblioteca.executar(fonte);
    }
    @BeforeEach
    void limparDados() throws Exception {
        try (var conexao = fonte.getConnection(); var comando = conexao.createStatement()) {
            comando.executeUpdate("DELETE FROM atendimento");
            comando.executeUpdate("DELETE FROM aviso");
            comando.executeUpdate("DELETE FROM renovacao");
            comando.executeUpdate("DELETE FROM multa");
            comando.executeUpdate("DELETE FROM reserva");
            comando.executeUpdate("DELETE FROM emprestimo");
            comando.executeUpdate("DELETE FROM autor_obra");
            comando.executeUpdate("DELETE FROM exemplar");
            comando.executeUpdate("DELETE FROM autor");
            comando.executeUpdate("DELETE FROM obra");
        }
    }
    @Test
    void instalaTabelasEReexecutaSemAlteracoes() throws Exception {
        assertEquals(0, MigracoesBiblioteca.configurar(fonte).migrate().migrationsExecuted);
        try (var conexao = fonte.getConnection(); var consulta = conexao.createStatement();
             var resultado = consulta.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name IN ('obra', 'autor', 'autor_obra', 'exemplar', 'emprestimo', 'reserva', 'multa', 'renovacao', 'aviso', 'atendimento')")) {
            resultado.next();
            assertEquals(10, resultado.getInt(1));
        }
        try (var conexao = fonte.getConnection(); var consulta = conexao.createStatement();
             var resultado = consulta.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'tabela_preexistente'")) {
            resultado.next();
            assertEquals(1, resultado.getInt(1));
        }
    }
    @Test
    void persisteFluxoDeAcervoECirculacao() {
        Obra obra = new RepositorioObrasMysql(fonte).cadastrar(1001, "Clean Architecture", 2017);
        Exemplar exemplar = new RepositorioExemplaresMysql(fonte).cadastrar("TOMBO-1", obra.id());
        var repositorioEmprestimos = new RepositorioEmprestimosMysql(fonte);
        Emprestimo emprestimo = repositorioEmprestimos.registrar(exemplar.id(), 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24));
        repositorioEmprestimos.atualizar(new Emprestimo(emprestimo.id(), exemplar.id(), 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24), LocalDate.of(2026, 1, 30)));
        Multa multa = new RepositorioMultasMysql(fonte).registrar(emprestimo.id(), 42L, new BigDecimal("6.00"), TipoMulta.ATRASO, LocalDate.of(2026, 1, 30));
        Renovacao renovacao = new RepositorioRenovacoesMysql(fonte).registrar(emprestimo.id(), LocalDate.of(2026, 1, 24), LocalDate.of(2026, 1, 31), LocalDate.of(2026, 1, 20));
        Aviso aviso = new RepositorioAvisosMysql(fonte).registrar(emprestimo.id(), 42L, LocalDate.of(2026, 1, 24), LocalDate.of(2026, 1, 22), "PENDENTE");
        assertAll(
            () -> assertTrue(obra.id() > 0),
            () -> assertEquals(LocalDate.of(2026, 1, 30), repositorioEmprestimos.consultar(emprestimo.id()).orElseThrow().dataDevolucaoReal()),
            () -> assertEquals(0, new BigDecimal("6.00").compareTo(new RepositorioMultasMysql(fonte).listarPorPessoa(42L).get(0).valor())),
            () -> assertEquals(1, new RepositorioRenovacoesMysql(fonte).listarPorEmprestimo(emprestimo.id()).size()),
            () -> assertEquals("PENDENTE", new RepositorioAvisosMysql(fonte).listarPorEmprestimo(emprestimo.id()).get(0).resultado()),
            () -> assertEquals(renovacao.dataNova(), LocalDate.of(2026, 1, 31)),
            () -> assertEquals(aviso.pessoaId(), 42L));
    }
    @Test
    void registraReservaEVinculoDeAutor() {
        Obra obra = new RepositorioObrasMysql(fonte).cadastrar(2002, "Refactoring", 1999);
        var repositorioAutores = new RepositorioAutoresMysql(fonte);
        Autor autor = repositorioAutores.cadastrar("Martin Fowler");
        repositorioAutores.vincular(autor.id(), obra.id());
        repositorioAutores.vincular(autor.id(), obra.id());
        Reserva reserva = new RepositorioReservasMysql(fonte).registrar(obra.id(), 55L, LocalDate.of(2026, 1, 15), "ATIVA");
        assertAll(
            () -> assertEquals(1, repositorioAutores.listarPorObra(obra.id()).size()),
            () -> assertEquals("Martin Fowler", repositorioAutores.listarPorObra(obra.id()).get(0).nome()),
            () -> assertEquals("ATIVA", new RepositorioReservasMysql(fonte).consultar(reserva.id()).orElseThrow().status()));
    }
    @Test
    void persisteAtendimentoDoEmprestimo() {
        Obra obra = new RepositorioObrasMysql(fonte).cadastrar(3003, "Domain Driven Design", 2003);
        Exemplar exemplar = new RepositorioExemplaresMysql(fonte).cadastrar("TOMBO-3", obra.id());
        Emprestimo emprestimo = new RepositorioEmprestimosMysql(fonte).registrar(exemplar.id(), 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24));
        var repositorioAtendimentos = new RepositorioAtendimentosMysql(fonte);
        Atendimento atendimento = repositorioAtendimentos.registrar(emprestimo.id(), 1L, LocalDate.of(2026, 1, 10));
        assertAll(
            () -> assertTrue(atendimento.id() > 0),
            () -> assertEquals(1L, repositorioAtendimentos.consultar(atendimento.id()).orElseThrow().atendenteId()),
            () -> assertEquals(1, repositorioAtendimentos.listarPorEmprestimo(emprestimo.id()).size()));
    }
}
