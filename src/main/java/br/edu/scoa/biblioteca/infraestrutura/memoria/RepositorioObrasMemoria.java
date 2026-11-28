package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.acervo.CadastroObraException;
import br.edu.scoa.biblioteca.aplicacao.acervo.ErroCadastroObra;
import br.edu.scoa.biblioteca.aplicacao.acervo.RepositorioObras;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioObrasMemoria implements RepositorioObras {
    private final Map<Integer, Obra> porCodigo = new ConcurrentHashMap<>();
    private final Map<Long, Obra> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Obra cadastrar(int codigo, String titulo, int anoPublicacao) {
        long id = sequencia.incrementAndGet();
        Obra obra = new Obra(id, codigo, titulo, anoPublicacao);
        if (porCodigo.putIfAbsent(codigo, obra) != null) {
            throw new CadastroObraException(ErroCadastroObra.CODIGO_JA_CADASTRADO);
        }
        porId.put(id, obra);
        return obra;
    }
    public Optional<Obra> consultar(long obraId) {
        return Optional.ofNullable(porId.get(obraId));
    }
    public Optional<Obra> consultarPorCodigo(int codigo) {
        return Optional.ofNullable(porCodigo.get(codigo));
    }
    public List<Obra> listar() {
        return new ArrayList<>(porId.values());
    }
}