package br.edu.scoa.financeiro.apresentacao;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoGerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarCobrancas;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarDocumentosCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarPagamentos;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.RegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.cobrancas.GerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.academico.ConsultaInscricoesAcademicas;
import br.edu.scoa.financeiro.aplicacao.beneficios.AcessoBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.beneficios.RegistrarBeneficio;
import br.edu.scoa.financeiro.aplicacao.beneficios.ConsultarBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.relatorios.ConsultarRelatorioFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoContratosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.ConsultarContratoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.contratos.RegistrarContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelCobrancas;
import br.edu.scoa.financeiro.apresentacao.cobrancas.ControladorPagamentos;
import br.edu.scoa.financeiro.apresentacao.cobrancas.ControladorDocumentoCobranca;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelPagamentos;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelDocumentoCobranca;
import br.edu.scoa.financeiro.apresentacao.cobrancas.ControladorGerarCobrancaMensal;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelGerarCobrancaMensal;
import br.edu.scoa.financeiro.apresentacao.contratos.ControladorContratosFinanceiros;
import br.edu.scoa.financeiro.apresentacao.contratos.ControladorConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.contratos.PainelConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.contratos.PainelContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.relatorios.ControladorRelatorioFinanceiro;
import br.edu.scoa.financeiro.apresentacao.relatorios.PainelRelatorioFinanceiro;
import br.edu.scoa.financeiro.apresentacao.beneficios.ControladorBeneficiosFinanceiros;
import br.edu.scoa.financeiro.apresentacao.beneficios.PainelBeneficiosFinanceiros;
import br.edu.scoa.financeiro.infraestrutura.persistencia.RepositorioCobrancasMysql;
import br.edu.scoa.financeiro.infraestrutura.persistencia.RepositorioContratosFinanceirosMysql;
import br.edu.scoa.financeiro.infraestrutura.persistencia.RepositorioDocumentosCobrancaMysql;
import br.edu.scoa.financeiro.infraestrutura.persistencia.RepositorioPagamentosMysql;
import br.edu.scoa.financeiro.infraestrutura.persistencia.RepositorioRelatorioFinanceiroMysql;
import br.edu.scoa.financeiro.infraestrutura.persistencia.RepositorioBeneficiosFinanceirosMysql;
import javax.sql.DataSource;

public final class FabricaPainelFinanceiro {
    private final DataSource fonte;
    private final AcessoFinanceiro acessoCobrancas;
    private final AcessoContratosFinanceiros acessoContratos;

    public FabricaPainelFinanceiro(DataSource fonte, AcessoFinanceiro acessoCobrancas,
            AcessoContratosFinanceiros acessoContratos) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
        this.acessoCobrancas = java.util.Objects.requireNonNull(acessoCobrancas);
        this.acessoContratos = java.util.Objects.requireNonNull(acessoContratos);
    }

    public PainelCobrancas criarConsultaCobrancas(long usuarioId, long pessoaId) {
        var repositorio = new RepositorioCobrancasMysql(fonte);
        var consultar = new ConsultarCobrancas(repositorio, acessoCobrancas);
        var repositorioPagamentos = new RepositorioPagamentosMysql(fonte);
        var consultarPagamentos = new ConsultarPagamentos(repositorioPagamentos, acessoCobrancas);
        var repositorioDocumentos = new RepositorioDocumentosCobrancaMysql(fonte);
        var consultarDocumentos = new ConsultarDocumentosCobranca(repositorio, repositorioDocumentos,
                acessoCobrancas);
        return new PainelCobrancas(consultar, consultarPagamentos, consultarDocumentos, usuarioId, pessoaId);
    }

    public PainelContratoFinanceiro criarCadastroContrato(long usuarioId) {
        var repositorio = new RepositorioContratosFinanceirosMysql(fonte);
        var registrar = new RegistrarContratoFinanceiro(acessoContratos, repositorio);
        var controlador = new ControladorContratosFinanceiros(registrar, usuarioId);
        return new PainelContratoFinanceiro(controlador);
    }

    public PainelConsultaContratoFinanceiro criarConsultaContrato(long usuarioId,
            AcessoConsultaContratoFinanceiro acesso) {
        var repositorio = new RepositorioContratosFinanceirosMysql(fonte);
        var caso = new ConsultarContratoFinanceiro(repositorio, acesso);
        var controlador = new ControladorConsultaContratoFinanceiro(caso, usuarioId);
        return new PainelConsultaContratoFinanceiro(controlador);
    }

    public PainelPagamentos criarRegistroPagamento(long usuarioId, AcessoRegistrarPagamento acesso) {
        var repositorio = new RepositorioPagamentosMysql(fonte);
        var registrar = new RegistrarPagamento(repositorio, acesso);
        var controlador = new ControladorPagamentos(registrar, usuarioId);
        return new PainelPagamentos(controlador);
    }

    public PainelDocumentoCobranca criarRegistroDocumento(long usuarioId,
            AcessoRegistrarDocumentoCobranca acesso) {
        var cobrancas = new RepositorioCobrancasMysql(fonte);
        var documentos = new RepositorioDocumentosCobrancaMysql(fonte);
        var registrar = new RegistrarDocumentoCobranca(cobrancas, documentos, acesso);
        var controlador = new ControladorDocumentoCobranca(registrar, usuarioId);
        return new PainelDocumentoCobranca(controlador);
    }

    public PainelGerarCobrancaMensal criarGeracaoMensal(long usuarioId, AcessoGerarCobrancaMensal acesso,
            ConsultaInscricoesAcademicas inscricoes) {
        var contratos = new RepositorioContratosFinanceirosMysql(fonte);
        var mensalidades = new RepositorioCobrancasMysql(fonte);
        var gerar = new GerarCobrancaMensal(contratos, mensalidades, acesso, inscricoes);
        var controlador = new ControladorGerarCobrancaMensal(gerar, usuarioId);
        return new PainelGerarCobrancaMensal(controlador);
    }

    public PainelRelatorioFinanceiro criarRelatorioFinanceiro(long usuarioId) {
        var repositorio = new RepositorioRelatorioFinanceiroMysql(fonte);
        var consultar = new ConsultarRelatorioFinanceiro(repositorio, acessoCobrancas);
        var controlador = new ControladorRelatorioFinanceiro(consultar, usuarioId);
        return new PainelRelatorioFinanceiro(controlador);
    }

    public PainelBeneficiosFinanceiros criarCadastroBeneficio(long usuarioId,
            AcessoBeneficiosFinanceiros acesso) {
        var contratos = new RepositorioContratosFinanceirosMysql(fonte);
        var beneficios = new RepositorioBeneficiosFinanceirosMysql(fonte);
        var registrar = new RegistrarBeneficio(contratos, beneficios, acesso);
        var consultar = new ConsultarBeneficiosFinanceiros(contratos, beneficios, acesso);
        var controlador = new ControladorBeneficiosFinanceiros(registrar, consultar, usuarioId);
        return new PainelBeneficiosFinanceiros(controlador);
    }

    public PainelFinanceiro criarPainel(long usuarioId, long pessoaId,
            AcessoConsultaContratoFinanceiro acessoConsultaContrato,
            AcessoGerarCobrancaMensal acessoGerarCobranca, ConsultaInscricoesAcademicas inscricoes,
            AcessoRegistrarPagamento acessoPagamento, AcessoRegistrarDocumentoCobranca acessoDocumento,
            AcessoBeneficiosFinanceiros acessoBeneficios) {
        return new PainelFinanceiro(criarCadastroContrato(usuarioId),
                criarConsultaContrato(usuarioId, acessoConsultaContrato), criarConsultaCobrancas(usuarioId, pessoaId),
                criarGeracaoMensal(usuarioId, acessoGerarCobranca, inscricoes),
                criarRegistroPagamento(usuarioId, acessoPagamento), criarRegistroDocumento(usuarioId, acessoDocumento),
                criarRelatorioFinanceiro(usuarioId), criarCadastroBeneficio(usuarioId, acessoBeneficios));
    }
}
