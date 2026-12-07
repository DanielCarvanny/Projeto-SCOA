package br.edu.scoa.almoxarifado.dominio;

import java.time.Instant;

public record TransferenciaBem(long id, long bemId, long setorOrigemId, long setorDestinoId,
                               long usuarioAutorId, Instant instanteUtc, String origem, String operacaoId) {
    public TransferenciaBem {
        origem = BemPatrimonial.normalizar(origem, 120, "origem");
        operacaoId = BemPatrimonial.normalizar(operacaoId, 97, "operacaoId");
        if (id < 0 || bemId <= 0 || setorOrigemId <= 0 || setorDestinoId <= 0
                || setorOrigemId == setorDestinoId || usuarioAutorId <= 0 || instanteUtc == null) {
            throw new IllegalArgumentException("Transferência inválida: setores de origem e destino devem ser diferentes.");
        }
    }
}
