package br.edu.scoa.financeiro.apresentacao.cobrancas;

import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarCobrancas;
import br.edu.scoa.financeiro.aplicacao.cobrancas.ConsultarPagamentos;
import br.edu.scoa.financeiro.dominio.Cobranca;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.FormaPagamento;
import br.edu.scoa.financeiro.dominio.OrigemCobranca;
import br.edu.scoa.financeiro.dominio.Pagamento;
import br.edu.scoa.financeiro.dominio.SituacaoCobranca;
import java.awt.BorderLayout;
import java.awt.Font;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

public final class PainelCobrancas extends JPanel {
    private final long usuarioId;
    private final long pessoaId;
    private final ConsultarCobrancas consultar;
    private final ConsultarPagamentos consultarPagamentos;
    private final JButton atualizar = new JButton("Atualizar cobranças");
    private final JButton verPagamentos = new JButton("Ver pagamentos");
    private final JLabel estado = new JLabel("Selecione atualizar para consultar suas cobranças.");
    private final DefaultTableModel dados = new DefaultTableModel(
            new Object[]{"Cobrança", "Origem", "Competência", "Vencimento", "Valor", "Saldo", "Situação"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(dados);

    public PainelCobrancas(ConsultarCobrancas consultar, ConsultarPagamentos consultarPagamentos,
            long usuarioId, long pessoaId) {
        this.consultar = java.util.Objects.requireNonNull(consultar);
        this.consultarPagamentos = java.util.Objects.requireNonNull(consultarPagamentos);
        this.usuarioId = usuarioId;
        this.pessoaId = pessoaId;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var titulo = new JLabel("Minhas cobranças");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        tabela.setName("cobrancas");
        tabela.setFillsViewportHeight(true);
        add(new JScrollPane(tabela), BorderLayout.CENTER);
        tabela.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                verPagamentos.setEnabled(tabela.getSelectedRow() >= 0);
            }
        });

        var rodape = new JPanel(new BorderLayout(8, 8));
        atualizar.setName("atualizarCobrancas");
        rodape.add(atualizar, BorderLayout.WEST);
        verPagamentos.setName("verPagamentosCobranca");
        verPagamentos.setEnabled(false);
        rodape.add(verPagamentos, BorderLayout.CENTER);
        estado.setName("estadoCobrancas");
        rodape.add(estado, BorderLayout.EAST);
        add(rodape, BorderLayout.SOUTH);

        atualizar.addActionListener(evento -> carregar());
        verPagamentos.addActionListener(evento -> carregarPagamentos());
    }

    private void carregar() {
        atualizar.setEnabled(false);
        estado.setText("Consultando cobranças...");
        new SwingWorker<List<Cobranca>, Void>() {
            @Override
            protected List<Cobranca> doInBackground() {
                return consultar.executar(usuarioId, pessoaId);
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
                    atualizar.setEnabled(true);
                }
            }
        }.execute();
    }

    private void mostrar(List<Cobranca> cobrancas) {
        dados.setRowCount(0);
        verPagamentos.setEnabled(false);
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        for (var cobranca : cobrancas) {
            dados.addRow(new Object[]{cobranca.id(), origem(cobranca.origem()), cobranca.competencia(), cobranca.vencimento(),
                    formato.format(cobranca.valorLiquido()), formato.format(cobranca.saldo()), situacao(cobranca.situacao())});
        }
        estado.setText(cobrancas.isEmpty() ? "Nenhuma cobrança encontrada." : cobrancas.size() + " cobrança(s) encontrada(s).");
    }

    private void carregarPagamentos() {
        int linha = tabela.getSelectedRow();
        if (linha < 0) return;
        int linhaModelo = tabela.convertRowIndexToModel(linha);
        long cobrancaId = ((Number) dados.getValueAt(linhaModelo, 0)).longValue();
        verPagamentos.setEnabled(false);
        estado.setText("Consultando pagamentos...");
        new SwingWorker<List<Pagamento>, Void>() {
            @Override
            protected List<Pagamento> doInBackground() {
                return consultarPagamentos.executar(usuarioId, cobrancaId);
            }

            @Override
            protected void done() {
                try {
                    mostrarPagamentos(cobrancaId, get());
                    estado.setText("Consulta de pagamentos concluída.");
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Consulta interrompida. Tente novamente.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    verPagamentos.setEnabled(tabela.getSelectedRow() >= 0);
                }
            }
        }.execute();
    }

    private void mostrarPagamentos(long cobrancaId, List<Pagamento> pagamentos) {
        var historico = new DefaultTableModel(new Object[]{"Data", "Valor", "Forma", "Comprovante"}, 0) {
            @Override
            public boolean isCellEditable(int linha, int coluna) {
                return false;
            }
        };
        var formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        for (var pagamento : pagamentos) {
            historico.addRow(new Object[]{pagamento.data(), formato.format(pagamento.valor()),
                    nomeForma(pagamento.forma()), pagamento.comprovante()});
        }
        var conteudo = pagamentos.isEmpty() ? new JLabel("Nenhum pagamento registrado.")
                : new JScrollPane(new JTable(historico));
        JOptionPane.showMessageDialog(this, conteudo, "Pagamentos da cobrança " + cobrancaId,
                JOptionPane.INFORMATION_MESSAGE);
    }

    private String nomeForma(FormaPagamento forma) {
        return switch (forma) {
            case BOLETO -> "Boleto";
            case PIX -> "Pix";
            case CARTAO -> "Cartão";
            case DINHEIRO -> "Dinheiro";
        };
    }

    private String origem(OrigemCobranca origem) {
        return switch (origem) {
            case MENSALIDADE -> "Mensalidade";
            case MULTA_BIBLIOTECA -> "Multa da biblioteca";
        };
    }

    private String situacao(SituacaoCobranca situacao) {
        return switch (situacao) {
            case ABERTA -> "Em aberto";
            case PARCIALMENTE_PAGA -> "Parcialmente paga";
            case QUITADA -> "Quitada";
            case VENCIDA -> "Vencida";
            case CANCELADA -> "Cancelada";
        };
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case NAO_AUTORIZADO -> "Você não tem permissão para consultar estas cobranças.";
                case NAO_ENCONTRADO -> "Cobrança não encontrada.";
                case INDISPONIVEL -> "Consulta indisponível. Tente novamente.";
                default -> "Não foi possível consultar as cobranças.";
            };
        }
        return "Não foi possível consultar as cobranças.";
    }
}
