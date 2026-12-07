package br.edu.scoa.biblioteca.infraestrutura.memoria;
import br.edu.scoa.biblioteca.aplicacao.circulacao.RepositorioMultas;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import br.edu.scoa.biblioteca.dominio.circulacao.TipoMulta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
public final class RepositorioMultasMemoria implements RepositorioMultas {
    private final Map<Long, Multa> porId = new ConcurrentHashMap<>();
    private final AtomicLong sequencia = new AtomicLong();
    public Multa registrar(long emprestimoId, long pessoaId, BigDecimal valor, TipoMulta tipo, LocalDate data) {
        long id = sequencia.incrementAndGet();
        Multa multa = new Multa(id, emprestimoId, pessoaId, valor, tipo, data);
        porId.put(id, multa);
        return multa;
    }
    public Optional<Multa> consultar(long multaId) {
        return Optional.ofNullable(porId.get(multaId));
    }
    public List<Multa> listar() {
        return new ArrayList<>(porId.values());
    }
    public List<Multa> listarPorPessoa(long pessoaId) {
        List<Multa> resultado = new ArrayList<>();
        for (Multa multa : porId.values()) {
            if (multa.pessoaId() == pessoaId) resultado.add(multa);
        }
        return resultado;
    }
}