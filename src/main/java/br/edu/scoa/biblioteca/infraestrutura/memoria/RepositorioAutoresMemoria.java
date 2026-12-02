package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioAutores;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioAutoresMemoria implements RepositorioAutores {
    private final Map<Long, Autor> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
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
}