package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public final class PainelGerarCobrancaMensal extends JPanel {
    private final ControladorGerarCobrancaMensal controlador;
    private final JTextField contratoId = new JTextField(16);
    private final JTextField competencia = new JTextField(16);
    private final JTextField vencimento = new JTextField(16);
    private final JTextField matriculaId = new JTextField(16);
    private final JTextField periodoId = new JTextField(16);
    private final JButton registrar = new JButton("Gerar cobrança");
    private final JLabel estado = new JLabel("Informe os dados da competência.");

    public PainelGerarCobrancaMensal(ControladorGerarCobrancaMensal controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var campos = new JPanel(new GridLayout(0, 2, 8, 8));
        campo(campos, "Contrato", contratoId, "contratoCobrancaMensal");
        campo(campos, "Competência (AAAA-MM)", competencia, "competenciaCobrancaMensal");
        campo(campos, "Vencimento (AAAA-MM-DD)", vencimento, "vencimentoCobrancaMensal");
        campo(campos, "Matrícula (modalidade por carga)", matriculaId, "matriculaCobrancaMensal");
        campo(campos, "Período (modalidade por carga)", periodoId, "periodoCobrancaMensal");
        add(campos, BorderLayout.CENTER);

        var rodape = new JPanel(new BorderLayout(8, 8));
        registrar.setName("gerarCobrancaMensal");
        estado.setName("estadoCobrancaMensal");
        rodape.add(registrar, BorderLayout.WEST);
        rodape.add(estado, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        registrar.addActionListener(evento -> registrar());
    }

    private void campo(JPanel painel, String titulo, JTextField campo, String nome) {
        campo.setName(nome);
        painel.add(new JLabel(titulo));
        painel.add(campo);
    }

    private void registrar() {
        registrar.setEnabled(false);
        estado.setText("Gerando cobrança...");
        var contrato = contratoId.getText();
        var competenciaTexto = competencia.getText();
        var data = vencimento.getText();
        var matricula = matriculaId.getText();
        var periodoIdTexto = periodoId.getText();
        new SwingWorker<Cobranca, Void>() {
            @Override
            protected Cobranca doInBackground() {
                return controlador.registrar(contrato, competenciaTexto, data, matricula, periodoIdTexto);
            }

            @Override
            protected void done() {
                try {
                    var cobranca = get();
                    estado.setText("Cobrança " + cobranca.id() + " registrada.");
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Operação interrompida. Tente novamente.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    registrar.setEnabled(true);
                }
            }
        }.execute();
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case NAO_AUTORIZADO -> "Você não tem permissão para gerar esta cobrança.";
                case NAO_ENCONTRADO -> "Contrato financeiro não encontrado.";
                case CONFLITO -> "Não foi possível gerar a cobrança para esta competência.";
                case DADOS_INVALIDOS -> "Confira os dados informados.";
                case INDISPONIVEL -> "Serviço indisponível. Tente novamente.";
                case OPERACAO_REPETIDA -> "Esta operação já foi processada.";
            };
        }
        return "Não foi possível gerar a cobrança.";
    }
}
