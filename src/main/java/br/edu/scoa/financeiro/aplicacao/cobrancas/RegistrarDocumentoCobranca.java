package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;

public final class RegistrarDocumentoCobranca {
    private final RepositorioCobrancaPorId cobrancas;
    private final RepositorioDocumentosCobranca documentos;
    private final AcessoRegistrarDocumentoCobranca acesso;

    public RegistrarDocumentoCobranca(RepositorioCobrancaPorId cobrancas,
            RepositorioDocumentosCobranca documentos, AcessoRegistrarDocumentoCobranca acesso) {
        this.cobrancas = java.util.Objects.requireNonNull(cobrancas);
        this.documentos = java.util.Objects.requireNonNull(documentos);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public DocumentoCobranca executar(long usuarioId, DocumentoCobranca documento) {
        if (usuarioId <= 0 || documento == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var cobranca = cobrancas.consultar(documento.cobrancaId())
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeRegistrarDocumento(usuarioId, cobranca.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        if (cobranca.situacao() == SituacaoCobranca.PARCIALMENTE_PAGA) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO,
                    "valor de documento para cobranca parcial ainda nao definido");
        }
        if (cobranca.situacao() != SituacaoCobranca.ABERTA
                && cobranca.situacao() != SituacaoCobranca.VENCIDA) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO,
                    "cobranca nao aceita emissao de documento");
        }
        if (!documento.vencimento().equals(cobranca.vencimento())
                || documento.valor().compareTo(cobranca.valorLiquido()) != 0
                || cobranca.saldo().compareTo(cobranca.valorLiquido()) != 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS,
                    "dados do documento divergem da cobranca");
        }
        return documentos.salvar(usuarioId, documento);
    }
}
