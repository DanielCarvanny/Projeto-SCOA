package br.edu.scoa.financeiro.apresentacao;

import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

public final class PainelFinanceiro extends JPanel {
    private final JTabbedPane abas = new JTabbedPane();

    public PainelFinanceiro(JPanel cadastroContrato, JPanel consultaContrato, JPanel cobrancas,
            JPanel mensalidades, JPanel pagamentos, JPanel documentos, JPanel relatorios, JPanel beneficios) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        abas.setName("abasFinanceiro");

        var telasContrato = new JTabbedPane();
        telasContrato.setName("abasContratoFinanceiro");
        telasContrato.addTab("Cadastro", cadastroContrato);
        telasContrato.addTab("Consulta", consultaContrato);
        abas.addTab("Contratos", telasContrato);
        abas.addTab("Cobranças", cobrancas);
        abas.addTab("Mensalidades", mensalidades);
        abas.addTab("Pagamentos", pagamentos);
        abas.addTab("Documentos", documentos);
        abas.addTab("Relatórios", relatorios);
        abas.addTab("Benefícios", beneficios);
        add(abas, BorderLayout.CENTER);
    }

    public JTabbedPane abas() {
        return abas;
    }
}
