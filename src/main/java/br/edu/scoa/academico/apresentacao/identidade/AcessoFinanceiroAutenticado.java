package br.edu.scoa.academico.apresentacao.identidade;

import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.dominio.identidade.Conta;
import br.edu.scoa.academico.dominio.identidade.Perfil;
import br.edu.scoa.financeiro.aplicacao.beneficios.AcessoBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoGerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoContratosFinanceiros;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;

public final class AcessoFinanceiroAutenticado implements AcessoFinanceiro, AcessoContratosFinanceiros,
        AcessoConsultaContratoFinanceiro, AcessoGerarCobrancaMensal, AcessoRegistrarPagamento,
        AcessoRegistrarDocumentoCobranca, AcessoBeneficiosFinanceiros {
    private final ServicoIdentidade identidade;
    private final Sessao sessao;

    public AcessoFinanceiroAutenticado(ServicoIdentidade identidade, Sessao sessao) {
        this.identidade = java.util.Objects.requireNonNull(identidade);
        this.sessao = java.util.Objects.requireNonNull(sessao);
    }

    @Override
    public boolean podeConsultarCobrancas(long usuarioId, long pessoaId) {
        var conta = consultarConta(usuarioId);
        return conta != null && (conta.perfil() == Perfil.COORDENADOR
                || conta.perfil() == Perfil.ALUNO && conta.pessoaId() == pessoaId);
    }

    @Override
    public boolean podeRegistrarContrato(long usuarioId, long pessoaId) {
        return ehCoordenador(usuarioId);
    }

    @Override
    public boolean podeConsultarContrato(long usuarioId, long pessoaId) {
        return podeConsultarCobrancas(usuarioId, pessoaId);
    }

    @Override
    public boolean podeGerarCobranca(long usuarioId, long pessoaId) {
        return ehCoordenador(usuarioId);
    }

    @Override
    public boolean podeRegistrarPagamento(long usuarioId, long pessoaId) {
        return ehCoordenador(usuarioId);
    }

    @Override
    public boolean podeRegistrarDocumento(long usuarioId, long pessoaId) {
        return ehCoordenador(usuarioId);
    }

    @Override
    public boolean podeGerirBeneficios(long usuarioId, long pessoaId) {
        return ehCoordenador(usuarioId);
    }

    private boolean ehCoordenador(long usuarioId) {
        var conta = consultarConta(usuarioId);
        return conta != null && conta.perfil() == Perfil.COORDENADOR;
    }

    private Conta consultarConta(long usuarioId) {
        try {
            var conta = identidade.verificar(sessao);
            return conta.id() == usuarioId ? conta : null;
        } catch (FalhaIdentidade erro) {
            if (erro.codigo() == FalhaIdentidade.Codigo.INDISPONIVEL) {
                throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.INDISPONIVEL);
            }
            throw new FalhaFinanceiro(FalhaFinanceiro.Codigo.NAO_AUTORIZADO);
        }
    }
}
