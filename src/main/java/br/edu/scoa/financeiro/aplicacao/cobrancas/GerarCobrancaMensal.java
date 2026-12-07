package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.academico.MemoriaCargaHoraria;
import br.edu.scoa.financeiro.aplicacao.academico.ConsultaInscricoesAcademicas;
import br.edu.scoa.financeiro.aplicacao.academico.ConsultarCargaHorariaMensalidade;
import br.edu.scoa.financeiro.aplicacao.contratos.RepositorioContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
import java.time.LocalDate;
import java.time.YearMonth;

public final class GerarCobrancaMensal {
    private final RepositorioContratosFinanceiros contratos;
    private final RepositorioMensalidades mensalidades;
    private final AcessoGerarCobrancaMensal acesso;
    private final ConsultarCargaHorariaMensalidade consultarCarga;
    private final CalcularMensalidade calcular;

    public GerarCobrancaMensal(RepositorioContratosFinanceiros contratos, RepositorioMensalidades mensalidades,
            AcessoGerarCobrancaMensal acesso, ConsultaInscricoesAcademicas inscricoes) {
        this.contratos = java.util.Objects.requireNonNull(contratos);
        this.mensalidades = java.util.Objects.requireNonNull(mensalidades);
        this.acesso = java.util.Objects.requireNonNull(acesso);
        this.consultarCarga = new ConsultarCargaHorariaMensalidade(inscricoes);
        this.calcular = new CalcularMensalidade();
    }

    public Cobranca executar(long usuarioId, long contratoId, YearMonth competencia, LocalDate vencimento,
            MemoriaCargaHoraria carga) {
        if (usuarioId <= 0 || contratoId <= 0 || competencia == null || vencimento == null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var contrato = consultarContrato(usuarioId, contratoId);
        var memoria = calcular.executar(contrato, competencia, carga);
        return salvar(usuarioId, contrato, competencia, vencimento, memoria);
    }

    public Cobranca executar(long usuarioId, long contratoId, YearMonth competencia, LocalDate vencimento,
            Long matriculaId, Long periodoId) {
        if (usuarioId <= 0 || contratoId <= 0 || competencia == null || vencimento == null
                || (matriculaId == null) != (periodoId == null)) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var contrato = consultarContrato(usuarioId, contratoId);
        MemoriaCargaHoraria carga = null;
        if (contrato.modalidade().tipo() == TipoModalidade.CARGA_HORARIA) {
            if (contrato.alunoId() == null || matriculaId == null || periodoId == null) {
                throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
            }
            carga = consultarCarga.executar(matriculaId, periodoId, contrato.alunoId());
        } else if (matriculaId != null || periodoId != null) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        var memoria = calcular.executar(contrato, competencia, carga);
        return salvar(usuarioId, contrato, competencia, vencimento, memoria);
    }

    private ContratoFinanceiro consultarContrato(long usuarioId, long contratoId) {
        var contrato = contratos.consultar(contratoId)
                .orElseThrow(() -> new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_ENCONTRADO));
        if (!acesso.podeGerarCobranca(usuarioId, contrato.pessoaId())) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
        return contrato;
    }

    private Cobranca salvar(long usuarioId, ContratoFinanceiro contrato,
            YearMonth competencia, LocalDate vencimento, MemoriaCalculoMensalidade memoria) {
        var horas = memoria.cargaHoraria() == null ? null : memoria.cargaHoraria().cargaHoraria();
        var valor = memoria.valorBase();
        var cobranca = new Cobranca(0, contrato.pessoaId(), contrato.id(), OrigemCobranca.MENSALIDADE,
                competencia.toString(), vencimento, valor, valor, valor, SituacaoCobranca.ABERTA, horas,
                memoria.tarifa(), null);
        return mensalidades.salvar(usuarioId, cobranca, memoria);
    }
}
