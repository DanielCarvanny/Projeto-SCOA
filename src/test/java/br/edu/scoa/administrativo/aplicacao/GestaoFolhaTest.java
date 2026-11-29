package br.edu.scoa.administrativo.aplicacao;

import br.edu.scoa.administrativo.dominio.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class GestaoFolhaTest {
    private static final CompetenciaFolha COMPETENCIA=CompetenciaFolha.de(2026,11);
    private static final Instant AGORA=Instant.parse("2026-11-28T16:30:00Z");

    @Test void somenteCoordenadorValidaEConsultaConsolidadoComTotaisEExclusoes() {
        var repo=new RepositorioFalso();
        var coordenador=new GestaoFolha(new IdentidadeFalsa(true,41), (s,p)->true,repo,new RepositorioAdministrativoFalso(),Clock.fixed(AGORA,ZoneOffset.UTC));
        var validacao=coordenador.validar(new Object(),COMPETENCIA,"fechamento","validacao-1");
        assertEquals(AGORA,validacao.instanteUtc());
        assertThrows(SecurityException.class,()->new GestaoFolha(new IdentidadeFalsa(false,81),(s,p)->true,repo,new RepositorioAdministrativoFalso(),Clock.fixed(AGORA,ZoneOffset.UTC)).validar(new Object(),COMPETENCIA,"fechamento","validacao-2"));
        assertThrows(SecurityException.class,()->new GestaoFolha(new IdentidadeFalsa(false,81),(s,p)->true,repo,new RepositorioAdministrativoFalso(),Clock.fixed(AGORA,ZoneOffset.UTC)).emitirConsolidado(new Object(),COMPETENCIA,"relatório","consolidado-negado"));

        var consolidado=coordenador.emitirConsolidado(new Object(),COMPETENCIA,"relatório","consolidado-1");
        assertEquals(2,consolidado.elegiveis().size());
        assertEquals(1,consolidado.excluidos().size());
        assertEquals("CADASTRO_INCOMPLETO",consolidado.excluidos().getFirst().motivoExclusao());
        assertEquals(new BigDecimal("2251.00"),consolidado.totalBruto());
        assertEquals(new BigDecimal("51.00"),consolidado.totalDescontos());
        assertEquals(new BigDecimal("2200.00"),consolidado.totalLiquido());
    }

    @Test void demonstrativoExigeCalculoValidadoPermiteProprioERecusaAlheioOuExcluido() {
        var repo=new RepositorioFalso();
        var usuario=new GestaoFolha(new IdentidadeFalsa(false,51),(s,p)->true,repo,new RepositorioAdministrativoFalso(),Clock.fixed(AGORA,ZoneOffset.UTC));
        var coordenador=new GestaoFolha(new IdentidadeFalsa(true,41),(s,p)->true,repo,new RepositorioAdministrativoFalso(),Clock.fixed(AGORA,ZoneOffset.UTC));
        assertThrows(IllegalArgumentException.class,()->coordenador.emitirDemonstrativo(new Object(),COMPETENCIA,1,"contracheque","antes-validacao"));
        repo.validado=true;

        var proprio=usuario.emitirDemonstrativo(new Object(),COMPETENCIA,1,"contracheque","proprio-1");
        assertEquals(new BigDecimal("1125.50"),proprio.resultado().bruto());
        assertEquals(new BigDecimal("1100.00"),proprio.resultado().liquido());
        assertThrows(SecurityException.class,()->usuario.emitirDemonstrativo(new Object(),COMPETENCIA,2,"contracheque","alheio-1"));
        assertThrows(IllegalArgumentException.class,()->new GestaoFolha(new IdentidadeFalsa(true,41),(s,p)->true,repo,new RepositorioAdministrativoFalso(),Clock.fixed(AGORA,ZoneOffset.UTC)).emitirDemonstrativo(new Object(),COMPETENCIA,3,"contracheque","excluido-1"));
    }

    private static ResultadoFolhaFuncionario elegivel(long funcionario,long pessoa) {
        return new ResultadoFolhaFuncionario(funcionario,pessoa,true,"",new BigDecimal("1000.00"),7L,"Ato",LocalDate.of(2026,1,1),null,List.of(),new BigDecimal("125.50"),new BigDecimal("25.50"),new BigDecimal("1125.50"),new BigDecimal("1100.00"));
    }
    private static ResultadoFolhaFuncionario excluido(long funcionario,long pessoa) {
        return new ResultadoFolhaFuncionario(funcionario,pessoa,false,"CADASTRO_INCOMPLETO",null,null,"",null,null,List.of(),null,null,null,null);
    }

    private static final class IdentidadeFalsa implements IdentidadeParaAdministrativo {
        private final boolean coordenador; private final long pessoa;
        private IdentidadeFalsa(boolean coordenador,long pessoa){this.coordenador=coordenador;this.pessoa=pessoa;}
        @Override public SessaoAdministrativa exigirContaAtiva(Object sessao){return new SessaoAdministrativa(9,pessoa);}
        @Override public SessaoAdministrativa exigirCoordenadorAtivo(Object sessao){if(!coordenador)throw new SecurityException("Acesso restrito a coordenador ativo.");return new SessaoAdministrativa(9,pessoa);}
        @Override public boolean pessoaExiste(Object sessao,long pessoaId){return true;}
    }

    private static final class RepositorioFalso implements RepositorioFolha {
        private boolean validado;
        private final ValidacaoFolha validacao=new ValidacaoFolha(1,COMPETENCIA,8,1,9,AGORA,"fechamento","validacao-1");
        private final Map<Long,ResultadoFolhaFuncionario> resultados=Map.of(1L,elegivel(1,51),2L,elegivel(2,52),3L,excluido(3,53));
        private final CalculoFolha calculo=new CalculoFolha(8,COMPETENCIA,1,true,9,AGORA,"fechamento","calc-1",List.copyOf(resultados.values()),new BigDecimal("2251.00"),new BigDecimal("51.00"),new BigDecimal("2200.00"));
        @Override public ParametroRemuneratorio salvarParametro(ParametroRemuneratorio p){throw new UnsupportedOperationException();}
        @Override public RubricaRemuneratoria salvarRubrica(RubricaRemuneratoria r){throw new UnsupportedOperationException();}
        @Override public Optional<ParametroRemuneratorio> consultarParametroVigente(long id,CompetenciaFolha c){return Optional.empty();}
        @Override public List<RubricaRemuneratoria> listarRubricasVigentes(long id,CompetenciaFolha c){return List.of();}
        @Override public List<Funcionario> listarFuncionarios(){return List.of();}
        @Override public Optional<CalculoFolha> consultarCalculoPorOperacao(String op){return Optional.empty();}
        @Override public Optional<CalculoFolha> consultarCalculoAtivo(CompetenciaFolha c){return Optional.of(calculo);}
        @Override public CalculoFolha calcular(CompetenciaFolha c,long a,Instant i,String o,String op,Map<Long,Boolean> cadastro){throw new UnsupportedOperationException();}
        @Override public boolean competenciaValidada(CompetenciaFolha c){return validado;}
        @Override public ValidacaoFolha validar(CompetenciaFolha c,long autor,Instant instante,String origem,String op){if(validado)throw new IllegalStateException("Já validado");validado=true;return validacao;}
        @Override public Optional<ResultadoFolhaFuncionario> consultarResultadoValidado(CompetenciaFolha c,long id){return validado?Optional.ofNullable(resultados.get(id)):Optional.empty();}
        @Override public ConsolidadoFolha emitirConsolidado(CompetenciaFolha c,long autor,Instant instante,String origem,String op){
            if(!validado)throw new IllegalStateException("Não validado");
            var audit=new EmissaoFolha(1,validacao.id(),EmissaoFolha.Tipo.CONSOLIDADO,null,autor,instante,origem,op);
            return new ConsolidadoFolha(validacao,audit,calculo.id(),calculo.versao(),calculo.resultados().stream().filter(ResultadoFolhaFuncionario::elegivel).toList(),calculo.resultados().stream().filter(r->!r.elegivel()).toList(),calculo.totalBruto(),calculo.totalDescontos(),calculo.totalLiquido());
        }
        @Override public DemonstrativoFolha emitirDemonstrativo(CompetenciaFolha c,long id,long autor,Instant instante,String origem,String op){
            if(!validado)throw new IllegalStateException("Não validado");
            var r=resultados.get(id); if(r==null||!r.elegivel())throw new IllegalArgumentException("Não disponível");
            var audit=new EmissaoFolha(2,validacao.id(),EmissaoFolha.Tipo.DEMONSTRATIVO,id,autor,instante,origem,op);
            return new DemonstrativoFolha(validacao,audit,calculo.id(),calculo.versao(),r);
        }
    }

    private static final class RepositorioAdministrativoFalso implements RepositorioAdministrativo {
        @Override public Setor salvar(Setor x){throw new UnsupportedOperationException();}
        @Override public Setor alterarAtivoSetor(long id,boolean ativo){throw new UnsupportedOperationException();}
        @Override public Optional<Setor> consultarSetor(long id){return Optional.empty();}
        @Override public List<Setor> listarSetores(){return List.of();}
        @Override public CentroCusto salvar(CentroCusto x){throw new UnsupportedOperationException();}
        @Override public CentroCusto alterarAtivoCentroCusto(long id,boolean ativo){throw new UnsupportedOperationException();}
        @Override public Optional<CentroCusto> consultarCentroCusto(long id){return Optional.empty();}
        @Override public List<CentroCusto> listarCentrosCusto(){return List.of();}
        @Override public Funcionario salvar(Funcionario x){throw new UnsupportedOperationException();}
        @Override public Funcionario alterarAtivoFuncionario(long id,boolean ativo){throw new UnsupportedOperationException();}
        @Override public Optional<Funcionario> consultarFuncionario(long id){return Optional.empty();}
        @Override public Optional<Funcionario> consultarFuncionarioPorPessoa(long id){return Optional.empty();}
        @Override public List<Funcionario> listarFuncionarios(){return List.of();}
        @Override public Recurso salvar(Recurso x){throw new UnsupportedOperationException();}
        @Override public Recurso alterarAtivoRecurso(long id,boolean ativo){throw new UnsupportedOperationException();}
        @Override public Optional<Recurso> consultarRecurso(long id){return Optional.empty();}
        @Override public List<Recurso> listarRecursos(){return List.of();}
    }
}
