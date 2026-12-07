package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.Funcionario;

import java.util.List;

public record RelatorioFuncionariosCentro(long centroCustoId, List<Funcionario> funcionarios,
                                         long totalAtivos, long totalInativos) {
    public RelatorioFuncionariosCentro {
        if (centroCustoId <= 0 || totalAtivos < 0 || totalInativos < 0)
            throw new IllegalArgumentException("Totais do relatório funcional inválidos.");
        funcionarios = List.copyOf(funcionarios == null ? List.of() : funcionarios);
        long ativos = funcionarios.stream().filter(Funcionario::estaAtivo).count();
        if (ativos != totalAtivos || funcionarios.size() - ativos != totalInativos)
            throw new IllegalArgumentException("Totais divergem dos funcionários apresentados.");
    }
}
