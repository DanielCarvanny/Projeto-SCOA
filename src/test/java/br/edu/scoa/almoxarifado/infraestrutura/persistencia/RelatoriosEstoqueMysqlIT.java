package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.CatalogoAdministrativo;
import br.edu.scoa.administrativo.aplicacao.GestaoAdministrativa;
import br.edu.scoa.administrativo.aplicacao.IdentidadeParaAdministrativo;
import br.edu.scoa.administrativo.infraestrutura.persistencia.MigracoesAdministrativo;
import br.edu.scoa.administrativo.infraestrutura.persistencia.RepositorioAdministrativoMysql;
import br.edu.scoa.almoxarifado.aplicacao.*;
import br.edu.scoa.almoxarifado.dominio.AlertaEstoque;
import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;
import br.edu.scoa.almoxarifado.dominio.SituacaoBem;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RelatoriosEstoqueMysqlIT {
    private static final Object SESSAO = new Object();
    private static final Instant AGORA = Instant.parse("2026-11-28T14:00:00Z");
    private static ConfiguracaoBanco banco;
    private GestaoAlmoxarifado cadastros;
    private GestaoEstoque estoque;
    private GestaoPatrimonio patrimonio;
    private GestaoAdministrativa administrativo;
    private RepositorioAdministrativoMysql catalogo;
    private RelatoriosEstoque relatorios;
    private long produtoPermanente;
    private long produtoConsumo;
    private long setorUm;
    private long setorDois;
    private long setorTres;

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
        var identidadeAlmoxarifado = (IdentidadeParaMovimentacao) sessao -> 770;
        var identidadeAdministrativa = new IdentidadeFalsa();
        cadastros = new GestaoAlmoxarifado(new RepositorioAlmoxarifadoMysql(banco));
        var local = cadastros.cadastrarLocalizacao("Relatório " + UUID.randomUUID(), "Teste de relatórios.");
        produtoPermanente = cadastros.cadastrarProduto("Notebook " + UUID.randomUUID(),
                TipoProduto.MATERIAL_PERMANENTE, "UN", null, local.id(), 1, 20).id();
        produtoConsumo = cadastros.cadastrarProduto("Papel " + UUID.randomUUID(),
                TipoProduto.MATERIAL_CONSUMO, "UN", null, local.id(), 2, 20).id();
        estoque = new GestaoEstoque(identidadeAlmoxarifado, new RepositorioMovimentacoesEstoqueMysql(banco),
                Clock.fixed(AGORA, ZoneOffset.UTC));
        catalogo = new RepositorioAdministrativoMysql(banco);
        administrativo = new GestaoAdministrativa(identidadeAdministrativa, catalogo);
        setorUm = criarSetor("Um").id();
        setorDois = criarSetor("Dois").id();
        setorTres = criarSetor("Três").id();
        patrimonio = new GestaoPatrimonio(identidadeAlmoxarifado,
                new CatalogoAdministrativoParaPatrimonio(catalogo), new RepositorioPatrimonioMysql(banco),
                Clock.fixed(AGORA, ZoneOffset.UTC));
        relatorios = new RelatoriosEstoque(identidadeAlmoxarifado,
                new CatalogoAdministrativoParaPatrimonio(catalogo), new RepositorioRelatoriosEstoqueMysql(banco));
    }

    @Test
    void conciliaSaldoComFluxosReaisEReportaDivergenciaSemCorrigir() throws Exception {
        estoque.entrada(SESSAO, produtoPermanente, 5, "recebimento", "rel-entrada-1");
        estoque.saida(SESSAO, produtoPermanente, 2, "consumo", "rel-saida-1");
        var tombo = patrimonio.tombar(SESSAO, produtoPermanente, "RELATORIO1", setorUm, "tombamento", "rel-tombo-1");
        assertEquals(1, tombo.id() > 0 ? scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='MT:rel-tombo-1'") : 0);

        var reconciliada = linhaProduto(relatorios.saldos(SESSAO), produtoPermanente);
        assertEquals(2, reconciliada.saldoPersistido());
        assertEquals(5, reconciliada.totalEntradas());
        assertEquals(3, reconciliada.totalSaidas());
        assertTrue(reconciliada.reconciliado());
        assertEquals(AlertaEstoque.NORMAL, reconciliada.alerta());

        try (var c = banco.abrir(); var q = c.prepareStatement("UPDATE produto SET saldo=saldo+1 WHERE id=?")) {
            q.setLong(1, produtoPermanente);
            assertEquals(1, q.executeUpdate());
        }
        var divergente = linhaProduto(relatorios.saldos(SESSAO), produtoPermanente);
        assertFalse(divergente.reconciliado());
        assertEquals(1, divergente.divergencia());
        assertEquals(3, divergente.saldoPersistido(), "Relatório deve ser somente leitura.");
        assertEquals(1, relatorios.saldos(SESSAO).produtosDivergentes());
    }

    @Test
    void listaMovimentacoesEmOrdemUtcEAplicaFiltrosProdutoTipoEPeriodo() {
        estoque.entrada(SESSAO, produtoPermanente, 3, "entrada a", "rel-mov-a");
        estoque.saida(SESSAO, produtoPermanente, 1, "saida", "rel-mov-b");
        estoque.entrada(SESSAO, produtoConsumo, 4, "entrada outro", "rel-mov-c");
        Instant fim = AGORA.plusSeconds(1);
        var filtro = new FiltroMovimentacoesEstoque(produtoPermanente, null, AGORA, fim);
        var itens = relatorios.movimentacoes(SESSAO, filtro);

        assertEquals(2, itens.size());
        assertEquals(TipoMovimentacao.ENTRADA, itens.getFirst().tipo());
        assertEquals(TipoMovimentacao.SAIDA, itens.getLast().tipo());
        assertTrue(itens.getFirst().instanteUtc().isBefore(itens.getLast().instanteUtc())
                || (itens.getFirst().instanteUtc().equals(itens.getLast().instanteUtc())
                && itens.getFirst().id() < itens.getLast().id()));
        assertEquals(1, relatorios.movimentacoes(SESSAO,
                new FiltroMovimentacoesEstoque(produtoPermanente, TipoMovimentacao.SAIDA, AGORA, fim)).size());
        assertTrue(relatorios.movimentacoes(SESSAO,
                new FiltroMovimentacoesEstoque(null, null, fim, fim.plusSeconds(1))).isEmpty());
    }

    @Test
    void relataBensHistoricoETotaisDoSetorConsultadoPeloContratoReal() {
        estoque.entrada(SESSAO, produtoPermanente, 2, "entrada", "rel-pat-entrada");
        var bem = patrimonio.tombar(SESSAO, produtoPermanente, "RELPATRIMONIO", setorUm,
                "tombamento", "rel-pat-tombo");
        patrimonio.transferir(SESSAO, bem.id(), setorDois, "transferência", "rel-pat-tr-1");
        patrimonio.transferir(SESSAO, bem.id(), setorTres, "transferência", "rel-pat-tr-2");

        var atual = relatorios.bensDoSetor(SESSAO, setorTres);
        assertEquals(setorTres, atual.setor().id());
        assertEquals(1, atual.totalBens());
        assertEquals(1, atual.totalDisponiveis());
        assertEquals(2, atual.bens().getFirst().transferencias().size());
        assertTrue(atual.bens().getFirst().historicoConfereSetorAtual());

        patrimonio.baixar(SESSAO, bem.id(), "Equipamento sem recuperação", "vistoria", "rel-pat-baixa");
        var baixados = relatorios.bensDoSetor(SESSAO, setorTres);
        assertEquals(1, baixados.totalBaixados());
        assertEquals(SituacaoBem.BAIXADO, baixados.bens().getFirst().bem().situacao());
        assertTrue(relatorios.bensDoSetor(SESSAO, setorUm).bens().isEmpty());
    }

    @Test
    void rejeitaSetorInexistenteInativoEFalhaDoContrato() {
        assertThrows(IllegalArgumentException.class, () -> relatorios.bensDoSetor(SESSAO, Long.MAX_VALUE));
        administrativo.alterarAtivoSetor(SESSAO, setorUm, false);
        assertThrows(IllegalArgumentException.class, () -> relatorios.bensDoSetor(SESSAO, setorUm));

        CatalogoAdministrativo catalogoIndisponivel = new CatalogoAdministrativo() {
            @Override public java.util.Optional<br.edu.scoa.administrativo.aplicacao.SetorParaAlmoxarifado>
            consultarSetorParaAlmoxarifado(long id) { throw new IllegalStateException("Catálogo indisponível."); }
            @Override public java.util.Optional<br.edu.scoa.administrativo.aplicacao.CentroCustoParaAlmoxarifado>
            consultarCentroCustoParaAlmoxarifado(long id) { throw new IllegalStateException("Catálogo indisponível."); }
        };
        var contratoComFalha = new RelatoriosEstoque(sessao -> 770,
                new CatalogoAdministrativoParaPatrimonio(catalogoIndisponivel),
                new RepositorioRelatoriosEstoqueMysql(banco));
        var erro = assertThrows(IllegalStateException.class, () -> contratoComFalha.bensDoSetor(SESSAO, setorDois));
        assertEquals("Catálogo indisponível.", erro.getMessage());
    }

    private LinhaRelatorioSaldo linhaProduto(RelatorioSaldosEstoque relatorio, long produtoId) {
        return relatorio.produtos().stream().filter(item -> item.produtoId() == produtoId).findFirst().orElseThrow();
    }

    private br.edu.scoa.administrativo.dominio.Setor criarSetor(String sufixo) {
        String id = UUID.randomUUID().toString().replace("-", "");
        return administrativo.cadastrarSetor(SESSAO, "R-" + id, "Setor " + sufixo + " " + id,
                "Setor de teste de relatório.");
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
