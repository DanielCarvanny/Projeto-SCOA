package br.edu.scoa.administrativo.aplicacao;

/** Porta de leitura da Identidade. Deve validar a sessão e informar apenas se o cadastro pessoal está completo. */
@FunctionalInterface
public interface CadastroPessoalParaFolha {
    boolean pessoaTemCadastroCompleto(Object sessaoInstitucional, long pessoaId);
}
