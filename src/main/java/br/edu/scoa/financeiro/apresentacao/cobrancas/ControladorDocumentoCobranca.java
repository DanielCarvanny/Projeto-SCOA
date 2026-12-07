package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.NaturezaDocumento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class ControladorDocumentoCobranca {
    private final RegistrarDocumentoCobranca registrar;
    private final long usuarioId;

    public ControladorDocumentoCobranca(RegistrarDocumentoCobranca registrar, long usuarioId) {
        this.registrar = java.util.Objects.requireNonNull(registrar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public DocumentoCobranca registrar(String cobrancaId, String codigo, String emissao, String vencimento,
            String valor, NaturezaDocumento natureza) {
        if (cobrancaId == null || codigo == null || emissao == null || vencimento == null || valor == null
                || natureza == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            var documento = new DocumentoCobranca(0, Long.parseLong(cobrancaId.trim()), codigo,
                    LocalDate.parse(emissao.trim()), LocalDate.parse(vencimento.trim()),
                    new BigDecimal(valor.trim().replace(',', '.')), natureza);
            return registrar.executar(usuarioId, documento);
        } catch (NumberFormatException | DateTimeParseException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
