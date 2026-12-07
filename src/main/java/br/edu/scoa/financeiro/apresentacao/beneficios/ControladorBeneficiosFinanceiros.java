package br.edu.scoa.financeiro.apresentacao.beneficios;

import br.edu.scoa.financeiro.aplicacao.beneficios.RegistrarBeneficio;
import br.edu.scoa.financeiro.aplicacao.beneficios.ConsultarBeneficiosFinanceiros;
import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoBeneficio;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class ControladorBeneficiosFinanceiros {
    private final RegistrarBeneficio registrar;
    private final ConsultarBeneficiosFinanceiros consultar;
    private final long usuarioId;

    public ControladorBeneficiosFinanceiros(RegistrarBeneficio registrar, ConsultarBeneficiosFinanceiros consultar,
            long usuarioId) {
        this.registrar = java.util.Objects.requireNonNull(registrar);
        this.consultar = java.util.Objects.requireNonNull(consultar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public List<Beneficio> consultar(String contratoId) {
        if (contratoId == null) throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        try {
            return consultar.executar(usuarioId, Long.parseLong(contratoId.trim()));
        } catch (NumberFormatException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }

    public Beneficio registrar(String operacaoId, String contratoId, TipoBeneficio tipo, String descricao,
            String percentual, String inicio, String fim, String categoria, String fonte, String taxaJuros,
            String programa, String agente, boolean adimplente) {
        if (operacaoId == null || contratoId == null || tipo == null || descricao == null || percentual == null
                || inicio == null || fim == null || categoria == null || fonte == null || taxaJuros == null
                || programa == null || agente == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            var taxa = taxaJuros.isBlank() ? null : new BigDecimal(taxaJuros.trim().replace(',', '.'));
            var beneficio = new Beneficio(0, Long.parseLong(contratoId.trim()), tipo, descricao,
                    new BigDecimal(percentual.trim().replace(',', '.')), LocalDate.parse(inicio.trim()),
                    LocalDate.parse(fim.trim()), categoria, fonte, taxa, programa, agente, adimplente);
            return registrar.executar(usuarioId, operacaoId, beneficio);
        } catch (NumberFormatException | DateTimeParseException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
