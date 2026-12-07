package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import java.time.Clock;
import java.time.LocalDate;
public final class RegistrarAtendimento {
    private final RepositorioAtendimentos atendimentos;
    private final RepositorioEmprestimos emprestimos;
    private final ProvedorIdentidade identidade;
    private final Clock relogio;
    public RegistrarAtendimento(RepositorioAtendimentos atendimentos, RepositorioEmprestimos emprestimos, ProvedorIdentidade identidade, Clock relogio) {
        this.atendimentos = atendimentos;
        this.emprestimos = emprestimos;
        this.identidade = identidade;
        this.relogio = relogio;
    }
    public Atendimento executar(long emprestimoId, long atendenteId) {
        if (emprestimoId <= 0 || atendenteId <= 0) throw new AtendimentoException(ErroAtendimento.ENTRADA_INVALIDA);
        emprestimos.consultar(emprestimoId).orElseThrow(() -> new AtendimentoException(ErroAtendimento.EMPRESTIMO_NAO_ENCONTRADO));
        if (!identidade.atendenteAutorizado(atendenteId)) throw new AtendimentoException(ErroAtendimento.ATENDENTE_NAO_AUTORIZADO);
        return atendimentos.registrar(emprestimoId, atendenteId, LocalDate.now(relogio));
    }
}
