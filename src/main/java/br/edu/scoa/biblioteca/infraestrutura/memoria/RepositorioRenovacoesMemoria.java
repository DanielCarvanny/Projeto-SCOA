package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioRenovacoes;
import br.edu.scoa.biblioteca.dominio.circulacao.Renovacao;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioRenovacoesMemoria implements RepositorioRenovacoes {
    private final Map<Long, Renovacao> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Renovacao registrar(long emprestimoId, LocalDate dataAnterior, LocalDate dataNova, LocalDate dataRenovacao) {
        long id = sequencia.incrementAndGet();
        Renovacao renovacao = new Renovacao(id, emprestimoId, dataAnterior, dataNova, dataRenovacao);
        porId.put(id, renovacao);
        return renovacao;
    }
    public List<Renovacao> listar() {
        return new ArrayList<>(porId.values());
    }
    public List<Renovacao> listarPorEmprestimo(long emprestimoId) {
        List<Renovacao> resultado = new ArrayList<>();
        for (Renovacao renovacao : porId.values()) {
            if (renovacao.emprestimoId() == emprestimoId) resultado.add(renovacao);
        }
        return resultado;
    }
}