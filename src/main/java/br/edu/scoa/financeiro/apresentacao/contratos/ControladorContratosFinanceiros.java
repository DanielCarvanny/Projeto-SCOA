package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.aplicacao.contratos.RegistrarContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.ModalidadeCobranca;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public final class ControladorContratosFinanceiros {
    private final RegistrarContratoFinanceiro registrar;
    private final long usuarioId;

    public ControladorContratosFinanceiros(RegistrarContratoFinanceiro registrar, long usuarioId) {
        this.registrar = java.util.Objects.requireNonNull(registrar);
        if (usuarioId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        this.usuarioId = usuarioId;
    }

    public ContratoFinanceiro registrar(String pessoaId, String alunoId, String inicio,
            String fim, TipoModalidade tipo, String valor, String criterio) {
        if (pessoaId == null || inicio == null || tipo == null || valor == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            long pessoa = Long.parseLong(pessoaId.trim());
            Long aluno = alunoId == null || alunoId.isBlank() ? null : Long.parseLong(alunoId.trim());
            LocalDate dataInicio = LocalDate.parse(inicio.trim());
            LocalDate dataFim = fim == null || fim.isBlank() ? null : LocalDate.parse(fim.trim());
            BigDecimal valorModalidade = new BigDecimal(valor.trim().replace(',', '.'));
            ModalidadeCobranca modalidade = switch (tipo) {
                case CARGA_HORARIA -> ModalidadeCobranca.cargaHoraria(valorModalidade);
                case FIXA -> ModalidadeCobranca.fixa(valorModalidade, criterio);
            };
            var contrato = new ContratoFinanceiro(0, pessoa, aluno, dataInicio, dataFim, true, modalidade);
            return registrar.executar(usuarioId, contrato);
        } catch (NumberFormatException | DateTimeParseException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
    }
}
