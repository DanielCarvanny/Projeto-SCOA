package br.edu.scoa.financeiro.dominio;

public final class FalhaFinanceiro extends RuntimeException {
    public enum Codigo {
        DADOS_INVALIDOS,
        NAO_ENCONTRADO,
        NAO_AUTORIZADO,
        CONFLITO,
        OPERACAO_REPETIDA,
        INDISPONIVEL
    }

    private final Codigo codigo;

    public FalhaFinanceiro(Codigo codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }

    public FalhaFinanceiro(Codigo codigo, String msg) {
        super(msg == null || msg.isBlank() ? codigo.name() : msg);
        this.codigo = codigo;
    }

    public Codigo codigo() {
        return codigo;
    }
}
