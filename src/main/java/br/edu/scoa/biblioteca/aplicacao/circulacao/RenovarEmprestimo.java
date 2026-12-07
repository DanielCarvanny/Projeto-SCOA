package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.time.Clock;
import java.time.LocalDate;
public final class RenovarEmprestimo {
    private static final int LIMITE = 2;
    private final RepositorioEmprestimos emprestimos;
    private final RepositorioRenovacoes renovacoes;
    private final RepositorioExemplares exemplares;
    private final RepositorioReservas reservas;
    private final int diasPorRenovacao;
    private final Clock relogio;
    public RenovarEmprestimo(RepositorioEmprestimos emprestimos, RepositorioRenovacoes renovacoes, RepositorioExemplares exemplares, RepositorioReservas reservas, int diasPorRenovacao, Clock relogio) {
        this.emprestimos = emprestimos;
        this.renovacoes = renovacoes;
        this.exemplares = exemplares;
        this.reservas = reservas;
        this.diasPorRenovacao = diasPorRenovacao;
        this.relogio = relogio;
    }
    public Renovacao executar(long emprestimoId) {
        if (emprestimoId <= 0) throw new RenovacaoException(ErroRenovacao.ENTRADA_INVALIDA);
        Emprestimo emprestimo = emprestimos.consultar(emprestimoId).orElseThrow(
                () -> new RenovacaoException(ErroRenovacao.EMPRESTIMO_NAO_ENCONTRADO));
        if (emprestimo.dataDevolucaoReal() != null) throw new RenovacaoException(ErroRenovacao.EMPRESTIMO_JA_DEVOLVIDO);
        if (renovacoes.listarPorEmprestimo(emprestimoId).size() >= LIMITE) throw new RenovacaoException(ErroRenovacao.LIMITE_DE_RENOVACOES);
        Exemplar exemplar = exemplares.consultar(emprestimo.exemplarId()).orElseThrow(
                () -> new RenovacaoException(ErroRenovacao.EMPRESTIMO_NAO_ENCONTRADO));
        if (reservaDeOutraPessoa(exemplar.obraId(), emprestimo.pessoaId())) throw new RenovacaoException(ErroRenovacao.RESERVA_DE_OUTRA_PESSOA);
        LocalDate anterior = emprestimo.dataDevolucao();
        LocalDate nova = anterior.plusDays(diasPorRenovacao);
        emprestimos.atualizar(new Emprestimo(emprestimo.id(), emprestimo.exemplarId(), emprestimo.pessoaId(), emprestimo.dataEmprestimo(), nova, emprestimo.dataDevolucaoReal()));
        return renovacoes.registrar(emprestimoId, anterior, nova, LocalDate.now(relogio));
    }
    private boolean reservaDeOutraPessoa(long obraId, long pessoaId) {
        for (Reserva reserva : reservas.listar()) {
            if (reserva.obraId() == obraId && "ATIVA".equals(reserva.status()) && reserva.pessoaId() != pessoaId) return true;
        }
        return false;
    }
}