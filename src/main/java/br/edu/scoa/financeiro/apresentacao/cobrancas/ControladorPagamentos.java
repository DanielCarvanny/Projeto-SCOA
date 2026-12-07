package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarPagamento;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.FormaPagamento;
import br.edu.scoa.financeiro.dominio.Pagamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class ControladorPagamentos {
    private final RegistrarPagamento registrar;
    private final long usuarioId;

    public ControladorPagamentos(RegistrarPagamento registrar, long usuarioId) {
        this.registrar = java.util.Objects.requireNonNull(registrar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public Pagamento registrar(String cobrancaId, String data, String valor, FormaPagamento forma,
            String comprovante) {
        if (cobrancaId == null || data == null || valor == null || forma == null || comprovante == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            long id = Long.parseLong(cobrancaId.trim());
            var dataPagamento = LocalDate.parse(data.trim());
            var valorPagamento = new BigDecimal(valor.trim().replace(',', '.'));
            var pagamento = new Pagamento(0, id, dataPagamento, valorPagamento, forma, comprovante, usuarioId);
            return registrar.executar(usuarioId, pagamento);
        } catch (NumberFormatException | DateTimeParseException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
