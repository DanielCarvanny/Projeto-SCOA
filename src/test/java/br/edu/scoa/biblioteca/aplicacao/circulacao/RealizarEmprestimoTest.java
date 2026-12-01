package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioExemplaresMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.circulacao.ErroEmprestimo.*;
class RealizarEmprestimoTest {
    private final RepositorioObras obras = new RepositorioObrasMemoria();
    private final RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 1, 10).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final RealizarEmprestimo realizar = new RealizarEmprestimo(emprestimos, exemplares, relogio);
    private final Obra obra = obras.cadastrar(1, "Dom Casmurro", 1899);
    private final Exemplar exemplar = exemplares.cadastrar("T001", obra.id());
    @Test void realizaEmprestimoEMarcaExemplarIndisponivel() {
        Emprestimo emprestimo = realizar.executar(exemplar.id(), 42, 14);
        assertAll(() -> assertEquals(1, emprestimo.id()),
            () -> assertEquals(exemplar.id(), emprestimo.exemplarId()),
            () -> assertEquals(42, emprestimo.pessoaId()),
            () -> assertEquals(LocalDate.of(2026, 1, 10), emprestimo.dataEmprestimo()),
            () -> assertEquals(LocalDate.of(2026, 1, 24), emprestimo.dataDevolucao()),
            () -> assertNull(emprestimo.dataDevolucaoReal()),
            () -> assertFalse(exemplares.consultar(exemplar.id()).orElseThrow().disponivel()));
    }
    @Test void recusaExemplarInexistente() {
        assertErro(EXEMPLAR_NAO_ENCONTRADO, () -> realizar.executar(999, 42, 14));
        assertTrue(emprestimos.listar().isEmpty());
    }
    @Test void recusaExemplarIndisponivelSemSegundoEmprestimo() {
        realizar.executar(exemplar.id(), 42, 14);
        assertErro(EXEMPLAR_INDISPONIVEL, () -> realizar.executar(exemplar.id(), 43, 14));
        assertEquals(1, emprestimos.listar().size());
    }
    @ParameterizedTest @ValueSource(ints = {0, -1})
    void recusaPrazoInvalido(int dias) {
        assertErro(ENTRADA_INVALIDA, () -> realizar.executar(exemplar.id(), 42, dias));
        assertTrue(emprestimos.listar().isEmpty());
    }
    private void assertErro(ErroEmprestimo esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(EmprestimoException.class, acao::run).codigo());
    }
}