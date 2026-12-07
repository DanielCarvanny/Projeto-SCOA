package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.*;
import br.edu.scoa.administrativo.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AdministrativoMysqlIT {
    private static ConfiguracaoBanco banco;
    private RepositorioAdministrativoMysql repositorio;
    private GestaoAdministrativa gestao;
    private Setor setor;
    private CentroCusto centro;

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
    }

    @BeforeEach
    void preparar() throws Exception {
        repositorio = new RepositorioAdministrativoMysql(banco);
        try (var c = banco.abrir(); var q = c.createStatement()) {
            assertEquals("scoa_test", c.getCatalog());
            q.executeUpdate("DELETE FROM operacao_distribuicao");
            q.executeUpdate("DELETE FROM distribuicao_recurso");
            q.executeUpdate("DELETE FROM limite_recurso");
            q.executeUpdate("DELETE FROM operacao_folha");
            q.executeUpdate("DELETE FROM resultado_folha_rubrica");
            q.executeUpdate("DELETE FROM resultado_folha_funcionario");
            q.executeUpdate("DELETE FROM calculo_folha");
            q.executeUpdate("DELETE FROM parametro_remuneratorio");
            q.executeUpdate("DELETE FROM rubrica_remuneratoria");
            q.executeUpdate("DELETE FROM competencia_folha");
            q.executeUpdate("DELETE FROM funcionario");
            q.executeUpdate("DELETE FROM centro_custo");
            q.executeUpdate("DELETE FROM recurso");
            q.executeUpdate("DELETE FROM setor");
        }
        var identidade = new IdentidadeFalsa();
        gestao = new GestaoAdministrativa(identidade, repositorio);
        setor = gestao.cadastrarSetor(new Object(), "ADM-" + System.nanoTime(), "Administração", "Setor de demonstração");
        centro = gestao.cadastrarCentroCusto(new Object(), "CC-" + System.nanoTime(), "Operações", setor.id());
    }

    @Test
    void v002PersisteCadastrosUnicosEVinculosInternos() throws Exception {
        var funcionario = gestao.cadastrarFuncionario(new Object(), 880001, centro.id());
        var recurso = gestao.cadastrarRecurso(new Object(), "RES-" + System.nanoTime(), "Projetor", "Audiovisual");

        assertEquals(setor, gestao.consultarSetor(new Object(), setor.id()).orElseThrow());
        assertEquals(centro, gestao.consultarCentroCusto(new Object(), centro.id()).orElseThrow());
        assertEquals(funcionario, gestao.consultarFuncionario(new Object(), funcionario.id()).orElseThrow());
        assertEquals(recurso, gestao.consultarRecurso(new Object(), recurso.id()).orElseThrow());
        assertEquals(1, scalar("SELECT COUNT(*) FROM flyway_administrativo_schema_history WHERE version='002' AND success=TRUE"));

        assertThrows(IllegalStateException.class, () -> repositorio.salvar(Setor.novo(setor.codigo(), "Outro", "")));
        assertThrows(IllegalStateException.class, () -> repositorio.salvar(Funcionario.novo(880001, centro.id())));
        assertThrows(IllegalArgumentException.class, () -> repositorio.salvar(CentroCusto.novo("CC-INVALIDO", "Órfão", Long.MAX_VALUE)));
    }

    @Test
    void contratoDeConsultaParaAlmoxarifadoRetornaIdentificacaoESituacao() {
        CatalogoAdministrativo contrato = repositorio;
        var setorExterno = contrato.consultarSetorParaAlmoxarifado(setor.id()).orElseThrow();
        var centroExterno = contrato.consultarCentroCustoParaAlmoxarifado(centro.id()).orElseThrow();
        assertEquals(setor.codigo(), setorExterno.codigo());
        assertTrue(setorExterno.estaAtivo());
        assertEquals(centro.codigo(), centroExterno.codigo());
        assertTrue(centroExterno.estaAtivo());
        assertEquals(setor.id(), centroExterno.setorId());
        assertTrue(centroExterno.setorAtivo());
        gestao.alterarAtivoSetor(new Object(), setor.id(), false);
        assertFalse(contrato.consultarSetorParaAlmoxarifado(setor.id()).orElseThrow().estaAtivo());
        assertFalse(contrato.consultarCentroCustoParaAlmoxarifado(centro.id()).orElseThrow().setorAtivo());
        assertTrue(contrato.consultarCentroCustoParaAlmoxarifado(Long.MAX_VALUE).isEmpty());
    }

    @Test
    void alteracaoDeAtivoAceitaEstadoAtualEIdentificaIdInexistente() {
        assertEquals(setor, repositorio.alterarAtivoSetor(setor.id(), true));
        var inexistente = assertThrows(IllegalArgumentException.class,
                () -> repositorio.alterarAtivoSetor(Long.MAX_VALUE, false));
        assertEquals("Setor não encontrado.", inexistente.getMessage());
    }

    @Test
    void naoCriaFkNemSqlDeIdentidade() throws Exception {
        Map<String, String> referencias = new HashMap<>();
        String sql = "SELECT TABLE_NAME, REFERENCED_TABLE_NAME FROM information_schema.KEY_COLUMN_USAGE " +
                "WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('funcionario','setor','centro_custo','recurso') " +
                "AND REFERENCED_TABLE_NAME IS NOT NULL";
        try (var c = banco.abrir(); var q = c.createStatement(); var r = q.executeQuery(sql)) {
            while (r.next()) referencias.put(r.getString(1), r.getString(2));
        }
        assertEquals(Map.of("centro_custo", "setor", "funcionario", "centro_custo"), referencias);
    }

    private int scalar(String sql) throws Exception {
        try (var c = banco.abrir(); var q = c.createStatement(); var r = q.executeQuery(sql)) {
            assertTrue(r.next());
            return r.getInt(1);
        }
    }

    private static final class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        public SessaoAdministrativa exigirContaAtiva(Object sessao) { return new SessaoAdministrativa(770, 880001); }
        public SessaoAdministrativa exigirCoordenadorAtivo(Object sessao) { return new SessaoAdministrativa(770, 880001); }
        public boolean pessoaExiste(Object sessao, long pessoaId) { return pessoaId == 880001; }
    }
}
