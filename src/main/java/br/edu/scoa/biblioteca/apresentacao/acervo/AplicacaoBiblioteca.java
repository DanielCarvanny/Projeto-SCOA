package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioAutores;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAutoresMemoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RealizarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioEmprestimos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorEmprestimos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelEmprestimos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarDevolucao;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioEmprestimosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioExemplaresMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioReservas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorReservas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelReservas;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioReservasMemoria;
import br.edu.scoa.biblioteca.aplicacao.acervo.VincularAutorObra;
import java.time.Clock;
import javax.swing.*;
public final class AplicacaoBiblioteca {
    private AplicacaoBiblioteca() { }
    public static void main(String[] argumentos) {
        RepositorioObras obras = new RepositorioObrasMemoria();
        RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
        RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
        RepositorioAutores autores = new RepositorioAutoresMemoria();
        RepositorioReservas reservas = new RepositorioReservasMemoria();
        Clock relogio = Clock.systemDefaultZone();
        ControladorObras controladorObras = new ControladorObras(
                new CadastrarObra(obras), new ConsultarObra(obras));
        ControladorExemplares controladorExemplares = new ControladorExemplares(
                new CadastrarExemplar(exemplares, obras), new ConsultarExemplar(exemplares));
        ControladorEmprestimos controladorEmprestimos = new ControladorEmprestimos(
                new RealizarEmprestimo(emprestimos, exemplares, relogio), 
                new RegistrarDevolucao(emprestimos, exemplares, relogio),
                new ConsultarEmprestimo(emprestimos));
        ControladorAutores controladorAutores = new ControladorAutores(
                new CadastrarAutor(autores),
                new VincularAutorObra(autores, obras),
                new ConsultarAutor(autores));
        ControladorReservas controladorReservas = new ControladorReservas(
                new RegistrarReserva(reservas, obras, relogio), new ConsultarReserva(reservas));       
        SwingUtilities.invokeLater(() -> {
            DialogosObra dialogos = new DialogosJOptionPane();
            JTabbedPane abas = new JTabbedPane();
            abas.addTab("Obras", new PainelObras(controladorObras, dialogos));
            abas.addTab("Exemplares", new PainelExemplares(controladorExemplares, dialogos));
            abas.addTab("Emprestimos", new PainelEmprestimos(controladorEmprestimos, dialogos));
            abas.addTab("Autores", new PainelAutores(controladorAutores, dialogos));
            abas.addTab("Reservas", new PainelReservas(controladorReservas, dialogos));
            JFrame janela = new JFrame("SCOA - Biblioteca");
            janela.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            janela.setContentPane(abas);
            janela.setSize(760, 560);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}