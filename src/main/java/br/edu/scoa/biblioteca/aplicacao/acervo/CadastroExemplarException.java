package br.edu.scoa.biblioteca.aplicacao.acervo;
public final class CadastroExemplarException extends RuntimeException {
    private final ErroCadastroExemplar codigo;
    public CadastroExemplarException(ErroCadastroExemplar codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroCadastroExemplar codigo() { return codigo; }
}