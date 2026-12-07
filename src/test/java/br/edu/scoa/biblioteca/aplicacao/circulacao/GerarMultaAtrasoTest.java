package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioMultasMemoria;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import static org.junit.jupiter.api.Assertions.*;
import static br.edu.scoa.biblioteca.aplicacao.circulacao.ErroMulta.*;
class GerarMultaAtrasoTest {
    private final RepositorioMultas multas = new RepositorioMultasMemoria();
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 2, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final GerarMultaAtraso gerar = new GerarMultaAtraso(multas, emprestimos, new BigDecimal("1.00"), relogio);
    private long emprestimoDevolvidoEm(LocalDate prevista, LocalDate real) {
        Emprestimo base = emprestimos.registrar(1L, 42L, LocalDate.of(2026, 1, 10), prevista);
        emprestimos.atualizar(new Emprestimo(base.id(), base.exemplarId(), base.pessoaId(), base.dataEmprestimo(), base.dataDevolucao(), real));
        return base.id();
    }
    @Test void geraMultaDeAtrasoCalculandoDiasVezesTaxa() {
        long id = emprestimoDevolvidoEm(LocalDate.of(2026, 1, 24), LocalDate.of(2026, 1, 30));
        Multa multa = gerar.executar(id);
        assertAll(() -> assertEquals(TipoMulta.ATRASO, multa.tipo()),
            () -> assertEquals(42, multa.pessoaId()),
            () -> assertEquals(0, multa.valor().compareTo(new BigDecimal("6.00"))),
            () -> assertEquals(LocalDate.of(2026, 2, 1), multa.data()));
    }
    @Test void recusaEmprestimoSemAtraso() {
        long id = emprestimoDevolvidoEm(LocalDate.of(2026, 1, 24), LocalDate.of(2026, 1, 20));
        assertErro(EMPRESTIMO_SEM_ATRASO, () -> gerar.executar(id));
    }
    @Test void recusaEmprestimoNaoDevolvido() {
        Emprestimo aberto = emprestimos.registrar(1L, 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24));
        assertErro(EMPRESTIMO_SEM_ATRASO, () -> gerar.executar(aberto.id()));
    }
    @Test void recusaEmprestimoInexistente() {
        assertErro(EMPRESTIMO_NAO_ENCONTRADO, () -> gerar.executar(999));
    }
    private void assertErro(ErroMulta esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(MultaException.class, acao::run).codigo());
    }
}