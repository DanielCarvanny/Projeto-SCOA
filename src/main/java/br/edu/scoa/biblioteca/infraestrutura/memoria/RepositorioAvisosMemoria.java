package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioAvisos;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioAvisosMemoria implements RepositorioAvisos {
    private final Map<Long, Aviso> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Aviso registrar(long emprestimoId, long pessoaId, LocalDate dataVencimento, LocalDate dataAviso, String resultado) {
        long id = sequencia.incrementAndGet();
        Aviso aviso = new Aviso(id, emprestimoId, pessoaId, dataVencimento, dataAviso, resultado);
        porId.put(id, aviso);
        return aviso;
    }
    public Optional<Aviso> consultar(long avisoId) {
        return Optional.ofNullable(porId.get(avisoId));
    }
    public List<Aviso> listar() {
        return new ArrayList<>(porId.values());
    }
    public List<Aviso> listarPorEmprestimo(long emprestimoId) {
        List<Aviso> resultado = new ArrayList<>();
        for (Aviso aviso : porId.values()) {
            if (aviso.emprestimoId() == emprestimoId) resultado.add(aviso);
        }
        return resultado;
    }
    public Aviso atualizar(Aviso aviso) {
        porId.put(aviso.id(), aviso);
        return aviso;
    }
}