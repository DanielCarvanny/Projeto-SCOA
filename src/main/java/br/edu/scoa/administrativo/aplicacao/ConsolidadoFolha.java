package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.CalculoFolha;
import br.edu.scoa.administrativo.dominio.ResultadoFolhaFuncionario;
import br.edu.scoa.administrativo.dominio.ValidacaoFolha;

import java.math.BigDecimal;
import java.util.List;

/** Visão estruturada e auditada do cálculo validado, disponível somente a coordenador ativo. */
public record ConsolidadoFolha(ValidacaoFolha validacao, EmissaoFolha emissao, long calculoId, int versao,
                               List<ResultadoFolhaFuncionario> elegiveis,
                               List<ResultadoFolhaFuncionario> excluidos,
                               BigDecimal totalBruto, BigDecimal totalDescontos, BigDecimal totalLiquido) {
    public ConsolidadoFolha {
        if (validacao == null || emissao == null || emissao.tipo() != EmissaoFolha.Tipo.CONSOLIDADO
                || emissao.validacaoId() != validacao.id()
                || calculoId != validacao.calculoId() || versao != validacao.versaoCalculo())
            throw new IllegalArgumentException("Consolidado não corresponde à validação.");
        elegiveis = List.copyOf(elegiveis);
        excluidos = List.copyOf(excluidos);
        if (elegiveis.stream().anyMatch(r -> !r.elegivel()) || excluidos.stream().anyMatch(ResultadoFolhaFuncionario::elegivel))
            throw new IllegalArgumentException("Consolidado separa resultados com elegibilidade inconsistente.");
        totalBruto = CalculoFolha.moeda(totalBruto);
        totalDescontos = CalculoFolha.moeda(totalDescontos);
        totalLiquido = CalculoFolha.moeda(totalLiquido);
        if (somar(elegiveis, ResultadoFolhaFuncionario::bruto).compareTo(totalBruto) != 0
                || somar(elegiveis, ResultadoFolhaFuncionario::totalDescontos).compareTo(totalDescontos) != 0
                || somar(elegiveis, ResultadoFolhaFuncionario::liquido).compareTo(totalLiquido) != 0)
            throw new IllegalArgumentException("Totais consolidados divergem dos resultados elegíveis.");
    }

    private static BigDecimal somar(List<ResultadoFolhaFuncionario> resultados,
                                    java.util.function.Function<ResultadoFolhaFuncionario, BigDecimal> campo) {
        return CalculoFolha.moeda(resultados.stream().map(campo).reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
