package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import java.util.List;

public interface RepositorioDocumentosCobranca {
    DocumentoCobranca salvar(long usuarioId, DocumentoCobranca documento);
    List<DocumentoCobranca> listarPorCobranca(long cobrancaId);
}
