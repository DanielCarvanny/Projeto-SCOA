package br.edu.scoa.biblioteca.aplicacao.circulacao;
public final class RenovacaoException extends RuntimeException {
    private final ErroRenovacao codigo;
    public RenovacaoException(ErroRenovacao codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroRenovacao codigo() { return codigo; }
}