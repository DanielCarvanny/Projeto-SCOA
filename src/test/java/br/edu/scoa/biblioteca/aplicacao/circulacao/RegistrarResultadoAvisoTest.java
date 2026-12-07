package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAvisosMemoria;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.circulacao.ErroAviso.*;
class RegistrarResultadoAvisoTest {
    private final RepositorioAvisos avisos = new RepositorioAvisosMemoria();
    private final RegistrarResultadoAviso registrar = new RegistrarResultadoAviso(avisos);
    private final Aviso aviso = avisos.registrar(1L, 42L, LocalDate.of(2026, 2, 3), LocalDate.of(2026, 2, 1), "PENDENTE");
    @Test void registraResultadoNoAviso() {
        Aviso atualizado = registrar.executar(aviso.id(), "AVISADO");
        assertAll(() -> assertEquals("AVISADO", atualizado.resultado()),
            () -> assertEquals(aviso.id(), atualizado.id()),
            () -> assertEquals("AVISADO", avisos.consultar(aviso.id()).orElseThrow().resultado()));
    }
    @Test void recusaResultadoVazio() {
        assertEquals(ENTRADA_INVALIDA, assertThrows(AvisoException.class, () -> registrar.executar(aviso.id(), "   ")).codigo());
    }
    @Test void recusaAvisoInexistente() {
        assertEquals(AVISO_NAO_ENCONTRADO, assertThrows(AvisoException.class, () -> registrar.executar(999, "AVISADO")).codigo());
    }
}