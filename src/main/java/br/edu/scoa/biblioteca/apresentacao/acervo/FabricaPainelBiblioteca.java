package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarAutor;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioAutores;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.aplicacao.acervo.VincularAutorObra;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarAtendimento;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarAviso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarMulta;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarPendencia;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ConsultarReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.GerarAvisos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.GerarMultaAtraso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ProvedorIdentidade;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RealizarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarAtendimento;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarDevolucao;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarMultaDano;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarReserva;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RegistrarResultadoAviso;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RenovarEmprestimo;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAtendimentos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAvisos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioEmprestimos;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioMultas;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioRenovacoes;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioReservas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorAtendimentos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorAvisos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorEmprestimos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorMultas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorRelatorios;
import br.edu.scoa.biblioteca.apresentacao.circulacao.ControladorReservas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelAtendimentos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelAvisos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelEmprestimos;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelMultas;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelRelatorios;
import br.edu.scoa.biblioteca.apresentacao.circulacao.PainelReservas;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioAtendimentosMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioAutoresMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioAvisosMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioEmprestimosMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioExemplaresMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioMultasMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioObrasMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioRenovacoesMysql;
import br.edu.scoa.biblioteca.infraestrutura.persistencia.RepositorioReservasMysql;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Objects;
import javax.sql.DataSource;
import javax.swing.JComponent;
import javax.swing.JTabbedPane;
public final class FabricaPainelBiblioteca {
    private final DataSource fonte;
    private final ProvedorIdentidade identidade;
    public FabricaPainelBiblioteca(DataSource fonte, ProvedorIdentidade identidade) {
        this.fonte = Objects.requireNonNull(fonte);
        this.identidade = Objects.requireNonNull(identidade);
    }
    public JComponent criarPainel() {
        RepositorioObras obras = new RepositorioObrasMysql(fonte);
        RepositorioExemplares exemplares = new RepositorioExemplaresMysql(fonte);
        RepositorioEmprestimos emprestimos = new RepositorioEmprestimosMysql(fonte);
        RepositorioAutores autores = new RepositorioAutoresMysql(fonte);
        RepositorioReservas reservas = new RepositorioReservasMysql(fonte);
        RepositorioMultas multas = new RepositorioMultasMysql(fonte);
        RepositorioRenovacoes renovacoes = new RepositorioRenovacoesMysql(fonte);
        RepositorioAvisos avisos = new RepositorioAvisosMysql(fonte);
        RepositorioAtendimentos atendimentos = new RepositorioAtendimentosMysql(fonte);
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
        return abas;
    }
}