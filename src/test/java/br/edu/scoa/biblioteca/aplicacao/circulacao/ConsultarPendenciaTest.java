package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Pendencia;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioMultasMemoria;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import static org.junit.jupiter.api.Assertions.*;
class ConsultarPendenciaTest {
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final RepositorioMultas multas = new RepositorioMultasMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 2, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final ConsultarPendencia consultar = new ConsultarPendencia(emprestimos, multas, relogio);
    @Test void acusaPendenciaComAtrasoEMulta() {
        emprestimos.registrar(10L, 42L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15));
        multas.registrar(1L, 42L, new BigDecimal("6.00"), TipoMulta.ATRASO, LocalDate.of(2026, 1, 20));
        Pendencia pendencia = consultar.executar(42L);
        assertAll(() -> assertEquals(42L, pendencia.pessoaId()),
            () -> assertEquals(1, pendencia.emprestimosEmAtraso()),
            () -> assertEquals(0, pendencia.totalMultas().compareTo(new BigDecimal("6.00"))),
            () -> assertTrue(pendencia.temPendencia()));
    }
    @Test void naoAcusaPendenciaQuandoNaoHaNada() {
        Pendencia pendencia = consultar.executar(77L);
        assertAll(() -> assertEquals(0, pendencia.emprestimosEmAtraso()),
            () -> assertEquals(0, pendencia.totalMultas().compareTo(BigDecimal.ZERO)),
            () -> assertFalse(pendencia.temPendencia()));
    }
    @Test void naoContaEmprestimoDevolvidoComoAtraso() {
        Emprestimo aberto = emprestimos.registrar(10L, 55L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15));
        emprestimos.atualizar(new Emprestimo(aberto.id(), aberto.exemplarId(), aberto.pessoaId(), aberto.dataEmprestimo(), aberto.dataDevolucao(), LocalDate.of(2026, 1, 14)));
        Pendencia pendencia = consultar.executar(55L);
        assertFalse(pendencia.temPendencia());
    }
}
