package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.BemPatrimonial;
import br.edu.scoa.almoxarifado.dominio.TransferenciaBem;

import java.util.List;

public record BemPatrimonialComHistorico(BemPatrimonial bem, List<TransferenciaBem> transferencias) {
    public BemPatrimonialComHistorico {
        if (bem == null) throw new IllegalArgumentException("Bem patrimonial obrigatório.");
        transferencias = List.copyOf(transferencias);
    }

    /** Confere continuidade dos eventos e se o último destino corresponde ao setor atual persistido. */
    public boolean historicoConfereSetorAtual() {
        if (transferencias.isEmpty()) return true;
        for (int indice = 1; indice < transferencias.size(); indice++) {
            if (transferencias.get(indice - 1).setorDestinoId() != transferencias.get(indice).setorOrigemId()) {
                return false;
            }
        }
        return transferencias.getLast().setorDestinoId() == bem.setorId();
    }
}
