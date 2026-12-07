package br.edu.scoa.almoxarifado.apresentacao;

import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.apresentacao.identidade.MensagensIdentidade;
import br.edu.scoa.almoxarifado.aplicacao.GestaoAlmoxarifado;
import br.edu.scoa.almoxarifado.aplicacao.GestaoEstoque;
import br.edu.scoa.almoxarifado.aplicacao.GestaoRetiradas;
import br.edu.scoa.almoxarifado.aplicacao.LinhaRelatorioSaldo;
import br.edu.scoa.almoxarifado.aplicacao.RelatoriosEstoque;
import br.edu.scoa.almoxarifado.dominio.Localizacao;
import br.edu.scoa.almoxarifado.dominio.Produto;
import br.edu.scoa.almoxarifado.dominio.TipoProduto;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Objects;

/** Consulta de saldo e cadastro de itens pelo caso de uso do Almoxarifado. */
public final class PainelConsultaEstoque extends JPanel {
    private final GestaoAlmoxarifado gestao;
    private final GestaoEstoque gestaoEstoque;
    private final GestaoRetiradas gestaoRetiradas;
    private final ServicoIdentidade identidade;
    private final RelatoriosEstoque relatorios;
    private final Sessao sessao;
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"ID", "Produto", "Tipo", "Saldo", "Mínimo", "Máximo", "Alerta", "Conciliação"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel estado = new JLabel("Pronto.");
    private final JButton atualizar = new JButton("Atualizar consulta");
    private final JButton cadastrar = new JButton("Cadastrar item");
    private final JTextField nome = new JTextField(24);
    private final JComboBox<TipoProduto> tipo = new JComboBox<>(TipoProduto.values());
    private final JTextField unidade = new JTextField("UN", 10);
    private final JTextField codigoBarras = new JTextField(20);
    private final JComboBox<Localizacao> localizacao = new JComboBox<>();
    private final JTextField estoqueMinimo = new JTextField("0", 8);
    private final JTextField estoqueMaximo = new JTextField("0", 8);

    public PainelConsultaEstoque(GestaoAlmoxarifado gestao, GestaoEstoque gestaoEstoque,
                                 GestaoRetiradas gestaoRetiradas, ServicoIdentidade identidade,
                                 RelatoriosEstoque relatorios, Sessao sessao) {
        this.gestao = Objects.requireNonNull(gestao);
        this.gestaoEstoque = Objects.requireNonNull(gestaoEstoque);
        this.gestaoRetiradas = Objects.requireNonNull(gestaoRetiradas);
        this.identidade = Objects.requireNonNull(identidade);
        this.relatorios = Objects.requireNonNull(relatorios);
        this.sessao = Objects.requireNonNull(sessao);
        setLayout(new BorderLayout(8, 8));
        var titulo = new JLabel("Almoxarifado");
        titulo.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));
        add(titulo, BorderLayout.NORTH);

        var abas = new JTabbedPane();
        abas.addTab("Produtos e saldos", painelConsulta());
        abas.addTab("Cadastrar item", painelCadastro());
        abas.addTab("Entrada e saída", new PainelMovimentacaoEstoque(gestao, gestaoEstoque, relatorios, sessao));
        abas.addTab("Retiradas e devoluções", new PainelRetiradas(gestao, gestaoRetiradas, identidade, sessao));
        add(abas, BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);
        atualizar();
    }

    private JPanel painelConsulta() {
        var painel = new JPanel(new BorderLayout(8, 8));
        painel.add(new JScrollPane(new JTable(modelo)), BorderLayout.CENTER);
        atualizar.addActionListener(evento -> atualizar());
        painel.add(atualizar, BorderLayout.SOUTH);
        return painel;
    }

    private JPanel painelCadastro() {
        var formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        var pos = new GridBagConstraints();
        pos.insets = new Insets(5, 5, 5, 5);
        pos.anchor = GridBagConstraints.WEST;
        pos.fill = GridBagConstraints.HORIZONTAL;
        pos.weightx = 0;
        int linha = 0;
        campo(formulario, pos, linha++, "Nome do item", nome);
        campo(formulario, pos, linha++, "Tipo", tipo);
        campo(formulario, pos, linha++, "Unidade (ex.: UN)", unidade);
        campo(formulario, pos, linha++, "Código de barras (opcional)", codigoBarras);
        campo(formulario, pos, linha++, "Localização", localizacao);
        campo(formulario, pos, linha++, "Estoque mínimo", estoqueMinimo);
        campo(formulario, pos, linha++, "Estoque máximo", estoqueMaximo);
        cadastrar.addActionListener(evento -> cadastrarItem());
        pos.gridx = 1; pos.gridy = linha; pos.weightx = 1;
        formulario.add(cadastrar, pos);
        var ajuda = new JLabel("O cadastro inicia o saldo em zero. Registre uma entrada para adicionar quantidade.");
        var container = new JPanel(new BorderLayout(8, 8));
        container.add(formulario, BorderLayout.NORTH);
        container.add(ajuda, BorderLayout.SOUTH);
        return container;
    }

    private static void campo(JPanel painel, GridBagConstraints pos, int linha, String rotulo, JComponent entrada) {
        pos.gridy = linha; pos.gridx = 0; pos.weightx = 0;
        painel.add(new JLabel(rotulo), pos);
        pos.gridx = 1; pos.weightx = 1;
        entrada.setName("almoxarifado." + rotulo.replaceAll("[^A-Za-z0-9]+", "").toLowerCase());
        painel.add(entrada, pos);
    }

    private void atualizar() {
        estado.setText("Consultando produtos e localizações...");
        setControlesAtivos(false);
        new SwingWorker<Consulta, Void>() {
            @Override protected Consulta doInBackground() {
                var saldos = relatorios.saldos(sessao).produtos();
                return new Consulta(saldos, gestao.consultarLocalizacoes());
            }

            @Override protected void done() {
                try {
                    var consulta = get();
                    modelo.setRowCount(0);
                    for (var linha : consulta.saldos()) modelo.addRow(new Object[]{linha.produtoId(), linha.produto(),
                            linha.tipo(), linha.saldoPersistido(), linha.estoqueMinimo(), linha.estoqueMaximo(),
                            linha.alerta(), linha.reconciliado() ? "OK" : "Divergência: " + linha.divergencia()});
                    preencherLocalizacoes(consulta.localizacoes());
                    estado.setText(consulta.saldos().size() + " produto(s); " + consulta.localizacoes().size() + " localização(ões).");
                } catch (Exception erro) {
                    estado.setText("Consulta indisponível.");
                    JOptionPane.showMessageDialog(PainelConsultaEstoque.this,
                            mensagem(erro), "Falha na consulta", JOptionPane.ERROR_MESSAGE);
                } finally { setControlesAtivos(true); }
            }
        }.execute();
    }

    private void preencherLocalizacoes(List<Localizacao> localizacoes) {
        var escolhida = (Localizacao) localizacao.getSelectedItem();
        localizacao.removeAllItems();
        for (var item : localizacoes) if (item.ativa()) localizacao.addItem(item);
        localizacao.setRenderer((lista, valor, indice, selecionado, foco) ->
                new DefaultListCellRenderer().getListCellRendererComponent(lista,
                        valor == null ? "Nenhuma localização ativa" : valor.nome(), indice, selecionado, foco));
        if (escolhida != null) for (int i = 0; i < localizacao.getItemCount(); i++)
            if (localizacao.getItemAt(i).id() == escolhida.id()) localizacao.setSelectedIndex(i);
        cadastrar.setEnabled(localizacao.getItemCount() > 0);
    }

    private void cadastrarItem() {
        String nomeInformado = nome.getText();
        String unidadeInformada = unidade.getText();
        String codigoInformado = codigoBarras.getText().isBlank() ? null : codigoBarras.getText();
        var tipoInformado = (TipoProduto) tipo.getSelectedItem();
        var localInformada = (Localizacao) localizacao.getSelectedItem();
        final int minimo, maximo;
        try {
            minimo = Integer.parseInt(estoqueMinimo.getText().trim());
            maximo = Integer.parseInt(estoqueMaximo.getText().trim());
            if (minimo < 0 || maximo < minimo) throw new IllegalArgumentException("Confira os limites mínimo e máximo.");
            if (localInformada == null) throw new IllegalArgumentException("Cadastre uma localização antes do item.");
            if (tipoInformado == null) throw new IllegalArgumentException("Selecione o tipo do item.");
        } catch (NumberFormatException erro) {
            JOptionPane.showMessageDialog(this, "Estoque mínimo e máximo devem ser números inteiros.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        } catch (IllegalArgumentException erro) {
            JOptionPane.showMessageDialog(this, erro.getMessage(), "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        setControlesAtivos(false);
        estado.setText("Cadastrando item...");
        new SwingWorker<Produto, Void>() {
            @Override protected Produto doInBackground() {
                // Revalida a sessão real antes de permitir a escrita.
                if (!identidade.coordenador(sessao)) throw new SecurityException("Acesso permitido somente a coordenador ativo.");
                return gestao.cadastrarProduto(nomeInformado, tipoInformado, unidadeInformada,
                        codigoInformado, localInformada.id(), minimo, maximo);
            }

            @Override protected void done() {
                try {
                    var produto = get();
                    estado.setText("Item cadastrado: " + produto.nome() + " (saldo inicial zero).");
                    nome.setText(""); unidade.setText("UN"); codigoBarras.setText("");
                    estoqueMinimo.setText("0"); estoqueMaximo.setText("0");
                    atualizar();
                    JOptionPane.showMessageDialog(PainelConsultaEstoque.this,
                            "Item cadastrado com saldo inicial zero.", "Cadastro concluído", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception erro) {
                    estado.setText("Cadastro não concluído.");
                    JOptionPane.showMessageDialog(PainelConsultaEstoque.this,
                            mensagem(erro), "Falha no cadastro", JOptionPane.ERROR_MESSAGE);
                    setControlesAtivos(true);
                }
            }
        }.execute();
    }

    private void setControlesAtivos(boolean ativo) {
        atualizar.setEnabled(ativo);
        cadastrar.setEnabled(ativo && localizacao.getItemCount() > 0);
    }

    private static String mensagem(Exception erro) {
        Throwable causa = erro;
        while (causa.getCause() != null) causa = causa.getCause();
        return causa instanceof SecurityException ? "Acesso permitido somente a coordenador ativo."
                : causa instanceof FalhaIdentidade falha ? MensagensIdentidade.erro(falha)
                : causa instanceof IllegalArgumentException ? causa.getMessage()
                : "Não foi possível concluir a operação. Verifique o banco e tente novamente.";
    }

    private record Consulta(List<LinhaRelatorioSaldo> saldos, List<Localizacao> localizacoes) {}
}
