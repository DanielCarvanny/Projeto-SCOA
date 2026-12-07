package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.FormaPagamento;
import br.edu.scoa.financeiro.dominio.Pagamento;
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

public final class PainelPagamentos extends JPanel {
    private final JTextField cobrancaId = new JTextField(12);
    private final JTextField data = new JTextField(12);
    private final JTextField valor = new JTextField(12);
    private final JComboBox<FormaPagamento> forma = new JComboBox<>(FormaPagamento.values());
    private final JTextField comprovante = new JTextField(20);
    private final JButton registrar = new JButton("Registrar recebimento");
    private final JLabel estado = new JLabel("Preencha os dados do recebimento.");
    private final ControladorPagamentos controlador;

    public PainelPagamentos(ControladorPagamentos controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var titulo = new JLabel("Registrar pagamento");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        var campos = new JPanel(new GridLayout(0, 2, 10, 10));
        campo(campos, "ID da cobrança", cobrancaId, "cobrancaIdPagamento");
        campo(campos, "Data (AAAA-MM-DD)", data, "dataPagamento");
        campo(campos, "Valor (vírgula decimal)", valor, "valorPagamento");
        forma.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> lista, Object item,
                    int indice, boolean selecionado, boolean foco) {
                String texto = nomeForma((FormaPagamento) item);
                return super.getListCellRendererComponent(lista, texto, indice, selecionado, foco);
            }
        });
        campo(campos, "Forma", forma, "formaPagamento");
        campo(campos, "Comprovante", comprovante, "comprovantePagamento");
        add(new JScrollPane(campos), BorderLayout.CENTER);

        var rodape = new JPanel(new BorderLayout(10, 10));
        registrar.setName("registrarPagamento");
        rodape.add(registrar, BorderLayout.WEST);
        estado.setName("estadoPagamento");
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
        var dataDigitada = data.getText();
        var valorDigitado = valor.getText();
        var formaSelecionada = (FormaPagamento) forma.getSelectedItem();
        var comprovanteDigitado = comprovante.getText();
        habilitar(false);
        estado.setText("Registrando recebimento...");
        new SwingWorker<Pagamento, Void>() {
            @Override
            protected Pagamento doInBackground() {
                return controlador.registrar(id, dataDigitada, valorDigitado, formaSelecionada,
                        comprovanteDigitado);
            }

            @Override
            protected void done() {
                try {
                    var pagamento = get();
                    limpar();
                    estado.setText("Pagamento " + pagamento.id() + " registrado.");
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
        data.setText("");
        valor.setText("");
        comprovante.setText("");
        cobrancaId.requestFocusInWindow();
    }

    private void habilitar(boolean ativo) {
        for (var campo : new JComponent[]{cobrancaId, data, valor, forma, comprovante, registrar}) {
            campo.setEnabled(ativo);
        }
    }

    private String nomeForma(FormaPagamento forma) {
        return switch (forma) {
            case BOLETO -> "Boleto";
            case PIX -> "Pix";
            case CARTAO -> "Cartão";
            case DINHEIRO -> "Dinheiro";
        };
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case DADOS_INVALIDOS -> "Revise o ID, a data, o valor e o comprovante.";
                case NAO_ENCONTRADO -> "Cobrança não encontrada.";
                case NAO_AUTORIZADO -> "Você não tem permissão para registrar recebimento nesta cobrança.";
                case CONFLITO -> "Comprovante já usado ou cobrança incompatível.";
                case INDISPONIVEL -> "Serviço financeiro indisponível. Tente novamente.";
                default -> "Não foi possível registrar o pagamento.";
            };
        }
        return "Não foi possível registrar o pagamento.";
    }
}
