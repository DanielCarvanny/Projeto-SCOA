package br.edu.scoa.administrativo.dominio;

public record Funcionario(long id, long pessoaId, long centroCustoId, boolean estaAtivo,
                          TipoVinculoFuncionario tipoVinculo) {
    public Funcionario(long id, long pessoaId, long centroCustoId, boolean estaAtivo) {
        this(id, pessoaId, centroCustoId, estaAtivo, TipoVinculoFuncionario.EFETIVO);
    }

    public Funcionario {
        if (id < 0 || pessoaId <= 0 || centroCustoId <= 0) throw new IllegalArgumentException("Vínculo funcional inválido.");
        if (tipoVinculo == null) throw new IllegalArgumentException("Tipo de vínculo obrigatório.");
    }

    public static Funcionario novo(long pessoaId, long centroCustoId) {
        return new Funcionario(0, pessoaId, centroCustoId, true, TipoVinculoFuncionario.EFETIVO);
    }

    public static Funcionario novo(long pessoaId, long centroCustoId, TipoVinculoFuncionario tipoVinculo) {
        return new Funcionario(0, pessoaId, centroCustoId, true, tipoVinculo);
    }
}
