package br.edu.scoa.financeiro.apresentacao.relatorios;

import br.edu.scoa.financeiro.aplicacao.relatorios.ResumoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public final class PainelRelatorioFinanceiro extends JPanel {
    private final ControladorRelatorioFinanceiro controlador;
    private final JTextField pessoaId = new JTextField(16);
    private final JTextField vencimentoInicio = new JTextField(16);
    private final JTextField vencimentoFim = new JTextField(16);
    private final JTextField recebimentoInicio = new JTextField(16);
    private final JTextField recebimentoFim = new JTextField(16);
    private final JButton consultar = new JButton("Consultar relatório");
    private final JLabel estado = new JLabel("Informe a pessoa e os períodos.");

    public PainelRelatorioFinanceiro(ControladorRelatorioFinanceiro controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var campos = new JPanel(new GridLayout(0, 2, 8, 8));
        campo(campos, "Pessoa", pessoaId, "pessoaRelatorioFinanceiro");
        campo(campos, "Vencimento inicial (AAAA-MM-DD)", vencimentoInicio, "vencimentoInicioRelatorio");
        campo(campos, "Vencimento final (AAAA-MM-DD)", vencimentoFim, "vencimentoFimRelatorio");
        campo(campos, "Recebimento inicial (AAAA-MM-DD)", recebimentoInicio, "recebimentoInicioRelatorio");
        campo(campos, "Recebimento final (AAAA-MM-DD)", recebimentoFim, "recebimentoFimRelatorio");
        add(campos, BorderLayout.CENTER);

        var rodape = new JPanel(new BorderLayout(8, 8));
        consultar.setName("consultarRelatorioFinanceiro");
        estado.setName("estadoRelatorioFinanceiro");
        rodape.add(consultar, BorderLayout.WEST);
        rodape.add(estado, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        consultar.addActionListener(evento -> consultar());
    }

    private void campo(JPanel painel, String titulo, JTextField campo, String nome) {
        campo.setName(nome);
        painel.add(new JLabel(titulo));
        painel.add(campo);
    }

    private void consultar() {
        consultar.setEnabled(false);
        estado.setText("Consultando relatório...");
        var pessoa = pessoaId.getText();
        var vencimentoDe = vencimentoInicio.getText();
        var vencimentoAte = vencimentoFim.getText();
        var recebimentoDe = recebimentoInicio.getText();
        var recebimentoAte = recebimentoFim.getText();
        new SwingWorker<ResumoFinanceiro, Void>() {
            @Override
            protected ResumoFinanceiro doInBackground() {
                return controlador.consultar(pessoa, vencimentoDe, vencimentoAte, recebimentoDe, recebimentoAte);
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Consulta interrompida. Tente novamente.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    consultar.setEnabled(true);
                }
            }
        }.execute();
    }

    private void mostrar(ResumoFinanceiro resumo) {
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        estado.setText("Saldo em aberto: R$ " + formato.format(resumo.saldoEmAberto())
                + " | Recebido no período: R$ " + formato.format(resumo.totalRecebido()));
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case NAO_AUTORIZADO -> "Você não tem permissão para consultar este relatório.";
                case DADOS_INVALIDOS -> "Confira a pessoa e os períodos informados.";
                case INDISPONIVEL -> "Relatório indisponível. Tente novamente.";
                default -> "Não foi possível consultar o relatório financeiro.";
            };
        }
        return "Não foi possível consultar o relatório financeiro.";
    }
}
