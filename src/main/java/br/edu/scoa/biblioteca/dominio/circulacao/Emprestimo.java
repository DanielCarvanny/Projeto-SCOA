package br.edu.scoa.biblioteca.dominio.circulacao;
import java.time.LocalDate;
public record Emprestimo(long id, long exemplarId, long pessoaId, LocalDate dataEmprestimo, LocalDate dataDevolucao, LocalDate dataDevolucaoReal) {}