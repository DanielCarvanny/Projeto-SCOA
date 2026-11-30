package br.edu.scoa.biblioteca.aplicacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioExemplaresMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroExemplar.*;
class CadastrarExemplarTest {
    private final RepositorioObras obras = new RepositorioObrasMemoria();
    private final RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
    private final CadastrarExemplar cadastrar = new CadastrarExemplar(exemplares, obras);
    private final Obra obra = obras.cadastrar(1, "Dom Casmurro", 1899);
    @Test void cadastraExemplarDisponivelVinculadoAObra() {
        Exemplar exemplar = cadastrar.executar("T001", obra.id());
        assertAll(() -> assertEquals(1, exemplar.id()),
            () -> assertEquals("T001", exemplar.numeroTombo()),
            () -> assertTrue(exemplar.disponivel()),
            () -> assertEquals(obra.id(), exemplar.obraId()),
            () -> assertEquals(exemplar, exemplares.consultar(exemplar.id()).orElseThrow()));
    }
    @Test void recusaExemplarDeObraInexistenteSemGravar() {
        assertErro(OBRA_NAO_ENCONTRADA, () -> cadastrar.executar("T001", 999));
        assertTrue(exemplares.listar().isEmpty());
    }
    @Test void recusaTomboDuplicadoSemAlterarAnterior() {
        Exemplar original = cadastrar.executar("T001", obra.id());
        assertErro(TOMBO_JA_CADASTRADO, () -> cadastrar.executar("T001", obra.id()));
        assertEquals(original, exemplares.consultarPorTombo("T001").orElseThrow());
        assertEquals(1, exemplares.listar().size());
    }
    @ParameterizedTest @ValueSource(longs = {0, -1})
    void recusaObraIdInvalido(long obraId) {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar("T001", obraId));
        assertTrue(exemplares.listar().isEmpty());
    }
    @Test void recusaTomboVazio() {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar("   ", obra.id()));
        assertTrue(exemplares.listar().isEmpty());
    }
    @Test void recusaTomboNulo() {
        assertErro(ENTRADA_INVALIDA, () -> cadastrar.executar(null, obra.id()));
        assertTrue(exemplares.listar().isEmpty());
    }
    private void assertErro(ErroCadastroExemplar esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(CadastroExemplarException.class, acao::run).codigo());
    }
}