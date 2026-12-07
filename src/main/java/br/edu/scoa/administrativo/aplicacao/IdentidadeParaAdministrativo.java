package br.edu.scoa.administrativo.aplicacao;

/** Porta consumidora. Implementações devem consultar a identidade existente e validar a sessão em cada chamada. */
public interface IdentidadeParaAdministrativo {
    SessaoAdministrativa exigirContaAtiva(Object sessaoInstitucional);
    SessaoAdministrativa exigirCoordenadorAtivo(Object sessaoInstitucional);
    boolean pessoaExiste(Object sessaoInstitucional, long pessoaId);
}
