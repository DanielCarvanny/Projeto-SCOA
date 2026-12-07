package br.edu.scoa.biblioteca.dominio.circulacao;
import java.math.BigDecimal;
import java.time.LocalDate;
public record Multa(long id, long emprestimoId, long pessoaId, BigDecimal valor, TipoMulta tipo, LocalDate data) {}