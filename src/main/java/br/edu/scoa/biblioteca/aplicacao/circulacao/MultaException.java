package br.edu.scoa.biblioteca.aplicacao.circulacao;
public final class MultaException extends RuntimeException {
    private final ErroMulta codigo;
    public MultaException(ErroMulta codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroMulta codigo() { return codigo; }
}