package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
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
class RegistrarDevolucaoTest {
    private final RepositorioObras obras = new RepositorioObrasMemoria();
    private final RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 1, 10).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final RealizarEmprestimo realizar = new RealizarEmprestimo(emprestimos, exemplares, relogio);
    private final RegistrarDevolucao devolucao = new RegistrarDevolucao(emprestimos, exemplares, relogio);
    private final Obra obra = obras.cadastrar(1, "Dom Casmurro", 1899);
    private final long exemplarId = exemplares.cadastrar("T001", obra.id()).id();
    private final Emprestimo emprestimo = realizar.executar(exemplarId, 42, 14);
    @Test void registraDevolucaoELiberaExemplar() {
        Emprestimo devolvido = devolucao.executar(emprestimo.id());
        assertAll(() -> assertEquals(emprestimo.id(), devolvido.id()),
            () -> assertEquals(LocalDate.of(2026, 1, 10), devolvido.dataDevolucaoReal()),
            () -> assertTrue(exemplares.consultar(exemplarId).orElseThrow().disponivel()));
    }
    @Test void recusaEmprestimoInexistente() {
        assertErro(EMPRESTIMO_NAO_ENCONTRADO, () -> devolucao.executar(999));
    }
    @Test void recusaEmprestimoJaDevolvido() {
        devolucao.executar(emprestimo.id());
        assertErro(EMPRESTIMO_JA_DEVOLVIDO, () -> devolucao.executar(emprestimo.id()));
    }
    @ParameterizedTest @ValueSource(longs = {0, -1})
    void recusaIdInvalido(long id) {
        assertErro(ENTRADA_INVALIDA, () -> devolucao.executar(id));
    }
    private void assertErro(ErroEmprestimo esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(EmprestimoException.class, acao::run).codigo());
    }
}