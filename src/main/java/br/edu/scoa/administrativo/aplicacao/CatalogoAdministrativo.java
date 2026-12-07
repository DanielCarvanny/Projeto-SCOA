package br.edu.scoa.administrativo.aplicacao;

import java.util.Optional;

/** Contrato público de consulta usado por Almoxarifado; não expõe persistência nem tabelas. */
public interface CatalogoAdministrativo {
    Optional<SetorParaAlmoxarifado> consultarSetorParaAlmoxarifado(long setorId);
    Optional<CentroCustoParaAlmoxarifado> consultarCentroCustoParaAlmoxarifado(long centroCustoId);
}
