package br.edu.scoa.financeiro.aplicacao.cobrancas;

public interface AcessoRegistrarDocumentoCobranca {
    boolean podeRegistrarDocumento(long usuarioId, long pessoaId);
}
