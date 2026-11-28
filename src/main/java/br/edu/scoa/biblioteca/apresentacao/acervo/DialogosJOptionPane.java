package br.edu.scoa.biblioteca.apresentacao.acervo;
import java.awt.Component;
import javax.swing.JOptionPane;
public final class DialogosJOptionPane implements DialogosObra {
    public void informar(Component origem, String mensagem) {
        JOptionPane.showMessageDialog(origem, mensagem, "Obras", JOptionPane.INFORMATION_MESSAGE);
    }
    public void erro(Component origem, String mensagem) {
        JOptionPane.showMessageDialog(origem, mensagem, "Operacao nao concluida", JOptionPane.ERROR_MESSAGE);
    }
}