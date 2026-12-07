package br.edu.scoa.biblioteca.dominio.circulacao;
import java.math.BigDecimal;
public record Pendencia(long pessoaId, int emprestimosEmAtraso, BigDecimal totalMultas, boolean temPendencia) {}
