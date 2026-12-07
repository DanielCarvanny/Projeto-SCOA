package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAvisosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class GerarAvisosTest {
    private final RepositorioAvisos avisos = new RepositorioAvisosMemoria();
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 2, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final GerarAvisos gerar = new GerarAvisos(avisos, emprestimos, 3, relogio);
    @Test void geraAvisoApenasParaEmprestimosAVencerDentroDaAntecedencia() {
        emprestimos.registrar(1L, 42L, LocalDate.of(2026, 1, 25), LocalDate.of(2026, 2, 3));
        emprestimos.registrar(2L, 43L, LocalDate.of(2026, 1, 25), LocalDate.of(2026, 2, 10));
        emprestimos.registrar(3L, 44L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 20));
        List<Aviso> gerados = gerar.executar();
        assertAll(() -> assertEquals(1, gerados.size()),
            () -> assertEquals(1L, gerados.get(0).emprestimoId()),
            () -> assertEquals(42, gerados.get(0).pessoaId()),
            () -> assertEquals(LocalDate.of(2026, 2, 3), gerados.get(0).dataVencimento()),
            () -> assertEquals(LocalDate.of(2026, 2, 1), gerados.get(0).dataAviso()),
            () -> assertEquals("PENDENTE", gerados.get(0).resultado()));
    }
    @Test void naoGeraAvisoParaEmprestimoDevolvido() {
        Emprestimo e = emprestimos.registrar(1L, 42L, LocalDate.of(2026, 1, 25), LocalDate.of(2026, 2, 3));
        emprestimos.atualizar(new Emprestimo(e.id(), e.exemplarId(), e.pessoaId(), e.dataEmprestimo(), e.dataDevolucao(), LocalDate.of(2026, 1, 30)));
        assertEquals(0, gerar.executar().size());
    }
    @Test void naoDuplicaAvisoDoMesmoEmprestimo() {
        emprestimos.registrar(1L, 42L, LocalDate.of(2026, 1, 25), LocalDate.of(2026, 2, 3));
        gerar.executar();
        List<Aviso> segunda = gerar.executar();
        assertAll(() -> assertEquals(0, segunda.size()),
            () -> assertEquals(1, avisos.listar().size()));
    }
}