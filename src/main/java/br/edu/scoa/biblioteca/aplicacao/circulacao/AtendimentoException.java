package br.edu.scoa.biblioteca.aplicacao.circulacao;
public final class AtendimentoException extends RuntimeException {
    private final ErroAtendimento codigo;
    public AtendimentoException(ErroAtendimento codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroAtendimento codigo() { return codigo; }
}
