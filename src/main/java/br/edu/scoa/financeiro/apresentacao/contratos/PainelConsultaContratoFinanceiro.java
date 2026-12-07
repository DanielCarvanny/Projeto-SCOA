package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public final class PainelConsultaContratoFinanceiro extends JPanel {
    private final ControladorConsultaContratoFinanceiro controlador;
    private final JTextField contratoId = new JTextField(12);
    private final JButton consultar = new JButton("Consultar contrato");
    private final JLabel estado = new JLabel("Informe o ID do contrato.");
    private final JTextArea resultado = new JTextArea(8, 36);

    public PainelConsultaContratoFinanceiro(ControladorConsultaContratoFinanceiro controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var titulo = new JLabel("Consulta de contrato financeiro");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        var campos = new JPanel(new BorderLayout(8, 8));
        contratoId.setName("contratoIdConsulta");
        campos.add(new JLabel("ID do contrato"), BorderLayout.WEST);
        campos.add(contratoId, BorderLayout.CENTER);
        consultar.setName("consultarContrato");
        campos.add(consultar, BorderLayout.EAST);
        resultado.setName("resultadoContrato");
        resultado.setEditable(false);
        var conteudo = new JPanel(new BorderLayout(8, 8));
        conteudo.add(campos, BorderLayout.NORTH);
        conteudo.add(new JScrollPane(resultado), BorderLayout.CENTER);
        add(conteudo, BorderLayout.CENTER);
        estado.setName("estadoConsultaContrato");
        add(estado, BorderLayout.SOUTH);
        consultar.addActionListener(evento -> carregar());
    }

    private void carregar() {
        var id = contratoId.getText();
        consultar.setEnabled(false);
        estado.setText("Consultando contrato...");
        new SwingWorker<ContratoFinanceiro, Void>() {
            @Override
            protected ContratoFinanceiro doInBackground() {
                return controlador.consultar(id);
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                    estado.setText("Contrato consultado.");
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Consulta interrompida. Tente novamente.");
                } catch (ExecutionException erro) {
                    resultado.setText("");
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    consultar.setEnabled(true);
                }
            }
        }.execute();
    }

    private void mostrar(ContratoFinanceiro contrato) {
        var modalidade = contrato.modalidade();
        resultado.setText("Contrato: " + contrato.id()
                + "\nPessoa: " + contrato.pessoaId()
                + "\nAluno: " + (contrato.alunoId() == null ? "Não informado" : contrato.alunoId())
                + "\nVigência: " + contrato.inicio() + " até "
                + (contrato.fim() == null ? "sem data final" : contrato.fim())
                + "\nAtivo: " + (contrato.ativo() ? "Sim" : "Não")
                + "\nModalidade: " + modalidade.tipo()
                + "\nValor: " + modalidade.valor().toPlainString()
                + "\nCritério: " + (modalidade.criterio() == null ? "Não informado" : modalidade.criterio()));
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case DADOS_INVALIDOS -> "Informe um ID de contrato válido.";
                case NAO_ENCONTRADO -> "Contrato não encontrado.";
                case NAO_AUTORIZADO -> "Você não tem permissão para consultar este contrato.";
                case INDISPONIVEL -> "Consulta indisponível. Tente novamente.";
                default -> "Não foi possível consultar o contrato.";
            };
        }
        return "Não foi possível consultar o contrato.";
    }
}
