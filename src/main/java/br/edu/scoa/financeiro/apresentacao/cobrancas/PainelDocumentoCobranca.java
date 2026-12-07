package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.dominio.DocumentoCobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.NaturezaDocumento;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;

public final class PainelDocumentoCobranca extends JPanel {
    private final JTextField cobrancaId = new JTextField(12);
    private final JTextField codigo = new JTextField(24);
    private final JTextField emissao = new JTextField(12);
    private final JTextField vencimento = new JTextField(12);
    private final JTextField valor = new JTextField(12);
    private final JComboBox<NaturezaDocumento> natureza = new JComboBox<>(NaturezaDocumento.values());
    private final JButton registrar = new JButton("Registrar documento");
    private final JLabel estado = new JLabel("Informe os dados do documento recebido.");
    private final ControladorDocumentoCobranca controlador;

    public PainelDocumentoCobranca(ControladorDocumentoCobranca controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var titulo = new JLabel("Documento de cobrança");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        var campos = new JPanel(new GridLayout(0, 2, 10, 10));
        campo(campos, "ID da cobrança", cobrancaId, "cobrancaIdDocumento");
        campo(campos, "Código recebido", codigo, "codigoDocumento");
        campo(campos, "Emissão (AAAA-MM-DD)", emissao, "emissaoDocumento");
        campo(campos, "Vencimento (AAAA-MM-DD)", vencimento, "vencimentoDocumento");
        campo(campos, "Valor (vírgula decimal)", valor, "valorDocumento");
        natureza.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> lista, Object item,
                    int indice, boolean selecionado, boolean foco) {
                String texto = nomeNatureza((NaturezaDocumento) item);
                return super.getListCellRendererComponent(lista, texto, indice, selecionado, foco);
            }
        });
        campo(campos, "Natureza", natureza, "naturezaDocumento");
        add(new JScrollPane(campos), BorderLayout.CENTER);

        var rodape = new JPanel(new BorderLayout(10, 10));
        registrar.setName("registrarDocumentoCobranca");
        rodape.add(registrar, BorderLayout.WEST);
        estado.setName("estadoDocumentoCobranca");
        rodape.add(estado, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        registrar.addActionListener(evento -> registrar());
    }

    private void campo(JPanel painel, String rotulo, JComponent campo, String nome) {
        var label = new JLabel(rotulo);
        label.setLabelFor(campo);
        campo.setName(nome);
        painel.add(label);
        painel.add(campo);
    }

    private void registrar() {
        var id = cobrancaId.getText();
        var codigoDigitado = codigo.getText();
        var emissaoDigitada = emissao.getText();
        var vencimentoDigitado = vencimento.getText();
        var valorDigitado = valor.getText();
        var naturezaSelecionada = (NaturezaDocumento) natureza.getSelectedItem();
        habilitar(false);
        estado.setText("Registrando documento...");
        new SwingWorker<DocumentoCobranca, Void>() {
            @Override
            protected DocumentoCobranca doInBackground() {
                return controlador.registrar(id, codigoDigitado, emissaoDigitada, vencimentoDigitado,
                        valorDigitado, naturezaSelecionada);
            }

            @Override
            protected void done() {
                try {
                    var documento = get();
                    limpar();
                    estado.setText("Documento " + documento.id() + " registrado.");
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Registro interrompido. Consulte a cobrança antes de repetir.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    habilitar(true);
                }
            }
        }.execute();
    }

    private void limpar() {
        cobrancaId.setText("");
        codigo.setText("");
        emissao.setText("");
        vencimento.setText("");
        valor.setText("");
        cobrancaId.requestFocusInWindow();
    }

    private void habilitar(boolean ativo) {
        for (var campo : new JComponent[]{cobrancaId, codigo, emissao, vencimento, valor, natureza, registrar}) {
            campo.setEnabled(ativo);
        }
    }

    private String nomeNatureza(NaturezaDocumento natureza) {
        return switch (natureza) {
            case REAL -> "Real";
            case DEMONSTRATIVO -> "Demonstrativo";
        };
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case DADOS_INVALIDOS -> "Revise cobrança, datas, código e valor do documento.";
                case NAO_ENCONTRADO -> "Cobrança não encontrada.";
                case NAO_AUTORIZADO -> "Você não tem permissão para registrar documento nesta cobrança.";
                case CONFLITO -> "A cobrança não aceita este documento ou os dados divergem.";
                case INDISPONIVEL -> "Serviço financeiro indisponível. Tente novamente.";
                default -> "Não foi possível registrar o documento.";
            };
        }
        return "Não foi possível registrar o documento.";
    }
}
