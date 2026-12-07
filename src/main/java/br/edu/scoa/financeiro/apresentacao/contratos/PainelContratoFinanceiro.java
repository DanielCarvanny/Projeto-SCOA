package br.edu.scoa.financeiro.apresentacao.contratos;

import br.edu.scoa.financeiro.dominio.ContratoFinanceiro;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoModalidade;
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

public final class PainelContratoFinanceiro extends JPanel {
    private final JTextField pessoaId = new JTextField(12);
    private final JTextField alunoId = new JTextField(12);
    private final JTextField inicio = new JTextField(12);
    private final JTextField fim = new JTextField(12);
    private final JComboBox<TipoModalidade> tipo = new JComboBox<>(TipoModalidade.values());
    private final JTextField valor = new JTextField(12);
    private final JTextField criterio = new JTextField(24);
    private final JButton salvar = new JButton("Cadastrar contrato");
    private final JLabel estado = new JLabel("Preencha os dados do contrato.");
    private final ControladorContratosFinanceiros controlador;

    public PainelContratoFinanceiro(ControladorContratosFinanceiros controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var titulo = new JLabel("Contrato financeiro");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        var campos = new JPanel(new GridLayout(0, 2, 10, 10));
        campo(campos, "Pessoa institucional", pessoaId, "pessoaId");
        campo(campos, "Vínculo de aluno (opcional)", alunoId, "alunoId");
        campo(campos, "Início da vigência (AAAA-MM-DD)", inicio, "vigenciaInicio");
        campo(campos, "Fim da vigência (opcional)", fim, "vigenciaFim");
        tipo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> lista, Object item,
                    int indice, boolean selecionado, boolean foco) {
                String texto = item == TipoModalidade.FIXA ? "Valor fixo mensal" : "Por carga horária";
                return super.getListCellRendererComponent(lista, texto, indice, selecionado, foco);
            }
        });
        campo(campos, "Modalidade", tipo, "tipoModalidade");
        campo(campos, "Valor (vírgula decimal, sem milhar)", valor, "valorModalidade");
        campo(campos, "Critério de proporcionalidade", criterio, "criterioProporcionalidade");
        tipo.addActionListener(evento -> criterio.setEnabled(tipo.getSelectedItem() == TipoModalidade.FIXA));
        criterio.setEnabled(tipo.getSelectedItem() == TipoModalidade.FIXA);
        add(new JScrollPane(campos), BorderLayout.CENTER);

        var rodape = new JPanel(new BorderLayout(10, 10));
        salvar.setName("salvarContrato");
        rodape.add(salvar, BorderLayout.WEST);
        estado.setName("estadoContrato");
        rodape.add(estado, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        salvar.addActionListener(evento -> salvar());
    }

    private void campo(JPanel painel, String rotulo, JComponent campo, String nome) {
        var label = new JLabel(rotulo);
        label.setLabelFor(campo);
        campo.setName(nome);
        painel.add(label);
        painel.add(campo);
    }

    private void salvar() {
        var pessoa = pessoaId.getText();
        var aluno = alunoId.getText();
        var dataInicio = inicio.getText();
        var dataFim = fim.getText();
        var modalidade = (TipoModalidade) tipo.getSelectedItem();
        var valorDigitado = valor.getText();
        var criterioDigitado = criterio.getText();
        habilitar(false);
        estado.setText("Salvando contrato...");
        new SwingWorker<ContratoFinanceiro, Void>() {
            @Override
            protected ContratoFinanceiro doInBackground() {
                return controlador.registrar(pessoa, aluno, dataInicio, dataFim, modalidade, valorDigitado, criterioDigitado);
            }

            @Override
            protected void done() {
                try {
                    var contrato = get();
                    limpar();
                    estado.setText("Contrato " + contrato.id() + " cadastrado.");
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Cadastro interrompido. Consulte os contratos antes de tentar novamente.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    habilitar(true);
                }
            }
        }.execute();
    }

    private void limpar() {
        pessoaId.setText("");
        alunoId.setText("");
        inicio.setText("");
        fim.setText("");
        valor.setText("");
        criterio.setText("");
        pessoaId.requestFocusInWindow();
    }

    private void habilitar(boolean ativo) {
        for (var campo : new JComponent[]{pessoaId, alunoId, inicio, fim, tipo, valor, criterio, salvar}) {
            campo.setEnabled(ativo);
        }
        criterio.setEnabled(ativo && tipo.getSelectedItem() == TipoModalidade.FIXA);
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case DADOS_INVALIDOS -> "Revise os campos, as datas e o valor informado.";
                case NAO_AUTORIZADO -> "Você não tem permissão para cadastrar contrato para esta pessoa.";
                case CONFLITO -> "Já existe um registro incompatível para esse contrato.";
                case INDISPONIVEL -> "Serviço financeiro indisponível. Tente novamente.";
                default -> "Não foi possível cadastrar o contrato.";
            };
        }
        return "Não foi possível cadastrar o contrato.";
    }
}
