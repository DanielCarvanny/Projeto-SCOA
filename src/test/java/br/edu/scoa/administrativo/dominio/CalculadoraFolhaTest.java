package br.edu.scoa.administrativo.dominio;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CalculadoraFolhaTest {
    private static final CompetenciaFolha COMPETENCIA = new CompetenciaFolha(YearMonth.of(2026, 11));
    private static final Instant AGORA = Instant.parse("2026-11-28T12:00:00Z");

    @Test void calculaBrutoLiquidoEmCentavosComHalfUp() {
        var funcionario = new Funcionario(1, 20, 30, true, TipoVinculoFuncionario.EFETIVO);
        var parametro = parametro(new BigDecimal("1000.005"));
        var rubricas = List.of(
                rubrica(1, RubricaRemuneratoria.TipoRubrica.ACRESCIMO, "100.00"),
                rubrica(2, RubricaRemuneratoria.TipoRubrica.DESCONTO, "20.10"));

        var resultado = CalculadoraFolha.calcular(funcionario, true, COMPETENCIA, Optional.of(parametro), rubricas);

        assertTrue(resultado.elegivel());
        assertEquals(new BigDecimal("1000.01"), resultado.salarioBase());
        assertEquals(new BigDecimal("100.00"), resultado.totalAcrescimos());
        assertEquals(new BigDecimal("20.10"), resultado.totalDescontos());
        assertEquals(new BigDecimal("1100.01"), resultado.bruto());
        assertEquals(new BigDecimal("1079.91"), resultado.liquido());
    }

    @Test void rejeitaDescontosAcimaDoBruto() {
        assertThrows(IllegalArgumentException.class, () -> CalculadoraFolha.calcular(
                new Funcionario(1, 20, 30, true), true, COMPETENCIA,
                Optional.of(parametro(new BigDecimal("500"))),
                List.of(rubrica(2, RubricaRemuneratoria.TipoRubrica.DESCONTO, "500.01"))));
    }

    @Test void excluiInativoTerceirizadoPessoaIncompletaEParametroAusente() {
        assertEquals("FUNCIONARIO_INATIVO", calcular(new Funcionario(1,20,30,false), true, Optional.of(parametro(BigDecimal.TEN)), List.of()).motivoExclusao());
        assertEquals("VINCULO_TERCEIRIZADO", calcular(new Funcionario(2,21,30,true,TipoVinculoFuncionario.TERCEIRIZADO), true, Optional.of(parametro(BigDecimal.TEN)), List.of()).motivoExclusao());
        assertEquals("CADASTRO_PESSOAL_INCOMPLETO", calcular(new Funcionario(3,22,30,true), false, Optional.of(parametro(BigDecimal.TEN)), List.of()).motivoExclusao());
        assertEquals("PARAMETRO_REMUNERATORIO_AUSENTE", calcular(new Funcionario(4,23,30,true), true, Optional.empty(), List.of()).motivoExclusao());
    }

    @Test void competenciaEValoresInvalidosSaoRecusados() {
        assertThrows(IllegalArgumentException.class, () -> CompetenciaFolha.de(2026, 13));
        assertThrows(IllegalArgumentException.class, () -> new ParametroRemuneratorio(0,1,new BigDecimal("-1"),
                LocalDate.of(2026,1,1),null,"cadastro",1,AGORA,"op"));
        assertThrows(IllegalArgumentException.class, () -> new ParametroRemuneratorio(0,1,new BigDecimal("10000000000.00"),
                LocalDate.of(2026,1,1),null,"cadastro",1,AGORA,"op"));
        assertThrows(IllegalArgumentException.class, () -> new RubricaRemuneratoria(0,1,
                RubricaRemuneratoria.TipoRubrica.DESCONTO,"DESC","Desconto",BigDecimal.ONE,
                LocalDate.of(2026,12,1),LocalDate.of(2026,11,1),"demonstracao",1,AGORA,"op-r"));
        assertThrows(IllegalArgumentException.class, () -> new ParametroRemuneratorio(0,1,BigDecimal.ONE,
                LocalDate.of(2026,1,1),null,"cadastro",1,AGORA,"x".repeat(101)));
    }

    private static ResultadoFolhaFuncionario calcular(Funcionario f, boolean completa,
            Optional<ParametroRemuneratorio> parametro, List<RubricaRemuneratoria> rubricas) {
        return CalculadoraFolha.calcular(f, completa, COMPETENCIA, parametro, rubricas);
    }
    private static ParametroRemuneratorio parametro(BigDecimal base) {
        return new ParametroRemuneratorio(10,1,base,LocalDate.of(2026,1,1),null,"Ato remuneratório",7,AGORA,"param-1");
    }
    private static RubricaRemuneratoria rubrica(long id, RubricaRemuneratoria.TipoRubrica tipo, String valor) {
        return new RubricaRemuneratoria(id,1,tipo,"R"+id,"Rubrica de teste",new BigDecimal(valor),
                LocalDate.of(2026,1,1),null,"Ato demonstrativo",7,AGORA,"rubrica-"+id);
    }
}
