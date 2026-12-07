package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.time.Clock;
import java.time.LocalDate;
public final class RegistrarDevolucao {
    private final RepositorioEmprestimos emprestimos;
    private final RepositorioExemplares exemplares;
    private final Clock relogio;
    public RegistrarDevolucao(RepositorioEmprestimos emprestimos, RepositorioExemplares exemplares, Clock relogio) {
        this.emprestimos = emprestimos;
        this.exemplares = exemplares;
        this.relogio = relogio;
    }
    public Emprestimo executar(long emprestimoId) {
        if (emprestimoId <= 0) {
            throw new EmprestimoException(ErroEmprestimo.ENTRADA_INVALIDA);
        }
        Emprestimo emprestimo = emprestimos.consultar(emprestimoId).orElseThrow(
                () -> new EmprestimoException(ErroEmprestimo.EMPRESTIMO_NAO_ENCONTRADO));
        if (emprestimo.dataDevolucaoReal() != null) {
            throw new EmprestimoException(ErroEmprestimo.EMPRESTIMO_JA_DEVOLVIDO);
        }
        Exemplar exemplar = exemplares.consultar(emprestimo.exemplarId()).orElseThrow(
                () -> new EmprestimoException(ErroEmprestimo.EXEMPLAR_NAO_ENCONTRADO));
        LocalDate hoje = LocalDate.now(relogio);
        Emprestimo devolvido = new Emprestimo(emprestimo.id(), emprestimo.exemplarId(), emprestimo.pessoaId(), emprestimo.dataEmprestimo(), emprestimo.dataDevolucao(), hoje);
        emprestimos.atualizar(devolvido);
        exemplares.atualizar(new Exemplar(exemplar.id(), exemplar.numeroTombo(), true, exemplar.obraId()));
        return devolvido;
    }
}