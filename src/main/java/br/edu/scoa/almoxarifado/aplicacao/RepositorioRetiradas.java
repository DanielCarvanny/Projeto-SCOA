package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.RetiradaMaterial;
import java.time.*;
import java.util.List;

public interface RepositorioRetiradas {
    RetiradaMaterial retirar(long produtoId, long responsavelId, int quantidade, LocalDate dataRetirada,
        LocalDate prazo, long autor, Instant instante, String origem, String operacaoId, LocalDate hoje);
    RetiradaMaterial devolver(long retiradaId, int quantidade, long autor, Instant instante, String origem, String operacaoId);
    List<RetiradaMaterial> listarPendentes();
}
