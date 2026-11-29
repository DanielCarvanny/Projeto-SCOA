package br.edu.scoa.administrativo.dominio;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public record RubricaRemuneratoria(long id, long funcionarioId, TipoRubrica tipo, String codigo,
                                  String descricao, BigDecimal valor, LocalDate vigenteDesde,
                                  LocalDate vigenteAte, String origem, long autorId,
                                  Instant instanteUtc, String operacaoId) {
    public RubricaRemuneratoria {
        if (id < 0 || funcionarioId <= 0 || autorId <= 0) throw new IllegalArgumentException("Rubrica inválida.");
        Objects.requireNonNull(tipo, "Tipo de rubrica obrigatório.");
        codigo = texto(codigo, "Código", 40);
        descricao = ParametroRemuneratorio.texto(descricao, "Descrição");
        valor = ParametroRemuneratorio.moeda(valor, "Valor da rubrica");
        Objects.requireNonNull(vigenteDesde, "Início de vigência obrigatório.");
        if (vigenteAte != null && vigenteAte.isBefore(vigenteDesde)) throw new IllegalArgumentException("Fim de vigência anterior ao início.");
        origem = ParametroRemuneratorio.texto(origem, "Origem");
        Objects.requireNonNull(instanteUtc, "Instante UTC obrigatório.");
        operacaoId = ParametroRemuneratorio.operacao(operacaoId);
    }
    private static String texto(String valor,String campo,int limite) {
        if(valor==null||valor.isBlank()) throw new IllegalArgumentException(campo+" obrigatório.");
        String normalizado=valor.trim();
        if(normalizado.length()>limite) throw new IllegalArgumentException(campo+" excede "+limite+" caracteres.");
        return normalizado;
    }
    public enum TipoRubrica { ACRESCIMO, DESCONTO }
}
