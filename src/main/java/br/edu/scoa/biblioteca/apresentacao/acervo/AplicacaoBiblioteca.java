package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastrarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.ConsultarObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.infraestrutura.memoria.RepositorioObrasMemoria;
public final class AplicacaoBiblioteca {
    private AplicacaoBiblioteca() { }
    public static void main(String[] argumentos) {
        RepositorioObras repositorio = new RepositorioObrasMemoria();
        ControladorObras controlador = new ControladorObras(
                new CadastrarObra(repositorio), new ConsultarObra(repositorio));
        JanelaObras.abrir(controlador);
    }
}