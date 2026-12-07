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
class RegistrarMultaDanoTest {
    private final RepositorioMultas multas = new RepositorioMultasMemoria();
    private final RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
    private final Clock relogio = Clock.fixed(LocalDate.of(2026, 2, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
    private final RegistrarMultaDano registrar = new RegistrarMultaDano(multas, emprestimos, relogio);
    private final Emprestimo emprestimo = emprestimos.registrar(1L, 42L, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 24));
    @Test void registraMultaDeDanoComValorInformado() {
        Multa multa = registrar.executar(emprestimo.id(), new BigDecimal("50.00"));
        assertAll(() -> assertEquals(TipoMulta.DANO, multa.tipo()),
            () -> assertEquals(42, multa.pessoaId()),
            () -> assertEquals(0, multa.valor().compareTo(new BigDecimal("50.00"))),
            () -> assertEquals(1, multas.listarPorPessoa(42).size()));
    }
    @Test void recusaValorZeroOuNegativo() {
        assertErro(ENTRADA_INVALIDA, () -> registrar.executar(emprestimo.id(), new BigDecimal("0")));
        assertErro(ENTRADA_INVALIDA, () -> registrar.executar(emprestimo.id(), new BigDecimal("-5")));
    }
    @Test void recusaEmprestimoInexistente() {
        assertErro(EMPRESTIMO_NAO_ENCONTRADO, () -> registrar.executar(999, new BigDecimal("50")));
    }
    private void assertErro(ErroMulta esperado, Runnable acao) {
        assertEquals(esperado, assertThrows(MultaException.class, acao::run).codigo());
    }
}