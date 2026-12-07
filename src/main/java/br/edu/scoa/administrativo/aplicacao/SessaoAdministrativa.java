package br.edu.scoa.administrativo.aplicacao;

/** Dados mínimos da sessão institucional validada pelo adaptador de identidade. */
public record SessaoAdministrativa(long usuarioId, long pessoaId) {
    public SessaoAdministrativa {
        if (usuarioId <= 0 || pessoaId <= 0) throw new IllegalArgumentException("Sessão administrativa inválida.");
    }
}
