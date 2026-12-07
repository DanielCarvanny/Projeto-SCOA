package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.*;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class GestaoPatrimonioTest {
    private static final Instant AGORA = Instant.parse("2026-11-28T14:00:00Z");

    @Test
    void tomboENormalizadoEValidaFormato() {
        assertEquals("TOMBO2026", BemPatrimonial.normalizarTombo("  tombo2026  "));
        var primeiro = BemPatrimonial.novo(1, TipoProduto.MATERIAL_PERMANENTE, " xyz123 ",
                10, 7, AGORA, "inventario", "tomb-1");
        var equivalente = BemPatrimonial.novo(1, TipoProduto.MATERIAL_PERMANENTE, "XYZ123",
                10, 7, AGORA, "inventario", "tomb-1");
        assertEquals(primeiro.numeroTombo(), equivalente.numeroTombo());
        assertThrows(IllegalArgumentException.class, () -> BemPatrimonial.normalizarTombo("AB-12"));
        assertThrows(IllegalArgumentException.class, () -> BemPatrimonial.normalizarTombo(" "));
    }

    @Test
    void bemExigeProdutoPermanenteESetorPositivo() {
        assertThrows(IllegalArgumentException.class, () -> BemPatrimonial.novo(1,
                TipoProduto.MATERIAL_CONSUMO, "T1", 10, 7, AGORA, "inventario", "tomb-1"));
        assertThrows(IllegalArgumentException.class, () -> BemPatrimonial.novo(1,
                TipoProduto.MATERIAL_PERMANENTE, "T1", 0, 7, AGORA, "inventario", "tomb-1"));
    }

    @Test
    void setorInexistenteOuInativoImpedeTombamentoEDestino() {
        var setores = new SetoresFalsos();
        setores.itens.put(10L, new SetorParaPatrimonio(10, "S-10", "Setor dez", true));
        setores.itens.put(11L, new SetorParaPatrimonio(11, "S-11", "Setor onze", false));
        var gestao = gestao(setores, new RepositorioFalso());

        assertThrows(IllegalArgumentException.class, () -> gestao.tombar(new Object(), 1, "B1", 99, "origem", "op1"));
        assertThrows(IllegalArgumentException.class, () -> gestao.tombar(new Object(), 1, "B1", 11, "origem", "op2"));
        assertThrows(IllegalArgumentException.class, () -> gestao.transferir(new Object(), 30, 99, "origem", "op3"));
        assertThrows(IllegalArgumentException.class, () -> gestao.transferir(new Object(), 30, 11, "origem", "op4"));
    }

    @Test
    void transferenciaAoMesmoSetorERecusada() {
        var setores = new SetoresFalsos();
        setores.itens.put(10L, new SetorParaPatrimonio(10, "S-10", "Setor dez", true));
        var repositorio = new RepositorioFalso();
        var gestao = gestao(setores, repositorio);

        assertThrows(IllegalArgumentException.class, () -> gestao.transferir(new Object(), 30, 10, "origem", "op1"));
        assertTrue(repositorio.transferencias.isEmpty());
    }

    @Test
    void baixaExigeJustificativaDeDezAQuinhentosCaracteresAparados() {
        assertEquals("Motivo válido", new BaixaBem(0, 30, "  Motivo válido  ", 7,
                AGORA, "origem", "baixa-1").justificativa());
        assertThrows(IllegalArgumentException.class, () -> new BaixaBem(0, 30, "curta", 7,
                AGORA, "origem", "baixa-2"));
        assertThrows(IllegalArgumentException.class, () -> new BaixaBem(0, 30, "x".repeat(501), 7,
                AGORA, "origem", "baixa-3"));
    }

    @Test
    void baixaTornaBemIndisponivelENaoPodeRepetirComDadosDiferentes() {
        var setores = new SetoresFalsos();
        var repositorio = new RepositorioFalso();
        var gestao = gestao(setores, repositorio);
        var baixa = gestao.baixar(new Object(), 30, "Bem sem condição de uso", "vistoria", "baixa-1");

        assertEquals("Bem sem condição de uso", baixa.justificativa());
        assertEquals(SituacaoBem.BAIXADO, gestao.consultarBem(30).situacao());
        assertThrows(IllegalStateException.class,
                () -> gestao.baixar(new Object(), 30, "Outro motivo diferente", "vistoria", "baixa-1"));
        assertThrows(IllegalStateException.class,
                () -> gestao.transferir(new Object(), 30, 11, "vistoria", "tr-1"));
    }

    private static GestaoPatrimonio gestao(SetoresFalsos setores, RepositorioFalso repositorio) {
        IdentidadeParaMovimentacao identidade = sessao -> 7;
        return new GestaoPatrimonio(identidade, setores, repositorio,
                Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    private static final class SetoresFalsos implements SetoresInstitucionais {
        private final Map<Long, SetorParaPatrimonio> itens = new HashMap<>();
        @Override public Optional<SetorParaPatrimonio> consultar(long id) { return Optional.ofNullable(itens.get(id)); }
    }

    private static final class RepositorioFalso implements RepositorioPatrimonio {
        private BemPatrimonial bem = new BemPatrimonial(30, 20, "BEM30", 10, SituacaoBem.DISPONIVEL,
                7, AGORA, "inventario", "tomb-30", TipoProduto.MATERIAL_PERMANENTE);
        private final List<TransferenciaBem> transferencias = new ArrayList<>();
        private BaixaBem baixa;
        @Override public BemPatrimonial tombar(long produtoId, String numeroTombo, long setorId, long autor, Instant instante, String origem, String op) { throw new UnsupportedOperationException(); }
        @Override public Optional<BemPatrimonial> consultarBem(long id) { return id == bem.id() ? Optional.of(bem) : Optional.empty(); }
        @Override public Optional<BemPatrimonial> consultarBemPorOperacao(String op) { return Optional.empty(); }
        @Override public List<BemPatrimonial> listarBensPorSetor(long setorId) { return List.of(bem); }
        @Override public TransferenciaBem transferir(long bemId, long destino, long autor, Instant instante, String origem, String op) {
            var evento = new TransferenciaBem(transferencias.size() + 1, bemId, bem.setorId(), destino, autor, instante, origem, op);
            transferencias.add(evento);
            bem = new BemPatrimonial(bem.id(), bem.produtoId(), bem.numeroTombo(), destino, bem.situacao(),
                    autor, instante, origem, op, bem.tipoProduto());
            return evento;
        }
        @Override public List<TransferenciaBem> historicoTransferencias(long bemId) { return List.copyOf(transferencias); }
        @Override public List<TransferenciaBem> historicoTransferenciasDoSetor(long setorId) { return List.copyOf(transferencias); }
        @Override public Optional<TransferenciaBem> consultarTransferenciaPorOperacao(String op) { return Optional.empty(); }
        @Override public BaixaBem baixar(long bemId, String justificativa, long autor, Instant instante, String origem, String op) {
            baixa = new BaixaBem(1, bemId, justificativa, autor, instante, origem, op);
            bem = new BemPatrimonial(bem.id(), bem.produtoId(), bem.numeroTombo(), bem.setorId(), SituacaoBem.BAIXADO,
                    autor, instante, origem, op, bem.tipoProduto());
            return baixa;
        }
        @Override public Optional<BaixaBem> consultarBaixaPorOperacao(String op) { return Optional.ofNullable(baixa); }
    }
}
