package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.infraestrutura.memoria.ProvedorIdentidadeSimulado;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAtendimentosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.circulacao.ErroAtendimento.*;
class RegistrarAtendimentoTest {
    private final RepositorioAtendimentos atendimentos = new RepositorioAtendimentosMemoria();
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final ProvedorIdentidadeSimulado identidade = new ProvedorIdentidadeSimulado(Set.of(1L));
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 2, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final RegistrarAtendimento registrar = new RegistrarAtendimento(atendimentos, emprestimos, identidade, relogio);
    private final Emprestimo emprestimo = emprestimos.registrar(10L, 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24));
    @Test void registraAtendenteAutorizado() {
        Atendimento atendimento = registrar.executar(emprestimo.id(), 1L);
        assertAll(() -> assertEquals(emprestimo.id(), atendimento.emprestimoId()),
            () -> assertEquals(1L, atendimento.atendenteId()),
            () -> assertEquals(LocalDate.of(2026, 2, 1), atendimento.data()),
            () -> assertEquals(1, atendimentos.listarPorEmprestimo(emprestimo.id()).size()));
    }
    @Test void recusaAtendenteSemAutorizacao() {
        assertEquals(ATENDENTE_NAO_AUTORIZADO, assertThrows(AtendimentoException.class, () -> registrar.executar(emprestimo.id(), 99L)).codigo());
    }
    @Test void recusaEmprestimoInexistente() {
        assertEquals(EMPRESTIMO_NAO_ENCONTRADO, assertThrows(AtendimentoException.class, () -> registrar.executar(999L, 1L)).codigo());
    }
    @Test void recusaEntradaInvalida() {
        assertEquals(ENTRADA_INVALIDA, assertThrows(AtendimentoException.class, () -> registrar.executar(0L, 1L)).codigo());
    }
}
