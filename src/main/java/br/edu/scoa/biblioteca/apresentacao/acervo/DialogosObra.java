package br.edu.scoa.biblioteca.apresentacao.acervo;
import java.awt.Component;
public interface DialogosObra {
    void informar(Component origem, String mensagem);
    void erro(Component origem, String mensagem);
}