package br.edu.scoa.biblioteca.dominio.circulacao;
import java.time.LocalDate;
public record Renovacao(long id, long emprestimoId, LocalDate dataAnterior, LocalDate dataNova, LocalDate dataRenovacao) {}