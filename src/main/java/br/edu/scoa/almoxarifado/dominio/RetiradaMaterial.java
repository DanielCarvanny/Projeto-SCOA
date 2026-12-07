package br.edu.scoa.almoxarifado.dominio;

import java.time.LocalDate;
import java.time.Instant;

public record RetiradaMaterial(long id, long produtoId, long responsavelId, int quantidade,
                               int quantidadeDevolvida, LocalDate dataRetirada, LocalDate prazoDevolucao,
                               long usuarioAutorId, Instant instanteUtc, String origem, String operacaoId,
                               String tipoProduto) {
    public RetiradaMaterial {
        origem = origem == null ? null : origem.trim(); operacaoId = operacaoId == null ? null : operacaoId.trim();
        if (id < 0 || produtoId <= 0 || responsavelId <= 0 || quantidade <= 0 || quantidadeDevolvida < 0
                || quantidadeDevolvida > quantidade || dataRetirada == null || prazoDevolucao == null
                || prazoDevolucao.isBefore(dataRetirada) || usuarioAutorId <= 0 || instanteUtc == null
                || origem == null || origem.isBlank() || origem.length() > 120 || operacaoId == null
                || operacaoId.isBlank() || operacaoId.length() > 100
                || !"MATERIAL_CONSUMO".equals(tipoProduto) && !"MATERIAL_PERMANENTE".equals(tipoProduto))
            throw new IllegalArgumentException("Retirada inválida.");
    }
    public int pendente() { return quantidade - quantidadeDevolvida; }
    public boolean vencida(LocalDate hoje) { return prazoDevolucao.isBefore(hoje) && pendente() > 0; }
    public boolean bloqueiaNovaRetirada(LocalDate hoje) {
        return "MATERIAL_PERMANENTE".equals(tipoProduto) && vencida(hoje);
    }
}
