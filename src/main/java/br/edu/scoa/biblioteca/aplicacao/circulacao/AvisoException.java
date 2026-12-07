package br.edu.scoa.biblioteca.aplicacao.circulacao;
public final class AvisoException extends RuntimeException {
    private final ErroAviso codigo;
    public AvisoException(ErroAviso codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroAviso codigo() { return codigo; }
}