package br.edu.scoa.almoxarifado.aplicacao;

import br.edu.scoa.almoxarifado.dominio.RetiradaMaterial;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class GestaoRetiradasTest {
    private static final Instant AGORA=Instant.parse("2026-03-01T02:00:00Z");
    private static final LocalDate HOJE=LocalDate.of(2026,2,28);
    @Test void recusaPrazoAnteriorEQuantidadeInvalida(){
        var repo=new Fake(); var g=gestao(repo,AGORA);
        assertThrows(IllegalArgumentException.class,()->g.retirar(new Object(),1,9,1,HOJE,HOJE.minusDays(1),"balcao","x"));
        assertThrows(IllegalArgumentException.class,()->g.retirar(new Object(),1,9,0,HOJE,HOJE,"balcao","x"));
        assertThrows(IllegalArgumentException.class,()->g.devolver(new Object(),1,0,"balcao","d"));
        assertNull(repo.resultado);
    }
    @Test void usaDataCivilDeSaoPauloDerivadaDoClock(){
        var repo=new Fake(); var g=gestao(repo,AGORA);
        g.retirar(new Object(),1,9,1,HOJE,HOJE,"balcao","x");
        assertEquals(HOJE,repo.hoje);
    }
    @Test void permanenteVencidoBloqueiaEConsumoVencidoNaoBloqueia(){
        var permanente=new RetiradaMaterial(1,1,9,2,1,HOJE.minusDays(3),HOJE.minusDays(1),7,AGORA,"balcao","p","MATERIAL_PERMANENTE");
        var consumo=new RetiradaMaterial(2,1,9,2,1,HOJE.minusDays(3),HOJE.minusDays(1),7,AGORA,"balcao","c","MATERIAL_CONSUMO");
        assertTrue(permanente.vencida(HOJE));
        assertTrue(permanente.bloqueiaNovaRetirada(HOJE));
        assertTrue(consumo.vencida(HOJE));
        assertFalse(consumo.bloqueiaNovaRetirada(HOJE));
        assertFalse(new RetiradaMaterial(3,1,9,2,2,HOJE.minusDays(3),HOJE.minusDays(1),7,AGORA,"balcao","f","MATERIAL_PERMANENTE").bloqueiaNovaRetirada(HOJE));
    }
    @Test void prazoIgualHojeAindaNaoEstaVencidoNemBloqueia(){
        var retirada=new RetiradaMaterial(4,1,9,1,0,HOJE.minusDays(2),HOJE,7,AGORA,"balcao","hoje","MATERIAL_PERMANENTE");
        assertFalse(retirada.vencida(HOJE));
        assertFalse(retirada.bloqueiaNovaRetirada(HOJE));
    }
    @Test void identificadorNaoPodeExcederColunaMesmoComPrefixoInterno(){
        var g=gestao(new Fake(),AGORA);var longo="x".repeat(98);
        assertThrows(IllegalArgumentException.class,()->g.retirar(new Object(),1,9,1,HOJE,HOJE,"balcao",longo));
        assertThrows(IllegalArgumentException.class,()->g.devolver(new Object(),1,1,"balcao",longo));
    }
    @Test void devolucaoParcialTotalEAExcessoSaoValidados(){
        var repo=new Fake(); var g=gestao(repo,AGORA);
        repo.resultado=new RetiradaMaterial(1,1,9,5,0,HOJE,HOJE.plusDays(30),7,AGORA,"balcao","op","MATERIAL_PERMANENTE");
        assertEquals(1,g.devolver(new Object(),1,2,"balcao","d1").id());
        assertEquals(1,g.devolver(new Object(),1,3,"balcao","d2").id());
        assertThrows(IllegalArgumentException.class,()->g.devolver(new Object(),1,1,"balcao","d3"));
    }
    private static GestaoRetiradas gestao(Fake fake,Instant now){
        return new GestaoRetiradas(s->7,p->true,fake,Clock.fixed(now,ZoneOffset.UTC));
    }
    private static final class Fake implements RepositorioRetiradas{
        LocalDate hoje; RetiradaMaterial resultado;
        public RetiradaMaterial retirar(long p,long r,int q,LocalDate d,LocalDate prazo,long a,Instant i,String o,String op,LocalDate h){hoje=h;return new RetiradaMaterial(1,p,r,q,0,d,prazo,a,i,o,op,"MATERIAL_CONSUMO");}
        public RetiradaMaterial devolver(long id,int q,long a,Instant i,String o,String op){if(resultado.pendente()<q)throw new IllegalArgumentException();resultado=new RetiradaMaterial(id,resultado.produtoId(),resultado.responsavelId(),resultado.quantidade(),resultado.quantidadeDevolvida()+q,resultado.dataRetirada(),resultado.prazoDevolucao(),a,i,o,op,resultado.tipoProduto());return resultado;}
        public java.util.List<RetiradaMaterial> listarPendentes(){return resultado==null?java.util.List.of():java.util.List.of(resultado);}
    }
}
