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
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarMulta;
import br.edu.scoa.biblioteca.aplicacao.circulacao.GerarMultaAtraso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarMultaDano;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioMultas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorMultas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelMultas;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioMultasMemoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RenovarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioRenovacoes;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioRenovacoesMemoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarAviso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.GerarAvisos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarResultadoAviso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAvisos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorAvisos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelAvisos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorRelatorios;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelRelatorios;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAvisosMemoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarAtendimento;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarPendencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarAtendimento;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAtendimentos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorAtendimentos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelAtendimentos;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioAtendimentosMemoria;
import br.edu.scoa.biblioteca.infraestrutura.memoria.ProvedorIdentidadeSimulado;
import java.math.BigDecimal;
import java.util.Set;
public final class AplicacaoBiblioteca {
    private AplicacaoBiblioteca() { }
    public static void main(String[] argumentos) {
        RepositorioObras obras = new RepositorioObrasMemoria();
        RepositorioExemplares exemplares = new RepositorioExemplaresMemoria();
        RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMemoria();
        RepositorioAutores autores = new RepositorioAutoresMemoria();
        RepositorioReservas reservas = new RepositorioReservasMemoria();
        RepositorioMultas multas = new RepositorioMultasMemoria();
        RepositorioRenovacoes renovacoes = new RepositorioRenovacoesMemoria();
        RepositorioAvisos avisos = new RepositorioAvisosMemoria();
        RepositorioAtendimentos atendimentos = new RepositorioAtendimentosMemoria();
        ProvedorIdentidadeSimulado identidade = new ProvedorIdentidadeSimulado(Set.of(1L, 2L, 3L));
        Clock relogio = Clock.systemDefaultZone();
        ControladorObras controladorObras = new ControladorObras(
                new CadastrarObra(obras), new ConsultarObra(obras));
        ControladorExemplares controladorExemplares = new ControladorExemplares(
                new CadastrarExemplar(exemplares, obras), new ConsultarExemplar(exemplares));
        ControladorEmprestimos controladorEmprestimos = new ControladorEmprestimos(
                new RealizarEmprestimo(emprestimos, exemplares, relogio),
                new RegistrarDevolucao(emprestimos, exemplares, relogio),
                new ConsultarEmprestimo(emprestimos),
                new RenovarEmprestimo(emprestimos, renovacoes, exemplares, reservas, 7, relogio));
        ControladorAutores controladorAutores = new ControladorAutores(
                new CadastrarAutor(autores),
                new VincularAutorObra(autores, obras),
                new ConsultarAutor(autores));
        ControladorReservas controladorReservas = new ControladorReservas(
                new RegistrarReserva(reservas, obras, relogio), new ConsultarReserva(reservas));
        ControladorMultas controladorMultas = new ControladorMultas(
                new GerarMultaAtraso(multas, emprestimos, new BigDecimal("1.00"), relogio),
                new RegistrarMultaDano(multas, emprestimos, relogio),
                new ConsultarMulta(multas));
        ControladorAvisos controladorAvisos = new ControladorAvisos(
                new GerarAvisos(avisos, emprestimos, 3, relogio),
                new RegistrarResultadoAviso(avisos),
                new ConsultarAviso(avisos));
        ControladorRelatorios controladorRelatorios = new ControladorRelatorios(
                new ConsultarEmprestimo(emprestimos), new ConsultarMulta(multas), relogio);
        ControladorAtendimentos controladorAtendimentos = new ControladorAtendimentos(
                new RegistrarAtendimento(atendimentos, emprestimos, identidade, relogio),
                new ConsultarAtendimento(atendimentos),
                new ConsultarPendencia(emprestimos, multas, relogio));
        SwingUtilities.invokeLater(() -> {
            DialogosObra dialogos = new DialogosJOptionPane();
            JTabbedPane abas = new JTabbedPane();
            abas.addTab("Obras", new PainelObras(controladorObras, dialogos));
            abas.addTab("Exemplares", new PainelExemplares(controladorExemplares, dialogos));
            abas.addTab("Emprestimos", new PainelEmprestimos(controladorEmprestimos, dialogos));
            abas.addTab("Autores", new PainelAutores(controladorAutores, dialogos));
            abas.addTab("Reservas", new PainelReservas(controladorReservas, dialogos));
            abas.addTab("Multas", new PainelMultas(controladorMultas, dialogos));
            abas.addTab("Avisos", new PainelAvisos(controladorAvisos, dialogos));
            abas.addTab("Relatorios", new PainelRelatorios(controladorRelatorios, dialogos));
            abas.addTab("Atendimentos", new PainelAtendimentos(controladorAtendimentos, dialogos));
            abas.addTab("Ajuda", new PainelAjuda());
            JFrame janela = new JFrame("SCOA - Biblioteca");
            janela.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            janela.setContentPane(abas);
            janela.setSize(760, 560);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}