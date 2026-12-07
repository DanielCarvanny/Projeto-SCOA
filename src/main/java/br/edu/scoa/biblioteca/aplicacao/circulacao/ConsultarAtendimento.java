package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import java.util.List;
public final class ConsultarAtendimento {
    private final RepositorioAtendimentos repositorio;
    public ConsultarAtendimento(RepositorioAtendimentos repositorio) {
        this.repositorio = repositorio;
    }
    public Atendimento executar(long atendimentoId) {
        if (atendimentoId <= 0) throw new AtendimentoException(ErroAtendimento.ENTRADA_INVALIDA);
        return repositorio.consultar(atendimentoId).orElseThrow(() -> new AtendimentoException(ErroAtendimento.EMPRESTIMO_NAO_ENCONTRADO));
    }
    public List<Atendimento> listar() {
        return repositorio.listar();
    }
    public List<Atendimento> listarPorEmprestimo(long emprestimoId) {
        if (emprestimoId <= 0) throw new AtendimentoException(ErroAtendimento.ENTRADA_INVALIDA);
        return repositorio.listarPorEmprestimo(emprestimoId);
    }
}
