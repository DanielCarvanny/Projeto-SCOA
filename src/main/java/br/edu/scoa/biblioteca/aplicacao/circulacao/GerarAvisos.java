package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
public final class GerarAvisos {
    private final RepositorioAvisos avisos;
    private final RepositorioEmprestimos emprestimos;
    private final int antecedenciaDias;
    private final Clock relogio;
    public GerarAvisos(RepositorioAvisos avisos, RepositorioEmprestimos emprestimos, int antecedenciaDias, Clock relogio) {
        this.avisos = avisos;
        this.emprestimos = emprestimos;
        this.antecedenciaDias = antecedenciaDias;
        this.relogio = relogio;
    }
    public List<Aviso> executar() {
        LocalDate hoje = LocalDate.now(relogio);
        LocalDate limite = hoje.plusDays(antecedenciaDias);
        List<Aviso> gerados = new ArrayList<>();
        for (Emprestimo emprestimo : emprestimos.listar()) {
            if (emprestimo.dataDevolucaoReal() != null) continue;
            LocalDate vencimento = emprestimo.dataDevolucao();
            if (vencimento.isBefore(hoje) || vencimento.isAfter(limite)) continue;
            if (!avisos.listarPorEmprestimo(emprestimo.id()).isEmpty()) continue;
            gerados.add(avisos.registrar(emprestimo.id(), emprestimo.pessoaId(), vencimento, hoje, "PENDENTE"));
        }
        return gerados;
    }
}