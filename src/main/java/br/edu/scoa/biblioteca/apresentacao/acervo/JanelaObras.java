package br.edu.scoa.biblioteca.apresentacao.acervo;
import javax.swing.*;
public final class JanelaObras {
    private JanelaObras() { }
    public static void abrir(ControladorObras controlador) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> abrir(controlador));
            return;
        }
        JFrame janela = new JFrame("SCOA - Biblioteca");
        janela.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        janela.setContentPane(new PainelObras(controlador, new DialogosJOptionPane()));
        janela.pack();
        janela.setMinimumSize(janela.getSize());
        janela.setLocationRelativeTo(null);
        janela.setVisible(true);
    }
}