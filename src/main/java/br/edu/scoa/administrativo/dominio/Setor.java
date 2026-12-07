package br.edu.scoa.administrativo.dominio;

public record Setor(long id, String codigo, String nome, String descricao, boolean estaAtivo) {
    public Setor {
        codigo = normalizar("Setor", codigo, 40, "código");
        nome = normalizar("Setor", nome, 160, "nome");
        descricao = descricao == null ? "" : descricao.trim();
        if (id < 0 || descricao.length() > 500) throw new IllegalArgumentException("Setor inválido.");
    }

    public static Setor novo(String codigo, String nome, String descricao) {
        return new Setor(0, codigo, nome, descricao, true);
    }

    static String normalizar(String entidade, String valor, int limite, String campo) {
        if (valor == null || valor.trim().isEmpty() || valor.trim().length() > limite) {
            throw new IllegalArgumentException(entidade + ": valor inválido para " + campo + ".");
        }
        return valor.trim();
    }
}
