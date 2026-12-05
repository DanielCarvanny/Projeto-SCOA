package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastroExemplarException;
import br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroExemplar;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioExemplares;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioExemplaresMemoria implements RepositorioExemplares {
    private final Map<String, Exemplar> porTombo = new ConcurrentHashMap<>();
    private final Map<Long, Exemplar> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Exemplar cadastrar(String numeroTombo, long obraId) {
        long id = sequencia.incrementAndGet();
        Exemplar exemplar = new Exemplar(id, numeroTombo, true, obraId);
        if (porTombo.putIfAbsent(numeroTombo, exemplar) != null) {
            throw new CadastroExemplarException(ErroCadastroExemplar.TOMBO_JA_CADASTRADO);
        }
        porId.put(id, exemplar);
        return exemplar;
    }
    public Optional<Exemplar> consultar(long exemplarId) {
        return Optional.ofNullable(porId.get(exemplarId));
    }
    public Optional<Exemplar> consultarPorTombo(String numeroTombo) {
        return Optional.ofNullable(porTombo.get(numeroTombo));
    }
    public List<Exemplar> listar() {
        return new ArrayList<>(porId.values());
    }
    public Exemplar atualizar(Exemplar exemplar) {
        porId.put(exemplar.id(), exemplar);
        porTombo.put(exemplar.numeroTombo(), exemplar);
        return exemplar;
}
}