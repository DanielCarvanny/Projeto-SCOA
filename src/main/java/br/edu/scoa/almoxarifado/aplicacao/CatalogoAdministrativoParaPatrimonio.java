package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.administrativo.aplicacao.CatalogoAdministrativo;

import java.util.Objects;
import java.util.Optional;

/** Adaptador do contrato público do Administrativo para a porta do Almoxarifado. */
public final class CatalogoAdministrativoParaPatrimonio implements SetoresInstitucionais {
    private final CatalogoAdministrativo catalogo;

    public CatalogoAdministrativoParaPatrimonio(CatalogoAdministrativo catalogo) {
        this.catalogo = Objects.requireNonNull(catalogo);
    }

    @Override
    public Optional<SetorParaPatrimonio> consultar(long setorId) {
        return catalogo.consultarSetorParaAlmoxarifado(setorId)
                .map(setor -> new SetorParaPatrimonio(setor.id(), setor.codigo(), setor.nome(), setor.estaAtivo()));
    }
}
