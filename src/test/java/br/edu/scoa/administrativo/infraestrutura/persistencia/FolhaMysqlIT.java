package br.edu.scoa.administrativo.infraestrutura.persistencia;

import br.edu.scoa.administrativo.aplicacao.*;
import br.edu.scoa.administrativo.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class FolhaMysqlIT {
    private static final Object SESSAO=new Object();
    private static final Instant AGORA=Instant.parse("2026-11-28T16:30:00Z");
    private static ConfiguracaoBanco banco;
    private GestaoAdministrativa cadastros;
    private GestaoFolha folha;
    private long centroId;
    private long funcionarioId;

    @BeforeAll static void migrar() {
        var env=System.getenv();
        if(!"CONFIRMO_BANCO_DESCARTAVEL".equals(env.get("SCOA_TEST_CONFIRM"))
                || !"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(env.get("SCOA_TEST_URL"))
                || !"scoa_test".equals(env.get("SCOA_TEST_USER"))) throw new IllegalStateException("Exige banco descartável scoa_test.");
        banco=ConfiguracaoBanco.doAmbiente(env,"SCOA_TEST_");
        MigracoesAdministrativo.configurar(banco).migrate();
    }

    @BeforeEach void preparar() throws Exception {
        try(var c=banco.abrir();var q=c.createStatement()) {
            assertEquals("scoa_test",c.getCatalog());
            q.executeUpdate("DELETE FROM operacao_distribuicao");
            q.executeUpdate("DELETE FROM distribuicao_recurso");
            q.executeUpdate("DELETE FROM limite_recurso");
            q.executeUpdate("DELETE FROM emissao_folha");
            q.executeUpdate("DELETE FROM validacao_folha");
            q.executeUpdate("DELETE FROM operacao_folha");
            q.executeUpdate("DELETE FROM resultado_folha_rubrica");
            q.executeUpdate("DELETE FROM resultado_folha_funcionario");
            q.executeUpdate("DELETE FROM calculo_folha");
            q.executeUpdate("DELETE FROM parametro_remuneratorio");
            q.executeUpdate("DELETE FROM rubrica_remuneratoria");
            q.executeUpdate("DELETE FROM competencia_folha");
            q.executeUpdate("DELETE FROM funcionario"); q.executeUpdate("DELETE FROM centro_custo");
            q.executeUpdate("DELETE FROM recurso"); q.executeUpdate("DELETE FROM setor");
        }
        var identidade=new IdentidadeFalsa(true);
        var repoAdmin=new RepositorioAdministrativoMysql(banco);
        cadastros=new GestaoAdministrativa(identidade,repoAdmin);
        var setor=cadastros.cadastrarSetor(SESSAO,codigo("S"),"Setor folha","Teste sintético.");
        var centro=cadastros.cadastrarCentroCusto(SESSAO,codigo("C"),"Centro folha",setor.id()); centroId=centro.id();
        var funcionario=cadastros.cadastrarFuncionario(SESSAO,990001,centroId,TipoVinculoFuncionario.EFETIVO); funcionarioId=funcionario.id();
        folha=new GestaoFolha(identidade,(sessao,pessoaId)->true,new RepositorioFolhaMysql(banco),repoAdmin,Clock.fixed(AGORA,ZoneOffset.UTC));
    }

    @Test void v006InstalaEmBancoLimpoEAtualizaBancoExistenteV005() throws Exception {
        assertTrue(aplicada("004"));
        assertTrue(aplicada("005"));
        assertTrue(aplicada("006"));
        var raiz=bancoRaiz(); String limpo="scoa_adm03b_"+UUID.randomUUID().toString().replace("-","");
        try {
            criarSchema(raiz,limpo); var isolado=conexao(raiz,limpo);
            MigracoesAdministrativo.configurar(isolado).migrate();
            assertTrue(MigracoesAdministrativo.configurar(isolado).info().applied().length>=6);
            assertTrue(aplicadas(isolado,"006"));
        } finally { removerSchema(raiz,limpo); }
        String upgrade="scoa_adm03b_up_"+UUID.randomUUID().toString().replace("-","");
        try {
            criarSchema(raiz,upgrade); var isolado=conexao(raiz,upgrade);
            Flyway.configure().dataSource(isolado.url(),isolado.usuario(),isolado.senha())
                    .locations("classpath:db/administrativo").table("flyway_administrativo_schema_history")
                    .baselineVersion("0").baselineOnMigrate(true).target(MigrationVersion.fromVersion("3"))
                    .cleanDisabled(true).load().migrate();
            assertTrue(MigracoesAdministrativo.configurar(isolado).info().applied().length>=3);
            MigracoesAdministrativo.configurar(isolado).migrate();
            assertTrue(aplicadas(isolado,"004") && aplicadas(isolado,"005"));
            MigracoesAdministrativo.configurar(isolado).migrate();
            assertTrue(aplicadas(isolado,"004") && aplicadas(isolado,"005") && aplicadas(isolado,"006"));
        } finally { removerSchema(raiz,upgrade); }
    }

    @Test void validaEmiteEReexecutaSemAlterarCalculoNemDuplicarAuditoria() throws Exception {
        prepararParametro(1);
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"BONUS","Adicional",new BigDecimal("125.50"),LocalDate.of(2026,1,1),null,"ato","rubrica-03b-bonus");
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.DESCONTO,"DESC","Desconto",new BigDecimal("25.50"),LocalDate.of(2026,1,1),null,"ato","rubrica-03b-desc");
        var excluido=cadastros.cadastrarFuncionario(SESSAO,990002,centroId,TipoVinculoFuncionario.TERCEIRIZADO);
        var calculo=folha.calcular(SESSAO,competencia(),"fechamento","calc-03b");

        assertThrows(IllegalStateException.class,()->folha.emitirConsolidado(SESSAO,competencia(),"relatório","emissao-antes-validar"));
        assertThrows(IllegalArgumentException.class,()->folha.emitirDemonstrativo(SESSAO,competencia(),funcionarioId,"demonstrativo","demonstrativo-antes-validar"));
        assertEquals(0,scalar("SELECT COUNT(*) FROM emissao_folha"));

        var validacao=folha.validar(SESSAO,competencia(),"fechamento conferido","validacao-03b");
        var validacaoRepetida=folha.validar(SESSAO,competencia(),"fechamento conferido","validacao-03b");
        assertEquals(validacao.id(),validacaoRepetida.id());
        assertEquals(AGORA,validacao.instanteUtc());
        assertEquals(1,scalar("SELECT COUNT(*) FROM validacao_folha"));
        assertTrue(new RepositorioFolhaMysql(banco).competenciaValidada(competencia()));
        assertThrows(IllegalStateException.class,()->folha.validar(SESSAO,competencia(),"outro ato","validacao-divergente"));
        assertThrows(IllegalStateException.class,()->folha.calcular(SESSAO,competencia(),"recalcular","calc-depois-validar"));

        var consolidado=folha.emitirConsolidado(SESSAO,competencia(),"relatório aprovado","emissao-consolidado-03b");
        assertEquals(new BigDecimal("1125.50"),consolidado.totalBruto());
        assertEquals(new BigDecimal("25.50"),consolidado.totalDescontos());
        assertEquals(new BigDecimal("1100.00"),consolidado.totalLiquido());
        assertEquals(1,consolidado.elegiveis().size());
        assertEquals(1,consolidado.excluidos().size());
        assertEquals(excluido.id(),consolidado.excluidos().getFirst().funcionarioId());
        assertEquals("VINCULO_TERCEIRIZADO",consolidado.excluidos().getFirst().motivoExclusao());
        var consolidadoRepetido=folha.emitirConsolidado(SESSAO,competencia(),"relatório aprovado","emissao-consolidado-03b");
        assertEquals(consolidado.emissao().id(),consolidadoRepetido.emissao().id());

        var demonstrativo=folha.emitirDemonstrativo(SESSAO,competencia(),funcionarioId,"contracheque","emissao-individual-03b");
        assertEquals(new BigDecimal("1000.00"),demonstrativo.resultado().salarioBase());
        assertEquals(new BigDecimal("1125.50"),demonstrativo.resultado().bruto());
        assertEquals(new BigDecimal("25.50"),demonstrativo.resultado().totalDescontos());
        assertEquals(new BigDecimal("1100.00"),demonstrativo.resultado().liquido());
        assertEquals(AGORA,demonstrativo.emissao().instanteUtc());
        assertEquals(demonstrativo.emissao().id(),folha.emitirDemonstrativo(SESSAO,competencia(),funcionarioId,"contracheque","emissao-individual-03b").emissao().id());
        assertThrows(IllegalArgumentException.class,()->folha.emitirDemonstrativo(SESSAO,competencia(),excluido.id(),"contracheque","emissao-excluido-03b"));
        assertThrows(IllegalStateException.class,()->folha.emitirDemonstrativo(SESSAO,competencia(),funcionarioId,"outro conteúdo","emissao-consolidado-03b"));

        assertEquals(calculo.id(),new RepositorioFolhaMysql(banco).consultarCalculoAtivo(competencia()).orElseThrow().id());
        assertEquals(new BigDecimal("1100.00"),new RepositorioFolhaMysql(banco).consultarCalculoAtivo(competencia()).orElseThrow().totalLiquido());
        assertEquals(2,scalar("SELECT COUNT(*) FROM emissao_folha"));
        assertEquals(2,scalar("SELECT COUNT(*) FROM operacao_folha WHERE acao LIKE 'EMISSAO_%'"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM validacao_folha WHERE instante_utc='2026-11-28 16:30:00.000000'"));
    }

    @Test void contaAtivaSomenteEmiteProprioDemonstrativoENuncaConsolidado() {
        prepararParametro(1);
        var outro=cadastros.cadastrarFuncionario(SESSAO,990002,centroId,TipoVinculoFuncionario.EFETIVO);
        folha.definirParametro(SESSAO,outro.id(),new BigDecimal("800.00"),LocalDate.of(2026,1,1),null,"Ato salarial","param-outro-03b");
        folha.calcular(SESSAO,competencia(),"fechamento","calc-acesso-03b");
        folha.validar(SESSAO,competencia(),"conferência","validacao-acesso-03b");

        var propria=new GestaoFolha(new IdentidadeFalsa(false,990001),(s,p)->true,new RepositorioFolhaMysql(banco),new RepositorioAdministrativoMysql(banco),Clock.fixed(AGORA,ZoneOffset.UTC));
        assertEquals(funcionarioId,propria.emitirDemonstrativo(SESSAO,competencia(),funcionarioId,"próprio","demo-proprio-03b").resultado().funcionarioId());
        assertThrows(SecurityException.class,()->propria.emitirDemonstrativo(SESSAO,competencia(),outro.id(),"alheio","demo-alheio-03b"));
        assertThrows(SecurityException.class,()->propria.emitirConsolidado(SESSAO,competencia(),"consolidado","consolidado-negado-03b"));
        assertThrows(SecurityException.class,()->propria.validar(SESSAO,competencia(),"validação","validacao-negada-03b"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM emissao_folha"));
    }

    @Test void validacoesEEmissoesConcorrentesComMesmoOperacaoIdSaoIdempotentes() throws Exception {
        prepararParametro(1); folha.calcular(SESSAO,competencia(),"concorrência","calc-concorrencia-03b");
        var barreira=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->validarApos(barreira)); var b=pool.submit(()->validarApos(barreira)); barreira.countDown();
            assertEquals(a.get(10,TimeUnit.SECONDS).id(),b.get(10,TimeUnit.SECONDS).id());
            var c=Executors.newFixedThreadPool(2);
            try {
                var inicio=new CountDownLatch(1);
                var x=c.submit(()->emitirConsolidadoApos(inicio)); var y=c.submit(()->emitirConsolidadoApos(inicio)); inicio.countDown();
                assertEquals(x.get(10,TimeUnit.SECONDS).emissao().id(),y.get(10,TimeUnit.SECONDS).emissao().id());
            } finally { c.shutdownNow(); }
        } finally { pool.shutdownNow(); }
        assertEquals(1,scalar("SELECT COUNT(*) FROM validacao_folha"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM emissao_folha"));
        assertThrows(IllegalStateException.class,()->folha.emitirDemonstrativo(SESSAO,competencia(),funcionarioId,"conflito de ação","validacao-concorrente-03b"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM emissao_folha"));
    }

    @Test void persisteMemoriaDeParametrosRubricasTotaisEExclusoes() throws Exception {
        prepararParametro(1);
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"BONUS","Adicional demonstrativo",new BigDecimal("125.50"),LocalDate.of(2026,1,1),null,"ato demonstrativo","rubrica-bonus");
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.DESCONTO,"DESC","Desconto demonstrativo",new BigDecimal("25.50"),LocalDate.of(2026,1,1),null,"ato demonstrativo","rubrica-desc");
        var excluido=cadastros.cadastrarFuncionario(SESSAO,990002,centroId,TipoVinculoFuncionario.TERCEIRIZADO);
        var calculo=folha.calcular(SESSAO,competencia(),"fechamento simulado","calc-principal");
        assertEquals(new BigDecimal("1125.50"),calculo.totalBruto());
        assertEquals(new BigDecimal("25.50"),calculo.totalDescontos());
        assertEquals(new BigDecimal("1100.00"),calculo.totalLiquido());
        assertEquals(2,calculo.resultados().size());
        var elegivel=calculo.resultados().stream().filter(ResultadoFolhaFuncionario::elegivel).findFirst().orElseThrow();
        assertEquals("Ato salarial",elegivel.origemParametro());
        assertEquals(2,elegivel.rubricas().size());
        assertEquals(1,calculo.resultados().stream().filter(r->!r.elegivel()&&r.funcionarioId()==excluido.id()).count());
        assertEquals(2,scalar("SELECT COUNT(*) FROM resultado_folha_rubrica"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM resultado_folha_funcionario WHERE elegivel=FALSE AND motivo_exclusao='VINCULO_TERCEIRIZADO'"));
        var reaberto=new RepositorioFolhaMysql(banco).consultarCalculoAtivo(competencia()).orElseThrow();
        assertEquals(calculo,reaberto);
    }

    @Test void parametroERubricaSaoIdempotentesEConflitamSeDadosDivergirem() throws Exception {
        var p=folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1000.00"),LocalDate.of(2026,1,1),null,"Ato salarial","param-idem");
        var pRepetido=folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1000.00"),LocalDate.of(2026,1,1),null,"Ato salarial","param-idem");
        assertEquals(p.id(),pRepetido.id());
        assertThrows(IllegalStateException.class,()->folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1100.00"),LocalDate.of(2026,1,1),null,"Ato salarial","param-idem"));
        var r=folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"BONUS","Bônus",new BigDecimal("10"),LocalDate.of(2026,1,1),null,"Ato demonstrativo","rubrica-idem");
        var rRepetida=folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"BONUS","Bônus",new BigDecimal("10.00"),LocalDate.of(2026,1,1),null,"Ato demonstrativo","rubrica-idem");
        assertEquals(r.id(),rRepetida.id());
        assertThrows(IllegalStateException.class,()->folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"BONUS","Bônus",new BigDecimal("11"),LocalDate.of(2026,1,1),null,"Ato demonstrativo","rubrica-idem"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM parametro_remuneratorio"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM rubrica_remuneratoria"));
    }

    @Test void mesmoOperacaoIdEntreParametroERubricaProduzConflitoSemDuplicar() {
        folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1000"),LocalDate.of(2026,1,1),null,"Ato","op-compartilhada");
        assertThrows(IllegalStateException.class,()->folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"B","Bônus",new BigDecimal("10"),LocalDate.of(2026,1,1),null,"Ato","op-compartilhada"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM parametro_remuneratorio"));
        assertEquals(0,scalar("SELECT COUNT(*) FROM rubrica_remuneratoria"));
    }

    @Test void solicitacoesConcorrentesComMesmaOperacaoRetornamRegistroVencedor() throws Exception {
        var barreira=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->salvarParametroApos(barreira,"1000.00"));
            var b=pool.submit(()->salvarParametroApos(barreira,"1000.0"));
            barreira.countDown();
            assertEquals(a.get(5,TimeUnit.SECONDS).id(),b.get(5,TimeUnit.SECONDS).id());
        } finally { pool.shutdownNow(); }
        assertEquals(1,scalar("SELECT COUNT(*) FROM parametro_remuneratorio"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM operacao_folha WHERE operacao_id='param-concorrente'"));
    }

    @Test void rejeitaSobreposicaoDeVigenciaAoCadastrarParametro() {
        folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1000"),LocalDate.of(2026,1,1),LocalDate.of(2026,12,31),"Ato","param-vigente");
        assertThrows(IllegalArgumentException.class,()->folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1200"),LocalDate.of(2026,12,31),null,"Ato","param-sobreposto"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM parametro_remuneratorio"));
    }

    @Test void calculoSerializaEscritaDeRubricaAtePersistirSnapshot() throws Exception {
        prepararParametro(1);
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"EXISTENTE","Rubrica existente",new BigDecimal("10"),LocalDate.of(2026,1,1),null,"Ato","rubrica-existente");
        var conexao=banco.abrir(); conexao.setAutoCommit(false);
        try {
            try(var q=conexao.prepareStatement("SELECT id FROM rubrica_remuneratoria WHERE funcionario_id=? FOR UPDATE")) { q.setLong(1,funcionarioId); try(var r=q.executeQuery()){assertTrue(r.next());} }
            var pool=Executors.newFixedThreadPool(2); var inicio=new CountDownLatch(1);
            try {
                var calculo=pool.submit(()->{inicio.countDown(); return folha.calcular(SESSAO,competencia(),"snapshot","calc-snapshot");});
                assertTrue(inicio.await(2,TimeUnit.SECONDS));
                aguardarBloqueioDoCalculo();
                var escrita=pool.submit(()->folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.ACRESCIMO,"NOVA","Rubrica concorrente",new BigDecimal("20"),LocalDate.of(2026,1,1),null,"Ato","rubrica-concorrente"));
                conexao.commit();
                var resultado=calculo.get(5,TimeUnit.SECONDS);
                escrita.get(5,TimeUnit.SECONDS);
                assertEquals(new BigDecimal("10.00"),resultado.totalBruto().subtract(new BigDecimal("1000.00")));
                assertEquals(1,resultado.resultados().getFirst().rubricas().size());
                assertEquals(2,scalar("SELECT COUNT(*) FROM rubrica_remuneratoria"));
            } finally { pool.shutdownNow(); }
        } finally { try { conexao.rollback(); } finally { conexao.close(); } }
    }

    private void aguardarBloqueioDoCalculo() throws Exception {
        long limite=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while(System.nanoTime()<limite) {
            try(var c=banco.abrir();var q=c.prepareStatement("SELECT id FROM funcionario WHERE id=? FOR UPDATE NOWAIT")) {
                q.setLong(1,funcionarioId); try(var r=q.executeQuery()){ while(r.next()) {} }
            } catch(SQLException e) { if(e.getErrorCode()==3572) return; throw e; }
            Thread.sleep(10);
        }
        fail("O cálculo não adquiriu o bloqueio do funcionário dentro do prazo.");
    }

    @Test void reprocessamentoMantemVersoesEIdempotenciaEUmaVersaoAtiva() {
        prepararParametro(1);
        var primeira=folha.calcular(SESSAO,competencia(),"revisão demonstrativa","calc-v1");
        assertEquals(primeira,folha.calcular(SESSAO,competencia(),"revisão demonstrativa","calc-v1"));
        var segunda=folha.calcular(SESSAO,competencia(),"revisão demonstrativa","calc-v2");
        assertEquals(2,segunda.versao()); assertNotEquals(primeira.id(),segunda.id());
        assertThrows(IllegalStateException.class,()->folha.calcular(SESSAO,competencia(),"divergente","calc-v1"));
        assertEquals(2,scalar("SELECT COUNT(*) FROM calculo_folha"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM calculo_folha WHERE ativo=TRUE"));
        assertFalse(new RepositorioFolhaMysql(banco).consultarCalculoPorOperacao("calc-v1").orElseThrow().ativo());
        assertTrue(new RepositorioFolhaMysql(banco).consultarCalculoPorOperacao("calc-v2").orElseThrow().ativo());
    }

    @Test void descontoMaiorQueBrutoNaoPersisteCalculo() {
        prepararParametro(1);
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.DESCONTO,"EXCESSO","Desconto inválido",new BigDecimal("2000"),LocalDate.of(2026,11,1),LocalDate.of(2026,11,30),"demonstracao","rubrica-excesso");
        assertThrows(IllegalArgumentException.class,()->folha.calcular(SESSAO,competencia(),"tentativa","calc-rejeitado"));
        assertEquals(0,scalar("SELECT COUNT(*) FROM calculo_folha"));
        folha.registrarRubrica(SESSAO,funcionarioId,RubricaRemuneratoria.TipoRubrica.DESCONTO,"AJUSTE","Desconto válido",new BigDecimal("1"),LocalDate.of(2027,1,1),null,"demonstracao","rubrica-futura");
        assertEquals(1,folha.calcular(SESSAO,new CompetenciaFolha(YearMonth.of(2026,12)),"tentativa","calc-rejeitado").versao());
    }

    @Test void recusaRecalculoDepoisDeMarcadorDeValidacaoDoProximoCartao() throws Exception {
        prepararParametro(1); folha.calcular(SESSAO,competencia(),"cálculo","calc-validado");
        try(var c=banco.abrir();var q=c.prepareStatement("UPDATE competencia_folha SET validada=TRUE WHERE competencia=?")) { q.setDate(1,java.sql.Date.valueOf(LocalDate.of(2026,11,1))); assertEquals(1,q.executeUpdate()); }
        assertThrows(IllegalStateException.class,()->folha.calcular(SESSAO,competencia(),"novo cálculo","calc-bloqueado"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM calculo_folha"));
    }

    @Test void calculosConcorrentesDaMesmaCompetenciaMantemHistoricoEUnicoAtivo() throws Exception {
        prepararParametro(1); var barreira=new CountDownLatch(1); var pool=Executors.newFixedThreadPool(2);
        try {
            var a=pool.submit(()->calcularApos(barreira,"calc-concorrente-a"));
            var b=pool.submit(()->calcularApos(barreira,"calc-concorrente-b")); barreira.countDown();
            var ca=a.get(); var cb=b.get();
            assertTrue(ca.versao()==1||cb.versao()==1); assertTrue(ca.versao()==2||cb.versao()==2);
        } finally { pool.shutdownNow(); }
        assertEquals(2,scalar("SELECT COUNT(*) FROM calculo_folha"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM calculo_folha WHERE ativo=TRUE"));
    }

    @Test void identidadeExigeCoordenadorParaCalcular() {
        prepararParametro(1);
        var semPermissao=new GestaoFolha(new IdentidadeFalsa(false), (s,p)->true,
                new RepositorioFolhaMysql(banco),new RepositorioAdministrativoMysql(banco),Clock.fixed(AGORA,ZoneOffset.UTC));
        assertThrows(SecurityException.class,()->semPermissao.calcular(SESSAO,competencia(),"teste","calc-negado"));
        assertEquals(0,scalar("SELECT COUNT(*) FROM calculo_folha"));
    }

    private void prepararParametro(long pessoa) {
        folha.definirParametro(SESSAO,funcionarioId,new BigDecimal("1000.00"),LocalDate.of(2026,1,1),null,"Ato salarial","param-salario");
    }
    private ValidacaoFolha validarApos(CountDownLatch b) { try { b.await(); return folha.validar(SESSAO,competencia(),"validação concorrente","validacao-concorrente-03b"); } catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); } }
    private ConsolidadoFolha emitirConsolidadoApos(CountDownLatch b) { try { b.await(); return folha.emitirConsolidado(SESSAO,competencia(),"emissão concorrente","consolidado-concorrente-03b"); } catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); } }
    private CalculoFolha calcularApos(CountDownLatch b,String op) { try { b.await(); return folha.calcular(SESSAO,competencia(),"concorrência",op); } catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); } }
    private ParametroRemuneratorio salvarParametroApos(CountDownLatch b,String salario) { try { b.await(); return folha.definirParametro(SESSAO,funcionarioId,new BigDecimal(salario),LocalDate.of(2026,1,1),null,"Ato salarial","param-concorrente"); } catch(InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); } }
    private static CompetenciaFolha competencia() { return new CompetenciaFolha(YearMonth.of(2026,11)); }
    private static String codigo(String p) { return p+UUID.randomUUID().toString().replace("-",""); }
    private int scalar(String sql) { try(var c=banco.abrir();var q=c.createStatement();var r=q.executeQuery(sql)){assertTrue(r.next());return r.getInt(1);} catch(SQLException e){throw new RuntimeException(e);} }
    private static boolean aplicada(String v) { return aplicadas(banco,v); }
    private static boolean aplicadas(ConfiguracaoBanco b,String v) { return java.util.Arrays.stream(MigracoesAdministrativo.configurar(b).info().applied()).anyMatch(m->v.equals(m.getVersion().getVersion())); }
    private static ConfiguracaoBanco bancoRaiz() { String pwd=System.getenv("SCOA_TEST_ROOT_PASSWORD"); if(pwd==null||pwd.isBlank())throw new IllegalStateException("SCOA_TEST_ROOT_PASSWORD necessária."); return new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/","root",pwd); }
    private static ConfiguracaoBanco conexao(ConfiguracaoBanco root,String schema) { return new ConfiguracaoBanco("jdbc:mysql://127.0.0.1:3308/"+schema,root.usuario(),root.senha()); }
    private static void criarSchema(ConfiguracaoBanco root,String schema) throws SQLException { try(var c=root.abrir();var q=c.createStatement()){q.execute("CREATE DATABASE `"+schema+"` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci");} }
    private static void removerSchema(ConfiguracaoBanco root,String schema) throws SQLException { try(var c=root.abrir();var q=c.createStatement()){q.execute("DROP DATABASE IF EXISTS `"+schema+"`");} }
    private static final class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        private final boolean coordenador; private final long pessoaId;
        IdentidadeFalsa(boolean c){this(c,900001);}
        IdentidadeFalsa(boolean c,long pessoaId){coordenador=c;this.pessoaId=pessoaId;}
        public SessaoAdministrativa exigirContaAtiva(Object s){return new SessaoAdministrativa(700,pessoaId);}
        public SessaoAdministrativa exigirCoordenadorAtivo(Object s){if(!coordenador)throw new SecurityException("Somente coordenador ativo.");return new SessaoAdministrativa(700,pessoaId);}
        public boolean pessoaExiste(Object s,long id){return true;}
    }
}
