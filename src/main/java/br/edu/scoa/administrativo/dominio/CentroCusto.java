package br.edu.scoa.administrativo.dominio;

public record CentroCusto(long id, String codigo, String nome, long setorId, boolean estaAtivo) {
    public CentroCusto {
        codigo = Setor.normalizar("Centro de custo", codigo, 40, "código");
        nome = Setor.normalizar("Centro de custo", nome, 160, "nome");
        if (id < 0 || setorId <= 0) throw new IllegalArgumentException("Centro de custo inválido.");
    }

    public static CentroCusto novo(String codigo, String nome, long setorId) {
        return new CentroCusto(0, codigo, nome, setorId, true);
    }
}
