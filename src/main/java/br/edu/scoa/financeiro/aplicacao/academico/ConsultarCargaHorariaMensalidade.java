package br.edu.scoa.financeiro.aplicacao.academico;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public final class ConsultarCargaHorariaMensalidade {
    private final ConsultaInscricoesAcademicas consulta;
    private final CalcularCargaHoraria calcular;

    public ConsultarCargaHorariaMensalidade(ConsultaInscricoesAcademicas consulta) {
        this.consulta = java.util.Objects.requireNonNull(consulta);
        this.calcular = new CalcularCargaHoraria();
    }

    public MemoriaCargaHoraria executar(long matriculaId, long periodoId, long alunoId) {
        if (matriculaId <= 0 || periodoId <= 0 || alunoId <= 0) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.DADOS_INVALIDOS);
        }
        try {
            var inscricoes = consulta.consultarInscricoesValidas(matriculaId, periodoId);
            return calcular.executar(matriculaId, periodoId, alunoId, inscricoes);
        } catch (FalhaFinanceiro erro) {
            throw erro;
        } catch (RuntimeException erro) {
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL,
                    "consulta de inscricoes academicas indisponivel");
        }
    }
}
