package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioExemplaresMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import javax.swing.*;
public final class AplicacaoBiblioteca {
    private AplicacaoBiblioteca() { }
    public static void main(String[] argumentos) {
        RepositorioObras obras = new RepositorioObrasMemoria();
        RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
        ControladorObras controladorObras = new ControladorObras(
                new CadastrarObra(obras), new ConsultarObra(obras));
        ControladorExemplares controladorExemplares = new ControladorExemplares(
                new CadastrarExemplar(exemplares, obras), new ConsultarExemplar(exemplares));
        SwingUtilities.invokeLater(() -> {
            DialogosObra dialogos = new DialogosJOptionPane();
            JTabbedPane abas = new JTabbedPane();
            abas.addTab("Obras", new PainelObras(controladorObras, dialogos));
            abas.addTab("Exemplares", new PainelExemplares(controladorExemplares, dialogos));
            JFrame janela = new JFrame("SCOA - Biblioteca");
            janela.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            janela.setContentPane(abas);
            janela.setSize(680, 520);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}