package br.edu.scoa.administrativo.dominio;

public record Recurso(long id, String codigo, String nome, String categoria, boolean estaAtivo) {
    public Recurso {
        codigo = Setor.normalizar("Recurso", codigo, 40, "código");
        nome = Setor.normalizar("Recurso", nome, 160, "nome");
        categoria = Setor.normalizar("Recurso", categoria, 80, "categoria");
        if (id < 0) throw new IllegalArgumentException("Recurso inválido.");
    }

    public static Recurso novo(String codigo, String nome, String categoria) {
        return new Recurso(0, codigo, nome, categoria, true);
    }
}
