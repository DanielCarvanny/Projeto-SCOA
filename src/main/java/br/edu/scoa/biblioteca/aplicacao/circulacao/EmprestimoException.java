package br.edu.scoa.biblioteca.aplicacao.circulacao;
public final class EmprestimoException extends RuntimeException {
    private final ErroEmprestimo codigo;
    public EmprestimoException(ErroEmprestimo codigo) {
        super(codigo.name());
        this.codigo = codigo;
    }
    public ErroEmprestimo codigo() { return codigo; }
}