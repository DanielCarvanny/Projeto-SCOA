package br.edu.scoa.almoxarifado.infraestrutura.persistencia;

import br.edu.scoa.almoxarifado.aplicacao.*;
import br.edu.scoa.almoxarifado.dominio.*;
import br.edu.scoa.fundacao.persistencia.ConfiguracaoBanco;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class RetiradasMysqlIT {
    static ConfiguracaoBanco banco; GestaoAlmoxarifado cadastros; GestaoRetiradas gestao; long consumo, permanente, responsavel=818001;
    @BeforeAll static void init(){var e=System.getenv();if(!"CONFIRMO_BANCO_DESCARTAVEL".equals(e.get("SCOA_TEST_CONFIRM"))||!"jdbc:mysql://127.0.0.1:3308/scoa_test".equals(e.get("SCOA_TEST_URL"))||!"scoa_test".equals(e.get("SCOA_TEST_USER")))throw new IllegalStateException("Exige banco descartável");banco=ConfiguracaoBanco.doAmbiente(e,"SCOA_TEST_");MigracoesAlmoxarifado.configurar(banco).migrate();}
    @BeforeEach void setup()throws Exception{try(var c=banco.abrir();var s=c.createStatement()){assertEquals("scoa_test",c.getCatalog());s.executeUpdate("DELETE FROM baixa_bem");s.executeUpdate("DELETE FROM transferencia_bem");s.executeUpdate("DELETE FROM bem_patrimonial");s.executeUpdate("DELETE FROM devolucao_material");s.executeUpdate("DELETE FROM retirada_material");s.executeUpdate("DELETE FROM movimentacao_estoque");s.executeUpdate("DELETE FROM produto");s.executeUpdate("DELETE FROM localizacao");}
        cadastros=new GestaoAlmoxarifado(new RepositorioAlmoxarifadoMysql(banco));var l=cadastros.cadastrarLocalizacao("R-"+UUID.randomUUID(),"");consumo=cadastros.cadastrarProduto("C-"+UUID.randomUUID(),TipoProduto.MATERIAL_CONSUMO,"UN",null,l.id(),0,100).id();permanente=cadastros.cadastrarProduto("P-"+UUID.randomUUID(),TipoProduto.MATERIAL_PERMANENTE,"UN",null,l.id(),0,100).id();
        var estoque=new GestaoEstoque(s->7,new RepositorioMovimentacoesEstoqueMysql(banco),Clock.fixed(Instant.parse("2026-11-28T14:00:00Z"),ZoneOffset.UTC));estoque.entrada(new Object(),consumo,5,"initial","initial-consumo");estoque.entrada(new Object(),permanente,5,"initial","initial-permanente");
        IdentidadeParaMovimentacao identidade=s->7;gestao=new GestaoRetiradas(identidade,p->p==responsavel,new RepositorioRetiradasMysql(banco),Clock.fixed(Instant.parse("2026-11-28T14:00:00Z"),ZoneOffset.UTC));}
    @Test void retiradaDeAmbosTiposDevolucaoParcialTotalIdempotenciaEConsistencia()throws Exception{
        var estoque=new GestaoEstoque(s->7,new RepositorioMovimentacoesEstoqueMysql(banco),Clock.fixed(Instant.parse("2026-11-28T14:00:00Z"),ZoneOffset.UTC));estoque.entrada(new Object(),consumo,5,"extra","extra-consumo");
        LocalDate hoje=LocalDate.of(2026,11,28);var r=gestao.retirar(new Object(),consumo,responsavel,6,hoje,hoje.plusDays(40),"balcao","r1");
        assertEquals(6,r.quantidade());assertEquals(6,gestao.retirar(new Object(),consumo,responsavel,6,r.dataRetirada(),r.prazoDevolucao(),"balcao","r1").quantidade());
        var repeticao=new GestaoRetiradas(s->7,p->p==responsavel,new RepositorioRetiradasMysql(banco),Clock.fixed(Instant.parse("2026-11-28T14:01:00Z"),ZoneOffset.UTC));
        assertEquals(r,repeticao.retirar(new Object(),consumo,responsavel,6,hoje,hoje.plusDays(40),"balcao","r1"));
        var p=gestao.retirar(new Object(),permanente,responsavel,3,r.dataRetirada(),r.prazoDevolucao(),"balcao","r2");assertEquals(3,p.quantidade());
        var parcial=gestao.devolver(new Object(),r.id(),2,"balcao","d1");assertEquals(2,parcial.quantidadeDevolvida());
        assertEquals(parcial,repeticao.devolver(new Object(),r.id(),2,"balcao","d1"));
        assertThrows(IllegalStateException.class,()->gestao.devolver(new Object(),r.id(),1,"outro","d1"));
        assertEquals(6,gestao.devolver(new Object(),r.id(),4,"balcao","d2").quantidadeDevolvida());
        assertEquals(parcial,gestao.devolver(new Object(),r.id(),2,"balcao","d1"));
        estoque.entrada(new Object(),permanente,1,"direct-stock-operation","r1");
        assertEquals(10,scalar("SELECT saldo FROM produto WHERE id="+consumo));
        assertEquals(3,scalar("SELECT saldo FROM produto WHERE id="+permanente));
        assertEquals("R:r1", texto("SELECT operacao_id FROM retirada_material WHERE id="+r.id()));
        assertEquals(1,scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='MR:r1'"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='r1'"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM devolucao_material WHERE operacao_id='D:d1'"));
        assertEquals(1,scalar("SELECT COUNT(*) FROM movimentacao_estoque WHERE operacao_id='MD:d1'"));
        assertEquals(10,scalar("SELECT COALESCE(SUM(CASE WHEN tipo='ENTRADA' THEN quantidade ELSE -quantidade END),0) FROM movimentacao_estoque WHERE produto_id="+consumo));
        assertEquals(3,scalar("SELECT COALESCE(SUM(CASE WHEN tipo='ENTRADA' THEN quantidade ELSE -quantidade END),0) FROM movimentacao_estoque WHERE produto_id="+permanente));
        assertEquals(8,scalar("SELECT COUNT(*) FROM movimentacao_estoque"));
        assertEquals(2,scalar("SELECT COUNT(*) FROM devolucao_material"));
    }
    @Test void permanenteVencidoBloqueiaAteDevolucaoIntegralConsumoNaoBloqueia(){
        LocalDate hoje=LocalDate.of(2026,11,28);
        var consumoVencido=gestao.retirar(new Object(),consumo,responsavel,1,hoje.minusDays(3),hoje.minusDays(1),"x","c1");
        gestao.retirar(new Object(),consumo,responsavel,1,hoje,LocalDate.of(2099,1,1),"x","c2");
        var vencido=gestao.retirar(new Object(),permanente,responsavel,2,hoje.minusDays(4),hoje.minusDays(1),"x","p1");
        assertThrows(IllegalStateException.class,()->gestao.retirar(new Object(),consumo,responsavel,1,hoje,hoje,"x","p2"));
        gestao.devolver(new Object(),vencido.id(),1,"x","d-partial");
        assertThrows(IllegalStateException.class,()->gestao.retirar(new Object(),consumo,responsavel,1,hoje,hoje,"x","p3"));
        gestao.devolver(new Object(),vencido.id(),1,"x","d-final");
        assertDoesNotThrow(()->gestao.retirar(new Object(),consumo,responsavel,1,hoje,hoje,"x","p4"));
    }
    @Test void prazoIgualHojeAindaPermiteNovaRetirada(){
        LocalDate hoje=LocalDate.of(2026,11,28);
        gestao.retirar(new Object(),permanente,responsavel,1,hoje.minusDays(2),hoje,"x","prazo-hoje");
        assertDoesNotThrow(()->gestao.retirar(new Object(),consumo,responsavel,1,hoje,hoje,"x","nova-retirada"));
    }
    @Test void devolucaoConcorrenteNaoExcedePendenteEProdutoInativoAceitaDevolucao()throws Exception{
        LocalDate hoje=LocalDate.of(2026,11,28);var r=gestao.retirar(new Object(),permanente,responsavel,5,hoje,hoje,"x","r-conc");
        try(var c=banco.abrir();var s=c.createStatement()){s.executeUpdate("UPDATE produto SET ativo=FALSE WHERE id="+permanente);}
        var gate=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);try{var a=pool.submit(()->devolver(gate,r.id(),4,"dc1"));var b=pool.submit(()->devolver(gate,r.id(),4,"dc2"));gate.countDown();assertEquals(1,a.get()+b.get());assertEquals(4,scalar("SELECT quantidade_devolvida FROM retirada_material WHERE id="+r.id()));assertEquals(4,scalar("SELECT saldo FROM produto WHERE id="+permanente));}finally{pool.shutdownNow();}
    }
    @Test void retiradasConcorrentesNaoNegativamSaldo()throws Exception{var gate=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);try{var a=pool.submit(()->tryRetirada(gate,"out-a"));var b=pool.submit(()->tryRetirada(gate,"out-b"));gate.countDown();assertEquals(1,a.get()+b.get());assertEquals(1,scalar("SELECT saldo FROM produto WHERE id="+consumo));assertEquals(1,scalar("SELECT COUNT(*) FROM retirada_material"));}finally{pool.shutdownNow();}}
    private int devolver(CountDownLatch g,long id,int q,String op){try{g.await();gestao.devolver(new Object(),id,q,"x",op);return 1;}catch(IllegalStateException|IllegalArgumentException e){return 0;}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}}
    private int tryRetirada(CountDownLatch g,String op){try{g.await();gestao.retirar(new Object(),consumo,responsavel,4,LocalDate.of(2026,11,28),LocalDate.of(2026,11,28),"x",op);return 1;}catch(IllegalStateException e){return 0;}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}}
    private int scalar(String sql)throws Exception{try(var c=banco.abrir();var s=c.createStatement();var r=s.executeQuery(sql)){r.next();return r.getInt(1);}}
    private String texto(String sql)throws Exception{try(var c=banco.abrir();var s=c.createStatement();var r=s.executeQuery(sql)){assertTrue(r.next());return r.getString(1);}}
}
