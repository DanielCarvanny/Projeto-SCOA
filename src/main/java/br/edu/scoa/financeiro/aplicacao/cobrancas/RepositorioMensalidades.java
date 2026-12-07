package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;

public interface RepositorioMensalidades {
    Cobranca salvar(long usuarioId, Cobranca cobranca, MemoriaCalculoMensalidade memoria);
}
