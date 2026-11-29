package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.CalculoFolha;
import br.edu.scoa.administrativo.dominio.CompetenciaFolha;

import java.math.BigDecimal;
import java.util.List;

public record RelatorioFolhaCentro(long centroCustoId, CompetenciaFolha competencia, long calculoId,
                                  int versaoAtiva, List<Item> funcionarios, BigDecimal totalBruto,
                                  BigDecimal totalDescontos, BigDecimal totalLiquido) {
    public RelatorioFolhaCentro {
        if (centroCustoId <= 0 || competencia == null || calculoId <= 0 || versaoAtiva <= 0)
            throw new IllegalArgumentException("Identificação do relatório de folha inválida.");
        funcionarios = List.copyOf(funcionarios == null ? List.of() : funcionarios);
        totalBruto = CalculoFolha.moeda(totalBruto);
        totalDescontos = CalculoFolha.moeda(totalDescontos);
        totalLiquido = CalculoFolha.moeda(totalLiquido);
        if (somar(funcionarios, Item::bruto).compareTo(totalBruto) != 0
                || somar(funcionarios, Item::descontos).compareTo(totalDescontos) != 0
                || somar(funcionarios, Item::liquido).compareTo(totalLiquido) != 0)
            throw new IllegalArgumentException("Totais da folha divergem dos funcionários elegíveis.");
    }

    private static BigDecimal somar(List<Item> funcionarios,
                                    java.util.function.Function<Item, BigDecimal> campo) {
        return CalculoFolha.moeda(funcionarios.stream().map(campo).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public record Item(long funcionarioId, long pessoaId, BigDecimal bruto,
                       BigDecimal descontos, BigDecimal liquido) {
        public Item {
            if (funcionarioId <= 0 || pessoaId <= 0) throw new IllegalArgumentException("Funcionário inválido.");
            bruto = CalculoFolha.moeda(bruto);
            descontos = CalculoFolha.moeda(descontos);
            liquido = CalculoFolha.moeda(liquido);
        }
    }
}
