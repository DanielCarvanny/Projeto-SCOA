package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioExemplaresMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioRenovacoesMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioReservasMemoria;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.circulacao.ErroRenovacao.*;
class RenovarEmprestimoTest {
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final RepositorioRenovacoes renovacoes = new RepositorioRenovacoesMemoria();
    private final RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
    private final RepositorioReservas reservas = new RepositorioReservasMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 2, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final RenovarEmprestimo renovar = new RenovarEmprestimo(emprestimos, renovacoes, exemplares, reservas, 7, relogio);
    private final Exemplar exemplar = exemplares.cadastrar("T-1", 10L);
    private final Emprestimo emprestimo = emprestimos.registrar(exemplar.id(), 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24));
    @Test void renovaAvancandoPrazoERegistrandoRenovacao() {
        Renovacao renovacao = renovar.executar(emprestimo.id());
        assertAll(() -> assertEquals(LocalDate.of(2026, 1, 24), renovacao.dataAnterior()),
            () -> assertEquals(LocalDate.of(2026, 1, 31), renovacao.dataNova()),
            () -> assertEquals(LocalDate.of(2026, 2, 1), renovacao.dataRenovacao()),
            () -> assertEquals(LocalDate.of(2026, 1, 31), emprestimos.consultar(emprestimo.id()).orElseThrow().dataDevolucao()),
            () -> assertEquals(1, renovacoes.listarPorEmprestimo(emprestimo.id()).size()));
    }
    @Test void permiteDuasRenovacoesEBloqueiaATerceira() {
        renovar.executar(emprestimo.id());
        renovar.executar(emprestimo.id());
        assertEquals(LIMITE_DE_RENOVACOES, assertThrows(RenovacaoException.class, () -> renovar.executar(emprestimo.id())).codigo());
    }
    @Test void bloqueiaQuandoHaReservaDeOutraPessoa() {
        reservas.registrar(10L, 99L, LocalDate.of(2026, 1, 15), "ATIVA");
        assertEquals(RESERVA_DE_OUTRA_PESSOA, assertThrows(RenovacaoException.class, () -> renovar.executar(emprestimo.id())).codigo());
    }
    @Test void naoBloqueiaQuandoReservaEhDaMesmaPessoa() {
        reservas.registrar(10L, 42L, LocalDate.of(2026, 1, 15), "ATIVA");
        Renovacao renovacao = renovar.executar(emprestimo.id());
        assertEquals(LocalDate.of(2026, 1, 31), renovacao.dataNova());
    }
    @Test void recusaEmprestimoJaDevolvido() {
        emprestimos.atualizar(new Emprestimo(emprestimo.id(), emprestimo.exemplarId(), emprestimo.pessoaId(), emprestimo.dataEmprestimo(), emprestimo.dataDevolucao(), LocalDate.of(2026, 1, 20)));
        assertEquals(EMPRESTIMO_JA_DEVOLVIDO, assertThrows(RenovacaoException.class, () -> renovar.executar(emprestimo.id())).codigo());
    }
    @Test void recusaEmprestimoInexistente() {
        assertEquals(EMPRESTIMO_NAO_ENCONTRADO, assertThrows(RenovacaoException.class, () -> renovar.executar(999)).codigo());
    }
}