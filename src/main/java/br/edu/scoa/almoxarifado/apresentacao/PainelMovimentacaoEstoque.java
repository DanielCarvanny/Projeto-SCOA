package br.edu.scoa.almoxarifado.apresentacao;

import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.apresentacao.identidade.MensagensIdentidade;
import br.edu.scoa.almoxarifado.aplicacao.GestaoAlmoxarifado;
import br.edu.scoa.almoxarifado.aplicacao.GestaoEstoque;
import br.edu.scoa.almoxarifado.aplicacao.RelatoriosEstoque;
import br.edu.scoa.almoxarifado.dominio.Produto;
import br.edu.scoa.almoxarifado.dominio.TipoMovimentacao;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Registra entradas e saídas pelo caso de uso transacional do Almoxarifado. */
public final class PainelMovimentacaoEstoque extends JPanel {
    private final GestaoAlmoxarifado catalogo;
    private final GestaoEstoque gestao;
    private final RelatoriosEstoque relatorios;
    private final Sessao sessao;
    private final JComboBox<Produto> produto = new JComboBox<>();
    private final Map<Long, Integer> saldos = new HashMap<>();
    private final JComboBox<TipoMovimentacao> tipo = new JComboBox<>(TipoMovimentacao.values());
    private final JTextField quantidade = new JTextField("1", 12);
    private final JTextField origem = new JTextField("TELA_SWING", 24);
    private final JLabel saldo = new JLabel("Saldo atual: —");
    private final JLabel estado = new JLabel("Pronto.");
    private final JButton registrar = new JButton("Registrar movimentação");
    private final JButton atualizar = new JButton("Atualizar itens");

    public PainelMovimentacaoEstoque(GestaoAlmoxarifado catalogo, GestaoEstoque gestao,
                                     RelatoriosEstoque relatorios, Sessao sessao) {
        this.catalogo = Objects.requireNonNull(catalogo);
        this.gestao = Objects.requireNonNull(gestao);
        this.relatorios = Objects.requireNonNull(relatorios);
        this.sessao = Objects.requireNonNull(sessao);
        setLayout(new BorderLayout(8, 8));

        var formulario = new JPanel(new GridBagLayout());
        formulario.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        var pos = new GridBagConstraints();
        pos.insets = new Insets(6, 6, 6, 6);
        pos.anchor = GridBagConstraints.WEST;
        pos.fill = GridBagConstraints.HORIZONTAL;
        pos.gridx = 0; pos.gridy = 0; pos.weightx = 0;
        formulario.add(new JLabel("Item"), pos);
        pos.gridx = 1; pos.weightx = 1;
        formulario.add(produto, pos);
        pos.gridx = 0; pos.gridy++ ; pos.weightx = 0;
        formulario.add(new JLabel("Operação"), pos);
        pos.gridx = 1; pos.weightx = 1;
        formulario.add(tipo, pos);
        pos.gridx = 0; pos.gridy++; pos.weightx = 0;
        formulario.add(new JLabel("Quantidade"), pos);
        pos.gridx = 1; pos.weightx = 1;
        formulario.add(quantidade, pos);
        pos.gridx = 0; pos.gridy++; pos.weightx = 0;
        formulario.add(new JLabel("Origem / observação"), pos);
        pos.gridx = 1; pos.weightx = 1;
        formulario.add(origem, pos);
        pos.gridx = 1; pos.gridy++;
        formulario.add(saldo, pos);

        produto.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor instanceof Produto p ? p.nome() + " (" + p.tipo() + ")" : "Nenhum item ativo");
                return this;
            }
        });
        produto.addActionListener(evento -> atualizarSaldo());
        tipo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor == TipoMovimentacao.ENTRADA ? "Entrada" : valor == TipoMovimentacao.SAIDA ? "Saída" : "");
                return this;
            }
        });
        atualizar.addActionListener(evento -> carregarProdutos());
        registrar.addActionListener(evento -> registrarMovimentacao());

        var acoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        acoes.add(atualizar);
        acoes.add(registrar);
        pos.gridx = 0; pos.gridy++; pos.gridwidth = 2; pos.weightx = 1;
        formulario.add(acoes, pos);
        var conteudo = new JPanel(new BorderLayout());
        conteudo.add(formulario, BorderLayout.NORTH);
        conteudo.add(new JLabel("A saída não pode exceder o saldo. A movimentação é registrada com sua sessão e horário UTC."), BorderLayout.SOUTH);
        add(conteudo, BorderLayout.NORTH);
        add(estado, BorderLayout.SOUTH);
        carregarProdutos();
    }

    private void carregarProdutos() {
        bloquear(true);
        estado.setText("Carregando itens ativos...");
        new SwingWorker<Dados, Void>() {
            @Override protected Dados doInBackground() {
                var relatorio = relatorios.saldos(sessao); // valida a sessão antes de listar o catálogo nesta tela
                var itens = catalogo.consultarProdutos().stream().filter(Produto::ativo).toList();
                var saldosAtuais = new HashMap<Long, Integer>();
                relatorio.produtos().forEach(linha -> saldosAtuais.put(linha.produtoId(), linha.saldoPersistido()));
                return new Dados(itens, saldosAtuais);
            }
            @Override protected void done() {
                try {
                    var dados = get();
                    produto.removeAllItems();
                    dados.itens().forEach(produto::addItem);
                    saldos.clear(); saldos.putAll(dados.saldos());
                    var itens = dados.itens();
                    estado.setText(itens.size() + " item(ns) ativo(s).");
                    atualizarSaldo();
                } catch (Exception erro) {
                    estado.setText("Não foi possível carregar os itens.");
                    mostrarErro(erro);
                } finally { bloquear(false); }
            }
        }.execute();
    }

    private void atualizarSaldo() {
        var selecionado = (Produto) produto.getSelectedItem();
        if (selecionado == null) { saldo.setText("Saldo atual: —"); return; }
        saldo.setText("Saldo atual: " + saldos.getOrDefault(selecionado.id(), 0));
    }

    private void registrarMovimentacao() {
        var item = (Produto) produto.getSelectedItem();
        final int qtd;
        try {
            qtd = Integer.parseInt(quantidade.getText().trim());
            if (qtd <= 0) throw new NumberFormatException();
            if (item == null) throw new IllegalArgumentException("Selecione um item ativo.");
            if (origem.getText().isBlank()) throw new IllegalArgumentException("Informe a origem ou observação.");
        } catch (NumberFormatException erro) {
            JOptionPane.showMessageDialog(this, "Informe uma quantidade inteira maior que zero.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        } catch (IllegalArgumentException erro) {
            JOptionPane.showMessageDialog(this, erro.getMessage(), "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }

        var operacao = (TipoMovimentacao) tipo.getSelectedItem();
        if (operacao == null) {
            JOptionPane.showMessageDialog(this, "Selecione entrada ou saída.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var origemInformada = origem.getText().trim();
        bloquear(true);
        estado.setText(operacao == TipoMovimentacao.ENTRADA ? "Registrando entrada..." : "Registrando saída...");
        new SwingWorker<Integer, Void>() {
            @Override protected Integer doInBackground() {
                var movimento = operacao == TipoMovimentacao.ENTRADA
                        ? gestao.entrada(sessao, item.id(), qtd, origemInformada, "UI:" + UUID.randomUUID())
                        : gestao.saida(sessao, item.id(), qtd, origemInformada, "UI:" + UUID.randomUUID());
                return movimento.saldoResultante();
            }
            @Override protected void done() {
                try {
                    var novoSaldo = get();
                    estado.setText("Movimentação registrada. Novo saldo: " + novoSaldo + ".");
                    saldos.put(item.id(), novoSaldo);
                    quantidade.setText("1");
                    atualizarSaldo();
                    JOptionPane.showMessageDialog(PainelMovimentacaoEstoque.this,
                            "Movimentação registrada com sucesso. Saldo atual: " + novoSaldo + ".",
                            "Operação concluída", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception erro) {
                    estado.setText("Movimentação não concluída.");
                    mostrarErro(erro);
                } finally { bloquear(false); registrar.setEnabled(produto.getItemCount() > 0); }
            }
        }.execute();
    }

    private void bloquear(boolean bloqueado) {
        registrar.setEnabled(!bloqueado && produto.getItemCount() > 0);
        atualizar.setEnabled(!bloqueado);
        produto.setEnabled(!bloqueado);
        tipo.setEnabled(!bloqueado);
        quantidade.setEnabled(!bloqueado);
        origem.setEnabled(!bloqueado);
    }

    private void mostrarErro(Exception erro) {
        Throwable causa = erro;
        while (causa.getCause() != null) causa = causa.getCause();
        var mensagem = causa instanceof FalhaIdentidade falha ? MensagensIdentidade.erro(falha)
                : causa instanceof SecurityException ? "Acesso permitido somente a coordenador ativo."
                : causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                ? causa.getMessage() : "Não foi possível concluir a operação. Verifique o banco e tente novamente.";
        JOptionPane.showMessageDialog(this, mensagem, "Falha na movimentação", JOptionPane.ERROR_MESSAGE);
    }

    private record Dados(List<Produto> itens, Map<Long, Integer> saldos) {}
}
