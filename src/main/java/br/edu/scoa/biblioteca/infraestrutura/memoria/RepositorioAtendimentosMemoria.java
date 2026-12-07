package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAtendimentos;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioAtendimentosMemoria implements RepositorioAtendimentos {
    private final Map<Long, Atendimento> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Atendimento registrar(long emprestimoId, long atendenteId, LocalDate data) {
        long id = sequencia.incrementAndGet();
        Atendimento atendimento = new Atendimento(id, emprestimoId, atendenteId, data);
        porId.put(id, atendimento);
        return atendimento;
    }
    public Optional<Atendimento> consultar(long atendimentoId) {
        return Optional.ofNullable(porId.get(atendimentoId));
    }
    public List<Atendimento> listar() {
        return new ArrayList<>(porId.values());
    }
    public List<Atendimento> listarPorEmprestimo(long emprestimoId) {
        List<Atendimento> resultado = new ArrayList<>();
        for (Atendimento atendimento : porId.values()) {
            if (atendimento.emprestimoId() == emprestimoId) resultado.add(atendimento);
        }
        return resultado;
    }
}
