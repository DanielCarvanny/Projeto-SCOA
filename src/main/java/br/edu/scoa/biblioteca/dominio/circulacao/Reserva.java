package br.edu.scoa.biblioteca.dominio.circulacao;
import java.time.LocalDate;
public record Reserva(long id, long obraId, long pessoaId, LocalDate dataReserva, String status) {}