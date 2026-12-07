package br.edu.scoa.academico.aplicacao.rematriculas;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Consulta acadêmica. Recebe o pessoaId já resolvido pelo caso de uso autenticado. */
public final class AvaliarImpedimentosRematricula {
    public enum Origem { FINANCEIRO, BIBLIOTECA }
    public enum Situacao { ATIVO, REGULARIZADO }

    public record Impedimento(String origemId, Situacao situacao, String motivo, Instant atualizadoEm) {
        public Impedimento {
            if (origemId == null || origemId.isBlank() || motivo == null || motivo.isBlank()) {
                throw new IllegalArgumentException("Identificador e motivo do impedimento são obrigatórios.");
            }
            Objects.requireNonNull(situacao);
            Objects.requireNonNull(atualizadoEm);
        }
    }

    @FunctionalInterface
    public interface Consulta {
        /** Lista vazia indica consulta concluída sem registros. Indisponibilidade é sinalizada por exceção. */
        List<Impedimento> consultar(long pessoaId) throws Indisponivel;
    }

    public static final class Indisponivel extends Exception {
        public Indisponivel(Throwable causa) {
            super(causa);
        }
    }

    public record ResultadoOrigem(Origem origem, boolean disponivel, List<Impedimento> impedimentos) {
        public ResultadoOrigem {
            impedimentos = List.copyOf(impedimentos);
        }

        public boolean permiteRematricula() {
            return disponivel && impedimentos.stream().noneMatch(item -> item.situacao() == Situacao.ATIVO);
        }
    }

    public record Resultado(ResultadoOrigem financeiro, ResultadoOrigem biblioteca) {
        public boolean permiteRematricula() {
            return financeiro.permiteRematricula() && biblioteca.permiteRematricula();
        }
    }

    private final Consulta financeiro;
    private final Consulta biblioteca;

    public AvaliarImpedimentosRematricula(Consulta financeiro, Consulta biblioteca) {
        this.financeiro = Objects.requireNonNull(financeiro);
        this.biblioteca = Objects.requireNonNull(biblioteca);
    }

    public Resultado avaliar(long pessoaId) {
        if (pessoaId <= 0) throw new IllegalArgumentException("Identificador da pessoa inválido.");
        return new Resultado(consultar(Origem.FINANCEIRO, financeiro, pessoaId),
                consultar(Origem.BIBLIOTECA, biblioteca, pessoaId));
    }

    private static ResultadoOrigem consultar(Origem origem, Consulta consulta, long pessoaId) {
        try {
            return new ResultadoOrigem(origem, true, consulta.consultar(pessoaId));
        } catch (Indisponivel falha) {
            return new ResultadoOrigem(origem, false, List.of());
        }
    }
}