package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Pagamento;

public interface RepositorioPagamentos {
    Pagamento salvar(long usuarioId, Pagamento pagamento);
}
