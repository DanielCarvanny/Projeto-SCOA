package br.edu.scoa.financeiro.aplicacao.academico;

import java.util.List;

public interface ConsultaInscricoesAcademicas {
    List<InscricaoValidaFinanceira> consultarInscricoesValidas(long matriculaId, long periodoId);
}
