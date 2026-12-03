package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAutoresMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroAutor.*;
class VincularAutorObraTest {
    private final RepositorioAutores autores = new RepositorioAutoresMemoria();
    private final RepositorioObras obras = new RepositorioObrasMemoria();
    private final VincularAutorObra vincular = new VincularAutorObra(autores, obras);
    private final Autor autor = autores.cadastrar("Machado de Assis");
    private final Obra obra = obras.cadastrar(1, "Dom Casmurro", 1899);
    @Test void vinculaAutorAObraEListaPorObra() {
        vincular.executar(autor.id(), obra.id());
        List<Autor> daObra = autores.listarPorObra(obra.id());
        assertEquals(1, daObra.size());
        assertEquals(autor, daObra.get(0));
    }
    @Test void permiteVariosAutoresNaMesmaObra() {
        Autor outro = autores.cadastrar("Eca de Queiros");
        vincular.executar(autor.id(), obra.id());
        vincular.executar(outro.id(), obra.id());
        assertEquals(2, autores.listarPorObra(obra.id()).size());
    }
    @Test void vinculoDuplicadoNaoDuplicaNaLista() {
        vincular.executar(autor.id(), obra.id());
        vincular.executar(autor.id(), obra.id());
        assertEquals(1, autores.listarPorObra(obra.id()).size());
    }
    @Test void recusaAutorInexistente() {
        assertErro(AUTOR_NAO_ENCONTRADO, () -> vincular.executar(999, obra.id()));
    }
    @Test void recusaObraInexistente() {
        assertErro(OBRA_NAO_ENCONTRADA, () -> vincular.executar(autor.id(), 999));
    }
    @ParameterizedTest @ValueSource(longs = {0, -1})
    void recusaIdsInvalidos(long id) {
        assertErro(ENTRADA_INVALIDA, () -> vincular.executar(id, obra.id()));
    }
    private void assertErro(ErroCadastroAutor esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(CadastroAutorException.class, acao::run).codigo());
    }
}