package br.edu.scoa.administrativo.dominio;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoFolhaFuncionario(long funcionarioId, long pessoaId, boolean elegivel,
                                        String motivoExclusao, BigDecimal salarioBase,
                                        Long parametroId,
                                        String origemParametro, java.time.LocalDate vigenteDesdeParametro,
                                        java.time.LocalDate vigenteAteParametro, List<RubricaCalculada> rubricas, BigDecimal totalAcrescimos,
                                        BigDecimal totalDescontos, BigDecimal bruto, BigDecimal liquido) {
    public ResultadoFolhaFuncionario {
        if (funcionarioId <= 0 || pessoaId <= 0) throw new IllegalArgumentException("Identificação funcional inválida.");
        motivoExclusao = motivoExclusao == null ? "" : motivoExclusao.trim();
        origemParametro = origemParametro == null ? "" : origemParametro.trim();
        rubricas = List.copyOf(rubricas == null ? List.of() : rubricas);
        salarioBase = moedaNula(salarioBase);
        totalAcrescimos = moedaNula(totalAcrescimos);
        totalDescontos = moedaNula(totalDescontos);
        bruto = moedaNula(bruto);
        liquido = moedaNula(liquido);
        if (elegivel && !motivoExclusao.isEmpty()) throw new IllegalArgumentException("Resultado elegível não pode ter motivo de exclusão.");
        if (!elegivel && motivoExclusao.isBlank()) throw new IllegalArgumentException("Exclusão exige motivo.");
    }
    private static BigDecimal moedaNula(BigDecimal valor) { return valor == null ? BigDecimal.ZERO.setScale(2) : ParametroRemuneratorio.moeda(valor, "Total"); }
    public record RubricaCalculada(long id, String codigo, String descricao,
                                   RubricaRemuneratoria.TipoRubrica tipo, BigDecimal valor,
                                   String origem, java.time.LocalDate vigenteDesde, java.time.LocalDate vigenteAte) {
        public RubricaCalculada {
            valor = ParametroRemuneratorio.moeda(valor, "Valor da rubrica");
        }
    }
}
