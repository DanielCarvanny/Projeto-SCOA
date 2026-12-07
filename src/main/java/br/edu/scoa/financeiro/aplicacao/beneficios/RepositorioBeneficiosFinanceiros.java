package br.edu.scoa.financeiro.aplicacao.beneficios;

import br.edu.scoa.financeiro.dominio.Beneficio;
import java.util.List;

public interface RepositorioBeneficiosFinanceiros {
    Beneficio salvar(long usuarioId, String operacaoId, Beneficio beneficio);

    List<Beneficio> consultarPorContrato(long contratoId);
}
