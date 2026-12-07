package br.edu.scoa.academico.apresentacao;

import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.dominio.identidade.Conta;
import br.edu.scoa.academico.dominio.identidade.Perfil;
import br.edu.scoa.administrativo.aplicacao.CadastroPessoalParaFolha;
import br.edu.scoa.administrativo.aplicacao.IdentidadeParaAdministrativo;
import br.edu.scoa.administrativo.aplicacao.SessaoAdministrativa;

import java.util.Objects;

import static br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade.Codigo.NAO_AUTORIZADO;
import static br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade.Codigo.SESSAO_INVALIDA;

/** Adapta as operações públicas de Identidade às portas consumidas pelo Administrativo. */
public final class AdaptadorIdentidadeParaAdministrativo
        implements IdentidadeParaAdministrativo, CadastroPessoalParaFolha {
    private final ServicoIdentidade identidade;

    public AdaptadorIdentidadeParaAdministrativo(ServicoIdentidade identidade) {
        this.identidade = Objects.requireNonNull(identidade);
    }

    @Override
    public SessaoAdministrativa exigirContaAtiva(Object sessaoInstitucional) {
        Conta conta = identidade.verificar(sessao(sessaoInstitucional));
        return new SessaoAdministrativa(conta.id(), conta.pessoaId());
    }

    @Override
    public SessaoAdministrativa exigirCoordenadorAtivo(Object sessaoInstitucional) {
        Conta conta = identidade.verificar(sessao(sessaoInstitucional));
        if (conta.perfil() != Perfil.COORDENADOR) throw new FalhaIdentidade(NAO_AUTORIZADO);
        return new SessaoAdministrativa(conta.id(), conta.pessoaId());
    }

    @Override
    public boolean pessoaExiste(Object sessaoInstitucional, long pessoaId) {
        return identidade.consultarPessoa(sessao(sessaoInstitucional), pessoaId).isPresent();
    }

    @Override
    public boolean pessoaTemCadastroCompleto(Object sessaoInstitucional, long pessoaId) {
        return identidade.cadastroPessoalCompleto(sessao(sessaoInstitucional), pessoaId);
    }

    private static Sessao sessao(Object valor) {
        if (valor instanceof Sessao sessao) return sessao;
        throw new FalhaIdentidade(SESSAO_INVALIDA);
    }
}
