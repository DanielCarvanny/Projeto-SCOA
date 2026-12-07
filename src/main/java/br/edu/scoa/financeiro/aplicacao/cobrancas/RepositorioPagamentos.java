package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import java.util.List;
import java.util.Optional;

public interface RepositorioPagamentos {
    Optional<Cobranca> consultarCobranca(long cobrancaId);
    List<Pagamento> listarPorCobranca(long cobrancaId);
    Pagamento salvar(long usuarioId, Pagamento pagamento);
}
