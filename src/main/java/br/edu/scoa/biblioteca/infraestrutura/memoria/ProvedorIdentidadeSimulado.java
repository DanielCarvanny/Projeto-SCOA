package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.ProvedorIdentidade;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
public final class ProvedorIdentidadeSimulado implements ProvedorIdentidade {
    private final Set<Long> autorizados = ConcurrentHashMap.newKeySet();
    public ProvedorIdentidadeSimulado(Set<Long> atendentesAutorizados) {
        autorizados.addAll(atendentesAutorizados);
    }
    public void autorizar(long atendenteId) {
        autorizados.add(atendenteId);
    }
    public boolean atendenteAutorizado(long atendenteId) {
        return autorizados.contains(atendenteId);
    }
}
