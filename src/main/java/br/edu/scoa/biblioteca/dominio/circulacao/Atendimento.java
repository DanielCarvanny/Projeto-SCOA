package br.edu.scoa.biblioteca.dominio.circulacao;
import java.time.LocalDate;
public record Atendimento(long id, long emprestimoId, long atendenteId, LocalDate data) {}
