package br.edu.scoa.biblioteca.aplicacao.acervo;
public final class CadastroAutorException extends RuntimeException {
    private final ErroCadastroAutor codigo;
    public CadastroAutorException(ErroCadastroAutor codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroCadastroAutor codigo() { return codigo; }
}