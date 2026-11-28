package br.edu.scoa.administrativo.dominio;

public record Funcionario(long id, long pessoaId, long centroCustoId, boolean estaAtivo) {
    public Funcionario {
        if (id < 0 || pessoaId <= 0 || centroCustoId <= 0) throw new IllegalArgumentException("Vínculo funcional inválido.");
    }

    public static Funcionario novo(long pessoaId, long centroCustoId) {
        return new Funcionario(0, pessoaId, centroCustoId, true);
    }
}
