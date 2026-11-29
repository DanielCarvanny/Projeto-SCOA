package br.edu.scoa.biblioteca.aplicacao.acervo;
public final class CadastroObraException extends RuntimeException {
    private final ErroCadastroObra codigo;
    public CadastroObraException(ErroCadastroObra codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroCadastroObra codigo() { return codigo; }
}