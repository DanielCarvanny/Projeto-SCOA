package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.apresentacao.acervo.DialogosObra;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelRelatorios extends JPanel {
    private final JTextField pessoaId = new JTextField(8);
    private final JButton emAtraso = new JButton("Emprestimos em atraso");
    private final JButton multasPessoa = new JButton("Multas da pessoa");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabelaAtraso = new DefaultTableModel(new Object[]{"Id", "ExemplarId", "PessoaId", "Devolucao prevista"}, 0);
    private final DefaultTableModel tabelaMultas = new DefaultTableModel(new Object[]{"Id", "EmprestimoId", "PessoaId", "Valor", "Tipo", "Data"}, 0);
    private final ControladorRelatorios controlador;
    private final DialogosObra dialogos;
    public PainelRelatorios(ControladorRelatorios controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Relatorios");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        emAtraso.setName("emAtraso");
        campo(campos, "Id da pessoa", pessoaId, "pessoaId");
        multasPessoa.setName("multasPessoa");
        campos.add(emAtraso); campos.add(multasPessoa);
        JPanel tabelas = new JPanel(new GridLayout(2, 1, 8, 8));
        JTable gradeAtraso = new JTable(tabelaAtraso); gradeAtraso.setName("emAtrasoTabela");
        JTable gradeMultas = new JTable(tabelaMultas); gradeMultas.setName("multasTabela");
        tabelas.add(new JScrollPane(gradeAtraso));
        tabelas.add(new JScrollPane(gradeMultas));
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        centro.add(tabelas, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        emAtraso.addActionListener(evento -> listarAtraso());
        multasPessoa.addActionListener(evento -> listarMultas());
    }
    private void listarAtraso() {
        try {
            List<Emprestimo> atraso = controlador.emprestimosEmAtraso();
            tabelaAtraso.setRowCount(0);
            for (Emprestimo emprestimo : atraso) {
                tabelaAtraso.addRow(new Object[]{emprestimo.id(), emprestimo.exemplarId(), emprestimo.pessoaId(), emprestimo.dataDevolucao()});
            }
            estado.setText("Emprestimos em atraso: " + atraso.size());
        } catch (RuntimeException falha) {
            estado.setText("Operacao nao concluida.");
            dialogos.erro(this, ControladorRelatorios.mensagemErro(falha));
        }
    }
    private void listarMultas() {
        try {
            List<Multa> multas = controlador.multasPorPessoa(pessoaId.getText());
            tabelaMultas.setRowCount(0);
            for (Multa multa : multas) {
                tabelaMultas.addRow(new Object[]{multa.id(), multa.emprestimoId(), multa.pessoaId(), multa.valor(), multa.tipo(), multa.data()});
            }
            estado.setText("Multas da pessoa: " + multas.size());
        } catch (RuntimeException falha) {
            estado.setText("Operacao nao concluida.");
            dialogos.erro(this, ControladorRelatorios.mensagemErro(falha));
        }
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
}