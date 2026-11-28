package br.edu.scoa.almoxarifado.aplicacao;

import java.util.List;

public interface RepositorioRelatoriosEstoque {
    List<LinhaRelatorioSaldo> consultarSaldos();
    List<MovimentacaoEstoqueRelatorio> consultarMovimentacoes(FiltroMovimentacoesEstoque filtro);
    List<BemPatrimonialComHistorico> consultarBensDoSetor(long setorId);
}
