package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.GestaoAdministrativa;
import br.edu.scoa.administrativo.aplicacao.IdentidadeParaAdministrativo;
import br.edu.scoa.administrativo.infraestrutura.persistencia.MigracoesAdministrativo;
import br.edu.scoa.administrativo.infraestrutura.persistencia.RepositorioAdministrativoMysql;
import br.edu.scoa.almoxarifado.aplicacao.*;
import br.edu.scoa.almoxarifado.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class PatrimonioMysqlIT {
    private static final Instant AGORA = Instant.parse("2026-11-28T14:00:00Z");
    private static ConfiguracaoBanco banco;
    private GestaoAlmoxarifado cadastros;
    private GestaoEstoque estoque;
    private GestaoAdministrativa gestaoAdministrativa;
    private RepositorioAdministrativoMysql catalogoReal;
    private GestaoPatrimonio patrimonio;
    private long produtoPermanente;
    private long produtoConsumo;
    private long setorOrigem;
    private long setorDestino;
    private final Object sessao = new Object();

    @BeforeAll
    static void migrar() {
        var ambiente = System.getenv();
        if (!"CONFIRMO_BANCO_DESCARTAVEL".equals(ambiente.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(ambiente.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(ambiente.get("SCOA_TEST_USER"))) {
            throw new IllegalStateException("Exige banco descartável scoa_test.");
        }
        banco = ConfiguracaoBanco.doAmbiente(ambiente, "SCOA_TEST_");
        MigracoesAdministrativo.configurar(banco).migrate();
        MigracoesAlmoxarifado.configurar(banco).migrate();
    }

    @BeforeEach
    void preparar() throws Exception {
        try (var c = banco.abrir(); var q = c.createStatement()) {
            assertEquals("scoa_test", c.getCatalog());
            q.executeUpdate("DELETE FROM baixa_bem");
            q.executeUpdate("DELETE FROM transferencia_bem");
            q.executeUpdate("DELETE FROM bem_patrimonial");
            q.executeUpdate("DELETE FROM devolucao_material");
            q.executeUpdate("DELETE FROM retirada_material");
            q.executeUpdate("DELETE FROM movimentacao_estoque");
            q.executeUpdate("DELETE FROM produto");
            q.executeUpdate("DELETE FROM localizacao");
        }
        cadastros = new GestaoAlmoxarifado(new RepositorioAlmoxarifadoMysql(banco));
        var local = cadastros.cadastrarLocalizacao("Patrimônio-" + UUID.randomUUID(), "");
        produtoPermanente = cadastros.cadastrarProduto("Notebook " + UUID.randomUUID(),
                TipoProduto.MATERIAL_PERMANENTE, "UN", null, local.id(), 0, 100).id();
        produtoConsumo = cadastros.cadastrarProduto("Papel " + UUID.randomUUID(),
                TipoProduto.MATERIAL_CONSUMO, "UN", null, local.id(), 0, 100).id();
        IdentidadeParaMovimentacao identidade = sessao -> 770;
        estoque = new GestaoEstoque(identidade, new RepositorioMovimentacoesEstoqueMysql(banco),
                Clock.fixed(AGORA, ZoneOffset.UTC));
        estoque.entrada(sessao, produtoPermanente, 5, "reposicao", "entrada-permanente-" + UUID.randomUUID());
        estoque.entrada(sessao, produtoConsumo, 5, "reposicao", "entrada-consumo-" + UUID.randomUUID());

        var identidadeAdministrativa = new IdentidadeFalsa();
        var repositorioAdmin = new RepositorioAdministrativoMysql(banco);
        gestaoAdministrativa = new GestaoAdministrativa(identidadeAdministrativa, repositorioAdmin);
        setorOrigem = criarSetor("Origem").id();
        setorDestino = criarSetor("Destino").id();
        catalogoReal = repositorioAdmin;
        patrimonio = new GestaoPatrimonio(identidade, new CatalogoAdministrativoParaPatrimonio(catalogoReal),
                new RepositorioPatrimonioMysql(banco), Clock.fixed(AGORA, ZoneOffset.UTC));
    }

    @Test
    void v006CriaTabelasSemFkDeSetorEContratoRealLocalizaSetor() throws Exception {
        assertTrue(MigracoesAlmoxarifado.configurar(banco).info().applied().length >= 6);
        assertEquals(1, scalar("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='bem_patrimonial'"));
        var setor = new CatalogoAdministrativoParaPatrimonio(catalogoReal).consultar(setorOrigem).orElseThrow();
        assertEquals(setorOrigem, setor.id());
        assertTrue(setor.estaAtivo());
        assertEquals(1, scalar("SELECT COUNT(*) FROM information_schema.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='bem_patrimonial' " +
                "AND COLUMN_NAME='produto_id' AND REFERENCED_TABLE_NAME='produto'"));
        assertEquals(0, scalar("SELECT COUNT(*) FROM information_schema.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('bem_patrimonial','transferencia_bem','baixa_bem') " +
                "AND COLUMN_NAME LIKE '%setor%' AND REFERENCED_TABLE_NAME IS NOT NULL"));
    }

    @Test
    void tombamentoReduzSaldoERegistraSaidaUmaUnicaVezComContratoAdministrativoReal() throws Exception {
        var tombado = patrimonio.tombar(sessao, produtoPermanente, "  note2026  ", setorOrigem,
                "inventario", "tomb-op-1");
        var repetido = patrimonio.tombar(sessao, produtoPermanente, "NOTE2026", setorOrigem,
                "inventario", "tomb-op-1");

        assertEquals(tombado, repetido);
        assertEquals("NOTE2026", tombado.numeroTombo());
        assertEquals(4, saldo(produtoPermanente));
        assertEquals(1, scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='MT:tomb-op-1' AND tipo='SAIDA' AND quantidade=1"));
        assertEquals(1, scalar("SELECT COUNT(*) FROM bem_patrimonial WHERE operacao_id='tomb-op-1'"));
        assertEquals(tombado, patrimonio.listarBensPorSetor(setorOrigem).getFirst());
    }

    @Test
    void recusaTomboDuplicadoConsumoProdutoInativoESaldoInsuficiente() throws Exception {
        var primeiro = patrimonio.tombar(sessao, produtoPermanente, "TOMBODUP", setorOrigem, "inventario", "op-1");
        assertThrows(IllegalStateException.class,
                () -> patrimonio.tombar(sessao, produtoPermanente, "tombodup", setorOrigem, "inventario", "op-2"));
        assertThrows(IllegalArgumentException.class,
                () -> patrimonio.tombar(sessao, produtoConsumo, "CONSUMO1", setorOrigem, "inventario", "op-3"));
        long semSaldo = cadastros.cadastrarProduto("Permanente sem saldo " + UUID.randomUUID(),
                TipoProduto.MATERIAL_PERMANENTE, "UN", null,
                cadastros.consultarProdutos().getFirst().localizacaoId(), 0, 0).id();
        assertThrows(IllegalStateException.class,
                () -> patrimonio.tombar(sessao, semSaldo, "SEMSALDO", setorOrigem, "inventario", "op-4"));
        try (var c = banco.abrir(); var q = c.prepareStatement("UPDATE produto SET ativo=FALSE WHERE id=?")) {
            q.setLong(1, produtoPermanente);
            q.executeUpdate();
        }
        assertThrows(IllegalArgumentException.class,
                () -> patrimonio.tombar(sessao, produtoPermanente, "INATIVO", setorOrigem, "inventario", "op-5"));
        assertEquals(4, saldo(produtoPermanente));
        assertEquals(1, scalar("SELECT COUNT(*) FROM bem_patrimonial WHERE id=" + primeiro.id()));
        assertEquals(1, scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='MT:op-1'"));
    }

    @Test
    void transferenciaRegistraHistoricoEBaixaIdempotenteNaoDevolveEstoque() throws Exception {
        var bem = patrimonio.tombar(sessao, produtoPermanente, "TTRBX", setorOrigem, "inventario", "tomb-tr-bx");
        var transferencia = patrimonio.transferir(sessao, bem.id(), setorDestino, "movimentacao interna", "tr-1");
        assertEquals(transferencia, patrimonio.transferir(sessao, bem.id(), setorDestino,
                "movimentacao interna", "tr-1"));
        assertThrows(IllegalStateException.class, () -> patrimonio.transferir(sessao, bem.id(), setorOrigem,
                "dados diferentes", "tr-1"));
        assertEquals(1, patrimonio.historicoTransferencias(bem.id()).size());
        assertEquals(1, patrimonio.historicoTransferenciasDoSetor(setorOrigem).size());
        assertEquals(1, patrimonio.historicoTransferenciasDoSetor(setorDestino).size());
        assertEquals(setorDestino, patrimonio.consultarBem(bem.id()).setorId());

        var baixa = patrimonio.baixar(sessao, bem.id(), "Equipamento sem condição de uso", "vistoria", "bx-1");
        assertEquals(baixa, patrimonio.baixar(sessao, bem.id(), "Equipamento sem condição de uso",
                "vistoria", "bx-1"));
        assertThrows(IllegalStateException.class, () -> patrimonio.baixar(sessao, bem.id(),
                "Outro motivo de baixa diferente", "vistoria", "bx-1"));
        assertThrows(IllegalStateException.class, () -> patrimonio.transferir(sessao, bem.id(), setorOrigem,
                "movimentacao", "tr-2"));
        assertEquals(SituacaoBem.BAIXADO, patrimonio.consultarBem(bem.id()).situacao());
        assertEquals(4, saldo(produtoPermanente));
        assertEquals(1, scalar("SELECT COUNT(*) FROM baixa_bem WHERE bem_id=" + bem.id()));
    }

    @Test
    void tombamentosConcorrentesComMesmoOperacaoIdReduzemSaldoUmaVez() throws Exception {
        var barreira = new CountDownLatch(1);
        var piscina = Executors.newFixedThreadPool(2);
        try {
            var a = piscina.submit(() -> tombarAposBarreira(barreira));
            var b = piscina.submit(() -> tombarAposBarreira(barreira));
            barreira.countDown();
            assertEquals(a.get().id(), b.get().id());
            assertEquals(4, saldo(produtoPermanente));
            assertEquals(1, scalar("SELECT COUNT(*) FROM bem_patrimonial WHERE operacao_id='tombo-concorrente'"));
            assertEquals(1, scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='MT:tombo-concorrente'"));
        } finally { piscina.shutdownNow(); }
    }

    @Test
    void transferenciaEBaixaConcorrentesNaoDeixamBemEmEstadoInconsistente() throws Exception {
        var bem = patrimonio.tombar(sessao, produtoPermanente, "CONCORRTB", setorOrigem, "inventario", "tomb-concorr-tb");
        var barreira = new CountDownLatch(1);
        var piscina = Executors.newFixedThreadPool(2);
        try {
            var transferir = piscina.submit(() -> executarAposBarreira(barreira,
                    () -> patrimonio.transferir(sessao, bem.id(), setorDestino, "mov", "corrida-transferencia")));
            var baixar = piscina.submit(() -> executarAposBarreira(barreira,
                    () -> patrimonio.baixar(sessao, bem.id(), "Baixa por dano irreparável", "vistoria", "corrida-baixa")));
            barreira.countDown();
            boolean transferenciaConcluida = transferir.get();
            boolean baixaConcluida = baixar.get();
            assertNotEquals(transferenciaConcluida, baixaConcluida);
            var atual = patrimonio.consultarBem(bem.id());
            if (baixaConcluida) {
                assertEquals(SituacaoBem.BAIXADO, atual.situacao());
                assertEquals(setorOrigem, atual.setorId());
            } else {
                assertEquals(SituacaoBem.DISPONIVEL, atual.situacao());
                assertEquals(setorDestino, atual.setorId());
            }
            assertEquals(1, scalar("SELECT (SELECT COUNT(*) FROM baixa_bem WHERE bem_id=" + bem.id() + ") + " +
                    "(SELECT COUNT(*) FROM transferencia_bem WHERE bem_id=" + bem.id() + ")"));
        } finally { piscina.shutdownNow(); }
    }

    private BemPatrimonial tombarAposBarreira(CountDownLatch barreira) {
        try {
            barreira.await();
            return patrimonio.tombar(sessao, produtoPermanente, "TOMBOCONCORRENTE", setorOrigem,
                    "inventario", "tombo-concorrente");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private boolean executarAposBarreira(CountDownLatch barreira, Runnable operacao) {
        try {
            barreira.await();
            operacao.run();
            return true;
        } catch (IllegalStateException | IllegalArgumentException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    private br.edu.scoa.administrativo.dominio.Setor criarSetor(String sufixo) {
        String id = UUID.randomUUID().toString().replace("-", "");
        return gestaoAdministrativa.cadastrarSetor(sessao, "T-" + id,
                "Setor " + sufixo, "Setor para teste de patrimônio.");
    }

    private int saldo(long produtoId) throws Exception {
        return scalar("SELECT saldo FROM produto WHERE id=" + produtoId);
    }

    private int scalar(String sql) throws Exception {
        try (var c = banco.abrir(); var q = c.createStatement(); var r = q.executeQuery(sql)) {
            assertTrue(r.next());
            return r.getInt(1);
        }
    }

    private static final class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        @Override public br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa exigirContaAtiva(Object s) {
            return new br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa(770, 880001);
        }
        @Override public br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa exigirCoordenadorAtivo(Object s) {
            return new br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa(770, 880001);
        }
        @Override public boolean pessoaExiste(Object s, long id) { return id == 880001; }
    }
}
