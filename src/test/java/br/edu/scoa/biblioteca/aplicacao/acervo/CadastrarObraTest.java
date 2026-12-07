package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroObra.*;
class CadastrarObraTest {
    private final RepositorioObras repositorio = new RepositorioObrasMemoria();
    private final CadastrarObra cadastrar = new CadastrarObra(repositorio);
    @Test void cadastraObraGerandoIdEPreservandoDados() {
        Obra obra = cadastrar.executar(1, "Dom Casmurro", 1899);
        assertAll(() -> assertEquals(1, obra.id()),
            () -> assertEquals(1, obra.codigo()),
            () -> assertEquals("Dom Casmurro", obra.titulo()),
            () -> assertEquals(1899, obra.anoPublicacao()),
            () -> assertEquals(obra, repositorio.consultar(obra.id()).orElseThrow()));
    }
    @Test void recusaCodigoDuplicadoSemAlterarAnterior() {
        Obra original = cadastrar.executar(1, "Dom Casmurro", 1899);
        assertErro(CODIGO_JA_CADASTRADO, () -> cadastrar.executar(1, "Memorias Postumas", 1881));
        assertEquals(original, repositorio.consultarPorCodigo(1).orElseThrow());
        assertEquals(1, repositorio.listar().size());
    }
    @ParameterizedTest @ValueSource(ints = {0, -1})
    void recusaCodigoInvalido(int codigo) {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar(codigo, "Titulo", 2000));
        assertTrue(repositorio.listar().isEmpty());
    }
    @ParameterizedTest @ValueSource(ints = {0, -1})
    void recusaAnoInvalido(int ano) {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar(1, "Titulo", ano));
        assertTrue(repositorio.listar().isEmpty());
    }
    @Test void recusaTituloVazio() {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar(1, "   ", 2000));
        assertTrue(repositorio.listar().isEmpty());
    }
    @Test void recusaTituloNulo() {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar(1, null, 2000));
        assertTrue(repositorio.listar().isEmpty());
    }
    private void assertErro(ErroCadastroObra esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(CadastroObraException.class, acao::run).codigo());
    }
}