package br.edu.scoa.biblioteca.infraestrutura.persistencia;
public final class FalhaPersistencia extends RuntimeException {
    public FalhaPersistencia(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
