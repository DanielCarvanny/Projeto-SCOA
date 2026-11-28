package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.BaixaBem;
import br.edu.scoa.almoxarifado.dominio.BemPatrimonial;
import br.edu.scoa.almoxarifado.dominio.TransferenciaBem;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RepositorioPatrimonio {
    BemPatrimonial tombar(long produtoId, String numeroTombo, long setorId,
                          long usuarioAutorId, Instant instanteUtc, String origem, String operacaoId);
    Optional<BemPatrimonial> consultarBem(long bemId);
    Optional<BemPatrimonial> consultarBemPorOperacao(String operacaoId);
    List<BemPatrimonial> listarBensPorSetor(long setorId);
    TransferenciaBem transferir(long bemId, long setorDestinoId, long usuarioAutorId,
                                Instant instanteUtc, String origem, String operacaoId);
    List<TransferenciaBem> historicoTransferencias(long bemId);
    List<TransferenciaBem> historicoTransferenciasDoSetor(long setorId);
    Optional<TransferenciaBem> consultarTransferenciaPorOperacao(String operacaoId);
    BaixaBem baixar(long bemId, String justificativa, long usuarioAutorId,
                    Instant instanteUtc, String origem, String operacaoId);
    Optional<BaixaBem> consultarBaixaPorOperacao(String operacaoId);
}
