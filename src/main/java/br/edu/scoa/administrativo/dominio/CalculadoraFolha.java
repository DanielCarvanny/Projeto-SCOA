package br.edu.scoa.administrativo.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class CalculadoraFolha {
    private CalculadoraFolha() {}

    public static ResultadoFolhaFuncionario calcular(Funcionario funcionario, boolean pessoaCompleta,
            CompetenciaFolha competencia, Optional<ParametroRemuneratorio> parametro,
            List<RubricaRemuneratoria> rubricas) {
        LocalDate referencia = competencia.valor().atDay(1);
        if (!funcionario.estaAtivo()) return excluir(funcionario, "FUNCIONARIO_INATIVO");
        if (funcionario.tipoVinculo() == TipoVinculoFuncionario.TERCEIRIZADO) return excluir(funcionario, "VINCULO_TERCEIRIZADO");
        if (!pessoaCompleta) return excluir(funcionario, "CADASTRO_PESSOAL_INCOMPLETO");
        ParametroRemuneratorio base = parametro.filter(p -> vigente(p.vigenteDesde(), p.vigenteAte(), referencia))
                .orElse(null);
        if (base == null) return excluir(funcionario, "PARAMETRO_REMUNERATORIO_AUSENTE");

        var memoria = rubricas.stream()
                .filter(r -> vigente(r.vigenteDesde(), r.vigenteAte(), referencia))
                .map(r -> new ResultadoFolhaFuncionario.RubricaCalculada(r.id(), r.codigo(), r.descricao(),
                        r.tipo(), r.valor(), r.origem(), r.vigenteDesde(), r.vigenteAte()))
                .toList();
        BigDecimal acrescimos = somar(memoria, RubricaRemuneratoria.TipoRubrica.ACRESCIMO);
        BigDecimal descontos = somar(memoria, RubricaRemuneratoria.TipoRubrica.DESCONTO);
        BigDecimal bruto = CalculoFolha.moeda(base.salarioBase().add(acrescimos));
        if (descontos.compareTo(bruto) > 0) throw new IllegalArgumentException("Descontos excedem o bruto do funcionário " + funcionario.id() + ".");
        return new ResultadoFolhaFuncionario(funcionario.id(), funcionario.pessoaId(), true, "", base.salarioBase(),
                base.id(), base.origem(), base.vigenteDesde(), base.vigenteAte(), memoria, acrescimos, descontos,
                bruto, CalculoFolha.moeda(bruto.subtract(descontos)));
    }

    private static BigDecimal somar(List<ResultadoFolhaFuncionario.RubricaCalculada> rubricas,
                                    RubricaRemuneratoria.TipoRubrica tipo) {
        return CalculoFolha.moeda(rubricas.stream().filter(r -> r.tipo() == tipo)
                .map(ResultadoFolhaFuncionario.RubricaCalculada::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
    private static boolean vigente(LocalDate inicio, LocalDate fim, LocalDate referencia) {
        return !inicio.isAfter(referencia) && (fim == null || !fim.isBefore(referencia));
    }
    private static ResultadoFolhaFuncionario excluir(Funcionario f, String motivo) {
        return new ResultadoFolhaFuncionario(f.id(), f.pessoaId(), false, motivo, BigDecimal.ZERO,
                null, "", null, null, List.of(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
