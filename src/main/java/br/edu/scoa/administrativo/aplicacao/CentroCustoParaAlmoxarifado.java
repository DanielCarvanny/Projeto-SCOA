package br.edu.scoa.administrativo.aplicacao;

public record CentroCustoParaAlmoxarifado(long id, String codigo, String nome, boolean estaAtivo,
                                          long setorId, String setorCodigo, String setorNome,
                                          boolean setorAtivo) { }
