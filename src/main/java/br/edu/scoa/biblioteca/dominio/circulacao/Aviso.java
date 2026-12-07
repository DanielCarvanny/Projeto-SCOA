package br.edu.scoa.biblioteca.dominio.circulacao;
import java.time.LocalDate;
public record Aviso(long id, long emprestimoId, long pessoaId, LocalDate dataVencimento, LocalDate dataAviso, String resultado) {}