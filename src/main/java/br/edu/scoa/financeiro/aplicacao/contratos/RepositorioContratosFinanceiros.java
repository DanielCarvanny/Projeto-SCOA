package br.edu.scoa.financeiro.aplicacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import java.util.Optional;

public interface RepositorioContratosFinanceiros {
    ContratoFinanceiro salvar(long usuarioId, ContratoFinanceiro contrato);
    Optional<ContratoFinanceiro> consultar(long contratoId);
}
