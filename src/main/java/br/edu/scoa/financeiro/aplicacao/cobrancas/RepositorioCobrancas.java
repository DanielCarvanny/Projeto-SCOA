package br.edu.scoa.financeiro.aplicacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import java.util.List;

public interface RepositorioCobrancas {
    List<Cobranca> listarPorPessoa(long pessoaId);
}
