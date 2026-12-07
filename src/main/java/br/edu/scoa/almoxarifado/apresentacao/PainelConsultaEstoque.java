package br.edu.scoa.almoxarifado.apresentacao;

import br.edu.scoa.almoxarifado.aplicacao.LinhaRelatorioSaldo;
import br.edu.scoa.almoxarifado.aplicacao.RelatoriosEstoque;
import br.edu.scoa.academico.aplicacao.identidade.Sessao;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Objects;

/** Consulta Swing de produtos e saldos; as regras de acesso ficam nos casos de uso. */
public final class PainelConsultaEstoque extends JPanel {
    private final RelatoriosEstoque relatorios;
    private final Sessao sessao;
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"ID", "Produto", "Tipo", "Saldo", "Mínimo", "Máximo", "Alerta", "Conciliação"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel estado = new JLabel("Pronto.");
    private final JButton atualizar = new JButton("Atualizar consulta");

    public PainelConsultaEstoque(RelatoriosEstoque relatorios, Sessao sessao) {
        this.relatorios = Objects.requireNonNull(relatorios);
        this.sessao = Objects.requireNonNull(sessao);
        setLayout(new BorderLayout(8, 8));
        var titulo = new JLabel("Almoxarifado — produtos e saldos");
        titulo.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));
        add(titulo, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(modelo)), BorderLayout.CENTER);
        var rodape = new JPanel(new BorderLayout());
        atualizar.addActionListener(evento -> atualizar());
        rodape.add(atualizar, BorderLayout.WEST);
        rodape.add(estado, BorderLayout.CENTER);
        rodape.setBorder(BorderFactory.createEmptyBorder(4, 10, 10, 10));
        add(rodape, BorderLayout.SOUTH);
        atualizar();
    }

    private void atualizar() {
        estado.setText("Consultando...");
        setControlesAtivos(false);
        new SwingWorker<List<LinhaRelatorioSaldo>, Void>() {
            @Override protected List<LinhaRelatorioSaldo> doInBackground() {
                // O caso de uso do relatório valida coordenador ativo antes de consultar o banco.
                // A dependência de catálogo permanece para os próximos filtros de produto.
                return relatorios.saldos(sessao).produtos();
            }

            @Override protected void done() {
                try {
                    var linhas = get();
                    modelo.setRowCount(0);
                    for (var linha : linhas) modelo.addRow(new Object[]{linha.produtoId(), linha.produto(),
                            linha.tipo(), linha.saldoPersistido(), linha.estoqueMinimo(), linha.estoqueMaximo(),
                            linha.alerta(), linha.reconciliado() ? "OK" : "Divergência: " + linha.divergencia()});
                    estado.setText(linhas.size() + " produto(s) consultado(s).");
                } catch (Exception erro) {
                    estado.setText("Consulta indisponível.");
                    JOptionPane.showMessageDialog(PainelConsultaEstoque.this,
                            mensagem(erro), "Falha na consulta", JOptionPane.ERROR_MESSAGE);
                } finally { setControlesAtivos(true); }
            }
        }.execute();
    }

    private void setControlesAtivos(boolean ativo) {
        atualizar.setEnabled(ativo);
    }

    private static String mensagem(Exception erro) {
        Throwable causa = erro;
        while (causa.getCause() != null) causa = causa.getCause();
        return causa instanceof SecurityException ? "Acesso permitido somente a coordenador ativo."
                : causa instanceof IllegalArgumentException ? "Sessão inválida ou expirada. Entre novamente."
                : "Não foi possível consultar produtos e saldos. Verifique o banco e tente novamente.";
    }
}
