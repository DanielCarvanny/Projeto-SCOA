package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class GestaoDistribuicaoRecursosTest {
    private static final Instant AGORA = Instant.parse("2026-11-28T18:00:00Z");

    @Test
    void exigeLimiteEQuantidadeInteiraDentroDoMaximo() {
        var repo = new RepositorioFalso();
        var gestao = gestao(repo, true);
        assertThrows(IllegalArgumentException.class, () -> gestao.solicitar("s", 1, 10, 11, 2, "sem-limite"));
        gestao.definirLimite("s", 1, 5, "limite-1");
        assertThrows(IllegalArgumentException.class, () -> gestao.solicitar("s", 1, 10, 11, 0, "q-zero"));
        assertThrows(IllegalArgumentException.class, () -> gestao.solicitar("s", 1, 10, 11, 6, "q-acima"));
        var solicitacao = gestao.solicitar("s", 1, 10, 11, 5, "q-ok");
        assertEquals(EstadoDistribuicaoRecurso.SOLICITADA, solicitacao.estado());
        assertEquals(5, solicitacao.quantidade());
    }

    @Test
    void rejeitaCentrosIguaisOuInativosERecursoInativo() {
        var repo = new RepositorioFalso();
        var gestao = gestao(repo, true);
        gestao.definirLimite("s", 1, 3, "limite-1");
        assertThrows(IllegalArgumentException.class, () -> gestao.solicitar("s", 1, 10, 10, 1, "cc-igual"));

        repo.centros.put(11L, new CentroCusto(11, "CC-B", "Destino", 2, false));
        assertThrows(IllegalArgumentException.class, () -> gestao.solicitar("s", 1, 10, 11, 1, "cc-inativo"));
        repo.recursos.put(1L, new Recurso(1, "R1", "Projetor", "TI", false));
        assertThrows(IllegalArgumentException.class, () -> gestao.solicitar("s", 1, 10, 11, 1, "recurso-inativo"));
    }

    @Test
    void aplicaTransicoesInvalidasEPermiteMesmoCoordenadorNasEtapas() {
        var repo = new RepositorioFalso();
        var gestao = gestao(repo, true);
        gestao.definirLimite("s", 1, 5, "limite-1");
        var solicitada = gestao.solicitar("s", 1, 10, 11, 2, "sol-1");
        assertThrows(IllegalStateException.class, () -> gestao.executar("s", solicitada.id(), "exec-antes"));

        var aprovada = gestao.aprovar("s", solicitada.id(), "Aprovada para demonstração", "dec-1");
        assertEquals(EstadoDistribuicaoRecurso.APROVADA, aprovada.estado());
        var executada = gestao.executar("s", solicitada.id(), "exec-1");
        assertEquals(EstadoDistribuicaoRecurso.EXECUTADA, executada.estado());
        assertEquals(770, executada.solicitanteId());
        assertEquals(770, executada.decisorId());
        assertEquals(770, executada.executorId());
        assertThrows(IllegalStateException.class, () -> gestao.recusar("s", solicitada.id(), "Não", "dec-2"));
        assertThrows(IllegalStateException.class, () -> gestao.executar("s", solicitada.id(), "exec-2"));
    }

    @Test
    void recusaSemCoordenadorAtivoNaoExecutaPersistencia() {
        var repo = new RepositorioFalso();
        var gestao = gestao(repo, false);
        assertThrows(SecurityException.class, () -> gestao.definirLimite("s", 1, 5, "limite-1"));
        assertThrows(SecurityException.class, () -> gestao.solicitar("s", 1, 10, 11, 1, "sol-1"));
        assertThrows(SecurityException.class, () -> gestao.aprovar("s", 1, "", "dec-1"));
        assertThrows(SecurityException.class, () -> gestao.recusar("s", 1, "", "dec-2"));
        assertThrows(SecurityException.class, () -> gestao.executar("s", 1, "exec-1"));
        assertEquals(0, repo.escritas);
    }

    @Test
    void validaAuditoriaERegrasDoDominio() {
        assertThrows(IllegalArgumentException.class, () -> new LimiteRecurso(1, 0, 2, AGORA, "op"));
        assertThrows(IllegalArgumentException.class,
                () -> new LimiteRecurso(1, 2, 2, AGORA, " ".repeat(2)));
        var nova = new NovaDistribuicaoRecurso(1, 10, 11, 1, 770, AGORA, " op-1 ");
        var solicitada = nova.comoDistribuicao(9);
        assertEquals("op-1", solicitada.operacaoSolicitacaoId());
        assertThrows(IllegalStateException.class, () -> solicitada.recusar(770, AGORA, "", "dec-1")
                .executar(770, AGORA, "exec-1"));
        assertThrows(IllegalArgumentException.class, () -> solicitada.aprovar(0, AGORA, "", "dec-1"));
    }

    private static GestaoDistribuicaoRecursos gestao(RepositorioFalso repo, boolean coordenador) {
        IdentidadeParaAdministrativo identidade = new IdentidadeParaAdministrativo() {
            private SessaoAdministrativa exigir() {
                if (!coordenador) throw new SecurityException("Somente coordenador ativo.");
                return new SessaoAdministrativa(770, 880001);
            }
            @Override public SessaoAdministrativa exigirContaAtiva(Object sessao) { return exigir(); }
            @Override public SessaoAdministrativa exigirCoordenadorAtivo(Object sessao) { return exigir(); }
            @Override public boolean pessoaExiste(Object sessao, long pessoaId) { return false; }
        };
        return new GestaoDistribuicaoRecursos(identidade, repo, Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    private static final class RepositorioFalso implements RepositorioDistribuicaoRecursos {
        private final java.util.Map<Long, Recurso> recursos = new java.util.HashMap<>();
        private final java.util.Map<Long, CentroCusto> centros = new java.util.HashMap<>();
        private LimiteRecurso limite;
        private DistribuicaoRecurso distribuicao;
        private int escritas;
        private RepositorioFalso() {
            recursos.put(1L, new Recurso(1, "R1", "Projetor", "TI", true));
            centros.put(10L, new CentroCusto(10, "CC-A", "Origem", 2, true));
            centros.put(11L, new CentroCusto(11, "CC-B", "Destino", 2, true));
        }
        @Override public Optional<Recurso> consultarRecurso(long id) { return Optional.ofNullable(recursos.get(id)); }
        @Override public Optional<CentroCusto> consultarCentroCusto(long id) { return Optional.ofNullable(centros.get(id)); }
        @Override public Optional<LimiteRecurso> consultarLimite(long id) { return Optional.ofNullable(limite); }
        @Override public Optional<DistribuicaoRecurso> consultarSolicitacaoPorOperacao(String id) { return Optional.empty(); }
        @Override public Optional<DistribuicaoRecurso> consultarDistribuicao(long id) { return Optional.ofNullable(distribuicao); }
        @Override public LimiteRecurso definirLimite(LimiteRecurso novo) { escritas++; limite = novo; return novo; }
        @Override public DistribuicaoRecurso solicitar(NovaDistribuicaoRecurso nova) {
            escritas++; distribuicao = nova.comoDistribuicao(1); return distribuicao;
        }
        @Override public DistribuicaoRecurso decidir(long id, EstadoDistribuicaoRecurso decisao,
                long autor, Instant instante, String motivo, String op) {
            escritas++;
            distribuicao = decisao == EstadoDistribuicaoRecurso.APROVADA
                    ? distribuicao.aprovar(autor, instante, motivo, op)
                    : distribuicao.recusar(autor, instante, motivo, op);
            return distribuicao;
        }
        @Override public DistribuicaoRecurso executar(long id, long autor, Instant instante, String op) {
            escritas++; distribuicao = distribuicao.executar(autor, instante, op); return distribuicao;
        }
    }
}
