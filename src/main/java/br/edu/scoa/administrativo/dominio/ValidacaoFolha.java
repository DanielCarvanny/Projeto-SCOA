package br.edu.scoa.administrativo.dominio;

import java.time.Instant;
import java.util.Objects;

/** Registro imutável da validação do cálculo ativo de uma competência. */
public record ValidacaoFolha(long id, CompetenciaFolha competencia, long calculoId, int versaoCalculo,
                             long validadorId, Instant instanteUtc, String origem, String operacaoId) {
    public ValidacaoFolha {
        if (id < 0 || calculoId <= 0 || versaoCalculo <= 0 || validadorId <= 0)
            throw new IllegalArgumentException("Validação de folha inválida.");
        Objects.requireNonNull(competencia, "Competência obrigatória.");
        Objects.requireNonNull(instanteUtc, "Instante UTC obrigatório.");
        origem = ParametroRemuneratorio.texto(origem, "Origem");
        operacaoId = ParametroRemuneratorio.operacao(operacaoId);
    }
}
