package br.edu.scoa.almoxarifado.apresentacao;

import br.edu.scoa.academico.aplicacao.alunos.PessoaParaCadastro;
import br.edu.scoa.academico.aplicacao.identidade.FalhaIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.ServicoIdentidade;
import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.apresentacao.identidade.MensagensIdentidade;
import br.edu.scoa.almoxarifado.aplicacao.GestaoAlmoxarifado;
import br.edu.scoa.almoxarifado.aplicacao.GestaoRetiradas;
import br.edu.scoa.almoxarifado.dominio.Produto;
import br.edu.scoa.almoxarifado.dominio.RetiradaMaterial;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Tela de retirada e devolução; as regras de estoque e prazo ficam nos casos de uso. */
public final class PainelRetiradas extends JPanel {
    private static final ZoneId FUSO_INSTITUCIONAL = ZoneId.of("America/Sao_Paulo");
    private final GestaoAlmoxarifado catalogo;
    private final GestaoRetiradas gestao;
    private final ServicoIdentidade identidade;
    private final Sessao sessao;
    private final JComboBox<Produto> produto = new JComboBox<>();
    private final JLabel responsavel = new JLabel("Responsável não selecionado");
    private final JTextField prazo = new JTextField(12);
    private final JTextField quantidade = new JTextField("1", 10);
    private final JTextField quantidadeDevolucao = new JTextField("1", 10);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"ID", "Item", "Responsável", "Tipo", "Retirada", "Prazo", "Quantidade", "Devolvida", "Pendente"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable tabela = new JTable(modelo);
    private final JLabel estado = new JLabel("Pronto.");
    private final JButton buscarResponsavel = new JButton("Buscar por CPF");
    private final JButton retirar = new JButton("Registrar retirada");
    private final JButton devolver = new JButton("Registrar devolução");
    private final JButton atualizar = new JButton("Atualizar pendências");
    private PessoaParaCadastro pessoaSelecionada;
    private Map<Long, RetiradaMaterial> retiradasPorLinha = Map.of();

    public PainelRetiradas(GestaoAlmoxarifado catalogo, GestaoRetiradas gestao,
                           ServicoIdentidade identidade, Sessao sessao) {
        this.catalogo = Objects.requireNonNull(catalogo);
        this.gestao = Objects.requireNonNull(gestao);
        this.identidade = Objects.requireNonNull(identidade);
        this.sessao = Objects.requireNonNull(sessao);
        setLayout(new BorderLayout(8, 8));

        var abas = new JTabbedPane();
        abas.addTab("Nova retirada", formularioRetirada());
        abas.addTab("Devoluções pendentes", painelPendencias());
        add(abas, BorderLayout.CENTER);
        add(estado, BorderLayout.SOUTH);
        carregarProdutos();
        atualizarPendencias();
    }

    private JPanel formularioRetirada() {
        var painel = new JPanel(new GridBagLayout());
        painel.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        var pos = new GridBagConstraints();
        pos.insets = new Insets(6, 6, 6, 6);
        pos.anchor = GridBagConstraints.WEST;
        pos.fill = GridBagConstraints.HORIZONTAL;
        campo(painel, pos, 0, "Item", produto);
        campo(painel, pos, 1, "Pessoa responsável", linhaResponsavel());
        campo(painel, pos, 2, "Quantidade retirada", quantidade);
        campo(painel, pos, 3, "Prazo (AAAA-MM-DD)", prazo);
        pos.gridx = 1; pos.gridy = 4; pos.weightx = 1;
        painel.add(retirar, pos);
        var ajuda = new JLabel("A retirada registra a saída do estoque. O prazo é informado pelo operador.");
        pos.gridx = 1; pos.gridy = 5;
        painel.add(ajuda, pos);
        buscarResponsavel.addActionListener(evento -> buscarPessoa());
        retirar.addActionListener(evento -> registrarRetirada());
        produto.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean selecionado, boolean foco) {
                super.getListCellRendererComponent(lista, valor, indice, selecionado, foco);
                setText(valor instanceof Produto p ? p.nome() + " (" + p.tipo() + ")" : "Nenhum item ativo");
                return this;
            }
        });
        return painel;
    }

    private JComponent linhaResponsavel() {
        var linha = new JPanel(new BorderLayout(8, 0));
        linha.add(responsavel, BorderLayout.CENTER);
        linha.add(buscarResponsavel, BorderLayout.EAST);
        return linha;
    }

    private JPanel painelPendencias() {
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        var painel = new JPanel(new BorderLayout(8, 8));
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        var acoes = new JPanel(new FlowLayout(FlowLayout.LEFT));
        acoes.add(new JLabel("Quantidade devolvida agora"));
        acoes.add(quantidadeDevolucao);
        acoes.add(devolver);
        acoes.add(atualizar);
        painel.add(acoes, BorderLayout.SOUTH);
        devolver.addActionListener(evento -> registrarDevolucao());
        atualizar.addActionListener(evento -> atualizarPendencias());
        tabela.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) preencherQuantidadePendente();
        });
        return painel;
    }

    private static void campo(JPanel painel, GridBagConstraints pos, int linha, String rotulo, JComponent entrada) {
        pos.gridx = 0; pos.gridy = linha; pos.weightx = 0;
        painel.add(new JLabel(rotulo), pos);
        pos.gridx = 1; pos.weightx = 1;
        painel.add(entrada, pos);
    }

    private void carregarProdutos() {
        new SwingWorker<List<Produto>, Void>() {
            @Override protected List<Produto> doInBackground() {
                if (!identidade.coordenador(sessao)) throw new SecurityException("Acesso permitido somente a coordenador ativo.");
                return catalogo.consultarProdutos().stream().filter(Produto::ativo).toList();
            }
            @Override protected void done() {
                try {
                    produto.removeAllItems();
                    for (var item : get()) produto.addItem(item);
                    retirar.setEnabled(produto.getItemCount() > 0);
                } catch (Exception erro) { mostrarErro(erro); }
            }
        }.execute();
    }

    private void buscarPessoa() {
        String cpf = JOptionPane.showInputDialog(this, "CPF da pessoa responsável:", "Localizar responsável", JOptionPane.QUESTION_MESSAGE);
        if (cpf == null || cpf.isBlank()) return;
        buscarResponsavel.setEnabled(false);
        new SwingWorker<PessoaParaCadastro, Void>() {
            @Override protected PessoaParaCadastro doInBackground() {
                return identidade.consultarPessoa(sessao, cpf.trim())
                        .orElseThrow(() -> new IllegalArgumentException("Pessoa não encontrada."));
            }
            @Override protected void done() {
                try {
                    pessoaSelecionada = get();
                    responsavel.setText(pessoaSelecionada.nome() + " (cadastro localizado)");
                    estado.setText("Responsável confirmado pela Identidade.");
                } catch (Exception erro) {
                    pessoaSelecionada = null;
                    responsavel.setText("Responsável não selecionado");
                    mostrarErro(erro);
                } finally { buscarResponsavel.setEnabled(true); }
            }
        }.execute();
    }

    private void registrarRetirada() {
        var item = (Produto) produto.getSelectedItem();
        if (item == null || pessoaSelecionada == null) {
            JOptionPane.showMessageDialog(this, "Selecione um item e localize uma pessoa responsável.", "Dados incompletos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        final int qtd;
        final LocalDate dataPrazo;
        try {
            qtd = Integer.parseInt(quantidade.getText().trim());
            dataPrazo = LocalDate.parse(prazo.getText().trim());
            if (qtd <= 0) throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        } catch (NumberFormatException | DateTimeParseException erro) {
            JOptionPane.showMessageDialog(this, "Informe quantidade inteira e prazo no formato AAAA-MM-DD.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        } catch (IllegalArgumentException erro) {
            JOptionPane.showMessageDialog(this, erro.getMessage(), "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var responsavelId = pessoaSelecionada.pessoaId();
        var hoje = LocalDate.now(Clock.system(FUSO_INSTITUCIONAL));
        retirar.setEnabled(false);
        estado.setText("Registrando retirada...");
        new SwingWorker<RetiradaMaterial, Void>() {
            @Override protected RetiradaMaterial doInBackground() {
                return gestao.retirar(sessao, item.id(), responsavelId, qtd, hoje, dataPrazo,
                        "TELA_SWING", "UI:R:" + UUID.randomUUID());
            }
            @Override protected void done() {
                try {
                    var retirada = get();
                    estado.setText("Retirada " + retirada.id() + " registrada. Saldo atualizado.");
                    quantidade.setText("1"); pessoaSelecionada = null;
                    responsavel.setText("Responsável não selecionado"); prazo.setText("");
                    atualizarPendencias();
                    JOptionPane.showMessageDialog(PainelRetiradas.this,
                            "Retirada registrada. Identificador: " + retirada.id(), "Retirada concluída", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception erro) { estado.setText("Retirada não concluída."); mostrarErro(erro); }
                finally { retirar.setEnabled(produto.getItemCount() > 0); }
            }
        }.execute();
    }

    private void atualizarPendencias() {
        atualizar.setEnabled(false);
        estado.setText("Consultando devoluções pendentes...");
        new SwingWorker<ConsultaPendencias, Void>() {
            @Override protected ConsultaPendencias doInBackground() {
                var pendentes = gestao.listarPendentes(sessao);
                var produtos = new HashMap<Long, String>();
                catalogo.consultarProdutos().forEach(p -> produtos.put(p.id(), p.nome()));
                var pessoas = new HashMap<Long, String>();
                for (var retirada : pendentes) {
                    pessoas.computeIfAbsent(retirada.responsavelId(), id -> identidade.consultarPessoa(sessao, id)
                            .map(PessoaParaCadastro::nome).orElse("Pessoa não localizada"));
                }
                return new ConsultaPendencias(pendentes, produtos, pessoas);
            }
            @Override protected void done() {
                try {
                    var consulta = get();
                    retiradasPorLinha = new HashMap<>();
                    modelo.setRowCount(0);
                    for (var retirada : consulta.retiradas()) {
                        retiradasPorLinha.put(retirada.id(), retirada);
                        modelo.addRow(new Object[]{retirada.id(), consulta.produtos().getOrDefault(retirada.produtoId(), "Item " + retirada.produtoId()),
                                consulta.pessoas().getOrDefault(retirada.responsavelId(), "Pessoa"), retirada.tipoProduto(),
                                retirada.dataRetirada(), retirada.prazoDevolucao(), retirada.quantidade(),
                                retirada.quantidadeDevolvida(), retirada.pendente()});
                    }
                    estado.setText(consulta.retiradas().size() + " retirada(s) com devolução pendente.");
                    preencherQuantidadePendente();
                } catch (Exception erro) { mostrarErro(erro); }
                finally { atualizar.setEnabled(true); }
            }
        }.execute();
    }

    private void preencherQuantidadePendente() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) return;
        var id = ((Number) modelo.getValueAt(tabela.convertRowIndexToModel(linha), 0)).longValue();
        var retirada = retiradasPorLinha.get(id);
        if (retirada != null) quantidadeDevolucao.setText(Integer.toString(retirada.pendente()));
    }

    private void registrarDevolucao() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) {
            JOptionPane.showMessageDialog(this, "Selecione uma retirada pendente.", "Nenhuma retirada selecionada", JOptionPane.WARNING_MESSAGE);
            return;
        }
        var id = ((Number) modelo.getValueAt(tabela.convertRowIndexToModel(linha), 0)).longValue();
        final int qtd;
        try {
            qtd = Integer.parseInt(quantidadeDevolucao.getText().trim());
            if (qtd <= 0) throw new NumberFormatException();
        } catch (NumberFormatException erro) {
            JOptionPane.showMessageDialog(this, "Informe uma quantidade inteira maior que zero.", "Dados inválidos", JOptionPane.WARNING_MESSAGE);
            return;
        }
        devolver.setEnabled(false);
        estado.setText("Registrando devolução...");
        new SwingWorker<RetiradaMaterial, Void>() {
            @Override protected RetiradaMaterial doInBackground() {
                return gestao.devolver(sessao, id, qtd, "TELA_SWING", "UI:D:" + UUID.randomUUID());
            }
            @Override protected void done() {
                try {
                    var atualizada = get();
                    estado.setText("Devolução registrada. Quantidade ainda pendente: " + atualizada.pendente() + ".");
                    atualizarPendencias();
                    JOptionPane.showMessageDialog(PainelRetiradas.this,
                            "Devolução registrada. Pendente: " + atualizada.pendente() + ".",
                            "Devolução concluída", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception erro) { estado.setText("Devolução não concluída."); mostrarErro(erro); }
                finally { devolver.setEnabled(true); }
            }
        }.execute();
    }

    private void mostrarErro(Exception erro) {
        Throwable causa = erro;
        while (causa.getCause() != null) causa = causa.getCause();
        String mensagem = causa instanceof FalhaIdentidade falha ? MensagensIdentidade.erro(falha)
                : causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                ? causa.getMessage() : "Não foi possível concluir a operação. Verifique o banco e tente novamente.";
        JOptionPane.showMessageDialog(this, mensagem, "Falha em retirada/devolução", JOptionPane.ERROR_MESSAGE);
    }

    private record ConsultaPendencias(List<RetiradaMaterial> retiradas,
                                      Map<Long, String> produtos, Map<Long, String> pessoas) {}
}
