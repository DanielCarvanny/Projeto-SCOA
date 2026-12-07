package br.edu.scoa.almoxarifado.aplicacao;

import java.util.Optional;

/** Porta de aplicação para verificar existência e situação de setores mantidos pelo Administrativo. */
public interface SetoresInstitucionais {
    Optional<SetorParaPatrimonio> consultar(long setorId);
}
