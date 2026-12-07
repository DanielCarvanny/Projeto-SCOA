package br.edu.scoa.administrativo.aplicacao;

import java.time.Instant;
import java.util.Objects;

/** Auditoria da entrega de um retorno estruturado da folha. */
public record EmissaoFolha(long id, long validacaoId, Tipo tipo, Long funcionarioId,
                           long autorId, Instant instanteUtc, String origem, String operacaoId) {
    public enum Tipo { CONSOLIDADO, DEMONSTRATIVO }

    public EmissaoFolha {
        if (id <= 0 || validacaoId <= 0 || autorId <= 0) throw new IllegalArgumentException("Emissão de folha inválida.");
        Objects.requireNonNull(tipo);
        Objects.requireNonNull(instanteUtc);
        origem = br.edu.scoa.administrativo.dominio.ParametroRemuneratorio.texto(origem, "Origem");
        operacaoId = br.edu.scoa.administrativo.dominio.ParametroRemuneratorio.operacao(operacaoId);
        if ((tipo == Tipo.DEMONSTRATIVO) != (funcionarioId != null)) throw new IllegalArgumentException("Destino da emissão inválido.");
    }
}
