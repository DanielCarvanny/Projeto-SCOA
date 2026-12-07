package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioAutores;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.Set;
public final class RepositorioAutoresMemoria implements RepositorioAutores {
    private final Map<Long, Autor> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    private final Map<Long, Set<Long>> autoresPorObra = new ConcurrentHashMap<>();
    public Autor cadastrar(String nome) {
        long id = sequencia.incrementAndGet();
        Autor autor = new Autor(id, nome);
        porId.put(id, autor);
        return autor;
    }
    public Optional<Autor> consultar(long autorId) {
        return Optional.ofNullable(porId.get(autorId));
    }
    public List<Autor> listar() {
        return new ArrayList<>(porId.values());
    }
      public void vincular(long autorId, long obraId) {
        autoresPorObra.computeIfAbsent(obraId, chave -> ConcurrentHashMap.newKeySet()).add(autorId);
    }
    public List<Autor> listarPorObra(long obraId) {
        List<Autor> resultado = new ArrayList<>();
        for (long autorId : autoresPorObra.getOrDefault(obraId, Set.of())) {
            Autor autor = porId.get(autorId);
            if (autor != null) resultado.add(autor);
        }
        return resultado;
    }
}