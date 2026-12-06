package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.academico.MemoriaCargaHoraria;
import br.edu.scoa.financeiro.dominio.CoberturaVigenciaContrato;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.time.YearMonth;

public final class CalcularMensalidade {
    public MemoriaCalculoMensalidade executar(ContratoFinanceiro contrato, YearMonth competencia,
            MemoriaCargaHoraria carga) {
        if (contrato == null || competencia == null || contrato.id() <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var cobertura = contrato.coberturaNoPeriodo(competencia.atDay(1), competencia.atEndOfMonth());
        if (cobertura == CoberturaVigenciaContrato.FORA_DA_VIGENCIA) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO,
                    "contrato sem vigencia na competencia");
        }
        if (cobertura == CoberturaVigenciaContrato.PARCIAL) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.CONFLITO,
                    "calculo proporcional da mensalidade ainda nao definido");
        }
        var modalidade = contrato.modalidade();
        if (carga != null && (contrato.alunoId() == null
                || carga.inscricoes().stream().anyMatch(inscricao -> inscricao.alunoId() != contrato.alunoId()))) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        if (modalidade.tipo() == TipoModalidade.CARGA_HORARIA) {
            if (carga == null || contrato.alunoId() == null) {
                throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
            }
        }
        int horas = carga == null ? 0 : carga.cargaHoraria();
        var valor = modalidade.calcularBase(horas);
        return new MemoriaCalculoMensalidade(contrato.id(), competencia, modalidade.tipo(), modalidade.valor(), valor,
                carga);
    }
}
