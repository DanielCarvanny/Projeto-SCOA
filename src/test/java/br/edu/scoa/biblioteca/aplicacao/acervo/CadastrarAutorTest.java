package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAutoresMemoria;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroAutor.*;
class CadastrarAutorTest {
    private final RepositorioAutores repositorio = new RepositorioAutoresMemoria();
    private final CadastrarAutor cadastrar = new CadastrarAutor(repositorio);
    @Test void cadastraAutorGerandoId() {
        Autor autor = cadastrar.executar("Machado de Assis");
        assertAll(() -> assertEquals(1, autor.id()),
            () -> assertEquals("Machado de Assis", autor.nome()),
            () -> assertEquals(autor, repositorio.consultar(autor.id()).orElseThrow()));
    }
    @Test void permiteNomesRepetidos() {
        Autor primeiro = cadastrar.executar("Machado de Assis");
        Autor segundo = cadastrar.executar("Machado de Assis");
        assertNotEquals(primeiro.id(), segundo.id());
        assertEquals(2, repositorio.listar().size());
    }
    @Test void recusaNomeVazio() {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar("   "));
        assertTrue(repositorio.listar().isEmpty());
    }
    @Test void recusaNomeNulo() {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar(null));
        assertTrue(repositorio.listar().isEmpty());
    }
    private void assertErro(ErroCadastroAutor esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(CadastroAutorException.class, acao::run).codigo());
    }
}