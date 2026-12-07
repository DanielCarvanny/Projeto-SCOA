package br.edu.scoa.almoxarifado.aplicacao;

/** Porta segregada para confirmar que o responsável é uma pessoa institucional existente. */
public interface ResponsaveisInstitucionais {
    boolean existe(long pessoaId);
}
