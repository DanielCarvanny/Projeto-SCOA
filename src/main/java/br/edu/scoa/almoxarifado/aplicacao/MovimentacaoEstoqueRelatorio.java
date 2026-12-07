package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;

import java.time.Instant;

public record MovimentacaoEstoqueRelatorio(long id, long produtoId, String nomeProduto,
                                            TipoMovimentacao tipo, int quantidade, long usuarioAutorId,
                                            Instant instanteUtc, String origem, String operacaoId,
                                            int saldoResultante) { }
