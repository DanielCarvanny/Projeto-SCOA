package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.ResultadoFolhaFuncionario;
import br.edu.scoa.administrativo.dominio.ValidacaoFolha;

/** Demonstrativo imutável de um funcionário elegível no cálculo validado. */
public record DemonstrativoFolha(ValidacaoFolha validacao, EmissaoFolha emissao, long calculoId,
                                 int versao, ResultadoFolhaFuncionario resultado) {
    public DemonstrativoFolha {
        if (validacao == null || emissao == null || emissao.tipo() != EmissaoFolha.Tipo.DEMONSTRATIVO
                || emissao.validacaoId() != validacao.id()
                || resultado == null || !resultado.elegivel() || calculoId != validacao.calculoId()
                || versao != validacao.versaoCalculo() || !Long.valueOf(resultado.funcionarioId()).equals(emissao.funcionarioId()))
            throw new IllegalArgumentException("Demonstrativo não corresponde ao cálculo validado.");
    }
}
