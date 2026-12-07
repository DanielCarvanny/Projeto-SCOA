package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.util.List;

public final class ConsultarDocumentosCobranca {
    private final RepositorioCobrancaPorId cobrancas;
    private final RepositorioDocumentosCobranca documentos;
    private final AcessoFinanceiro acesso;

    public ConsultarDocumentosCobranca(RepositorioCobrancaPorId cobrancas,
            RepositorioDocumentosCobranca documentos, AcessoFinanceiro acesso) {
        this.cobrancas = java.util.Objects.requireNonNull(cobrancas);
        this.documentos = java.util.Objects.requireNonNull(documentos);
        this.acesso = java.util.Objects.requireNonNull(acesso);
    }

    public List<DocumentoCobranca> executar(long usuarioId, long cobrancaId) {
        if (usuarioId <= 0 || cobrancaId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var cobranca = cobrancas.consultar(cobrancaId)
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeConsultarCobrancas(usuarioId, cobranca.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return List.copyOf(documentos.listarPorCobranca(cobrancaId));
    }
}
