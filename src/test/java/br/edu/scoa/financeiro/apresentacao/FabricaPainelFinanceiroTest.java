package br.edu.scoa.financeiro.apresentacao;

import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoFinanceiro;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoGerarCobrancaMensal;
import br.edu.scoa.financeiro.aplicacao.beneficios.AcessoBeneficiosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarPagamento;
import br.edu.scoa.financeiro.aplicacao.cobrancas.AcessoRegistrarDocumentoCobranca;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoContratosFinanceiros;
import br.edu.scoa.financeiro.aplicacao.contratos.AcessoConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelCobrancas;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelPagamentos;
import br.edu.scoa.financeiro.apresentacao.cobrancas.PainelGerarCobrancaMensal;
import br.edu.scoa.financeiro.apresentacao.contratos.PainelConsultaContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.contratos.PainelContratoFinanceiro;
import br.edu.scoa.financeiro.apresentacao.relatorios.PainelRelatorioFinanceiro;
import br.edu.scoa.financeiro.apresentacao.beneficios.PainelBeneficiosFinanceiros;
import com.mysql.cj.jdbc.MysqlDataSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FabricaPainelFinanceiroTest {
    @Test
    void montaTelasComOsCasosDeUsoEPermissoesFornecidos() {
        var fonte = new MysqlDataSource();
        AcessoFinanceiro acessoCobrancas = (usuarioId, pessoaId) -> true;
        AcessoRegistrarPagamento acessoPagamentos = (usuarioId, pessoaId) -> true;
        AcessoContratosFinanceiros acessoContratos = (usuarioId, pessoaId) -> true;
        AcessoConsultaContratoFinanceiro acessoConsulta = (usuarioId, pessoaId) -> true;
        AcessoGerarCobrancaMensal acessoGeracao = (usuarioId, pessoaId) -> true;
        AcessoRegistrarDocumentoCobranca acessoDocumento = (usuarioId, pessoaId) -> true;
        AcessoBeneficiosFinanceiros acessoBeneficios = (usuarioId, pessoaId) -> true;
        var inscricoes = (br.edu.scoa.financeiro.aplicacao.academico.ConsultaInscricoesAcademicas)
                (matriculaId, periodoId) -> java.util.List.of();
        var fabrica = new FabricaPainelFinanceiro(fonte, acessoCobrancas, acessoContratos);

        assertInstanceOf(PainelCobrancas.class, fabrica.criarConsultaCobrancas(7, 42));
        assertInstanceOf(PainelContratoFinanceiro.class, fabrica.criarCadastroContrato(7));
        assertInstanceOf(PainelConsultaContratoFinanceiro.class, fabrica.criarConsultaContrato(7, acessoConsulta));
        assertInstanceOf(PainelPagamentos.class, fabrica.criarRegistroPagamento(7, acessoPagamentos));
        assertInstanceOf(PainelGerarCobrancaMensal.class,
                fabrica.criarGeracaoMensal(7, acessoGeracao, inscricoes));
        assertInstanceOf(PainelRelatorioFinanceiro.class, fabrica.criarRelatorioFinanceiro(7));
        assertInstanceOf(PainelBeneficiosFinanceiros.class,
                fabrica.criarCadastroBeneficio(7, acessoBeneficios));
        var painel = fabrica.criarPainel(7, 42, acessoConsulta, acessoGeracao, inscricoes,
                acessoPagamentos, acessoDocumento, acessoBeneficios);
        assertEquals(7, painel.abas().getTabCount());
        assertEquals("Contratos", painel.abas().getTitleAt(0));
        assertEquals("Cobranças", painel.abas().getTitleAt(1));
        assertEquals("Benefícios", painel.abas().getTitleAt(6));
    }
}
