package br.edu.scoa.biblioteca.aplicacao.circulacao;
public final class ReservaException extends RuntimeException {
    private final ErroReserva codigo;
    public ReservaException(ErroReserva codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroReserva codigo() { return codigo; }
}