package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.time.Clock;
import java.time.LocalDate;
public final class RealizarEmprestimo {
    private final RepositorioEmprestimos emprestimos;
    private final RepositorioExemplares exemplares;
    private final Clock relogio;
    public RealizarEmprestimo(RepositorioEmprestimos emprestimos, RepositorioExemplares exemplares, Clock relogio) {
        this.emprestimos = emprestimos;
        this.exemplares = exemplares;
        this.relogio = relogio;
    }
    public Emprestimo executar(long exemplarId, long pessoaId, int diasPrazo) {
        if (exemplarId <= 0 || pessoaId <= 0 || diasPrazo <= 0) {
            throw new EmprestimoException(ErroEmprestimo.ENTRADA_INVALIDA);
        }
        Exemplar exemplar = exemplares.consultar(exemplarId).orElseThrow(
                () -> new EmprestimoException(ErroEmprestimo.EXEMPLAR_NAO_ENCONTRADO));
        if (!exemplar.disponivel()) {
            throw new EmprestimoException(ErroEmprestimo.EXEMPLAR_INDISPONIVEL);
        }
        LocalDate dataEmprestimo = LocalDate.now(relogio);
        LocalDate dataDevolucao = dataEmprestimo.plusDays(diasPrazo);
        Emprestimo emprestimo = emprestimos.registrar(exemplarId, pessoaId, dataEmprestimo, dataDevolucao);
        exemplares.atualizar(new Exemplar(exemplar.id(), exemplar.numeroTombo(), false, exemplar.obraId()));
        return emprestimo;
    }
}