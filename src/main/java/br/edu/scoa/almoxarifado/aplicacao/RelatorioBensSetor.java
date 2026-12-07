package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.SituacaoBem;

import java.util.List;

public record RelatorioBensSetor(SetorParaPatrimonio setor, List<BemPatrimonialComHistorico> bens) {
    public RelatorioBensSetor {
        if (setor == null) throw new IllegalArgumentException("Setor obrigatório.");
        bens = List.copyOf(bens);
    }
    public long totalBens() { return bens.size(); }
    public long totalDisponiveis() { return bens.stream().filter(b -> b.bem().situacao() == SituacaoBem.DISPONIVEL).count(); }
    public long totalBaixados() { return bens.stream().filter(b -> b.bem().situacao() == SituacaoBem.BAIXADO).count(); }
    public long totaisComHistoricoCoerente() { return bens.stream().filter(BemPatrimonialComHistorico::historicoConfereSetorAtual).count(); }
}
