package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import java.util.Optional;

public interface RepositorioCobrancaPorId {
    Optional<Cobranca> consultar(long cobrancaId);
}
