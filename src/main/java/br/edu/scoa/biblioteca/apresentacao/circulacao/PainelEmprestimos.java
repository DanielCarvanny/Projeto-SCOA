package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.apresentacao.acervo.DialogosObra;
import br.edu.scoa.biblioteca.dominio.circulacao.Emprestimo;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelEmprestimos extends JPanel {
    private final JTextField exemplarId = new JTextField(8);
    private final JTextField pessoaId = new JTextField(8);
    private final JTextField diasPrazo = new JTextField(6);
    private final JTextField idDevolucao = new JTextField(8);
    private final JTextField idRenovacao = new JTextField(8);
    private final JButton realizar = new JButton("Emprestar");
    private final JButton devolver = new JButton("Devolver");
    private final JButton renovar = new JButton("Renovar");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "ExemplarId", "PessoaId", "Emprestimo", "Devolucao prevista", "Devolucao real"}, 0);
    private final ControladorEmprestimos controlador;
    private final DialogosObra dialogos;
    public PainelEmprestimos(ControladorEmprestimos controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Emprestimos");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Id do exemplar", exemplarId, "exemplarId");
        campo(campos, "Id da pessoa", pessoaId, "pessoaId");
        campo(campos, "Prazo (dias)", diasPrazo, "diasPrazo");
        campo(campos, "Id do emprestimo (devolver)", idDevolucao, "idDevolucao");
        campo(campos, "Id do emprestimo (renovar)", idRenovacao, "idRenovacao");
        realizar.setName("realizar"); atualizarLista.setName("atualizarLista"); devolver.setName("devolver"); renovar.setName("renovar");
        campos.add(realizar); campos.add(atualizarLista); campos.add(devolver); campos.add(renovar);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("emprestimos");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        realizar.addActionListener(evento -> realizar());
        devolver.addActionListener(evento -> devolver());
        renovar.addActionListener(evento -> renovar());
        atualizarLista.addActionListener(evento -> listar());
        listar();
    }
    private void realizar() {
        String exemplar = exemplarId.getText();
        String pessoa = pessoaId.getText();
        String prazo = diasPrazo.getText();
        executar(() -> controlador.realizar(exemplar, pessoa, prazo), "Emprestimo realizado.");
    }
    private void devolver() {
        String id = idDevolucao.getText();
        executar(() -> controlador.devolver(id), "Emprestimo devolvido.");
    }
    private void renovar() {
        String id = idRenovacao.getText();
        executar(() -> controlador.renovar(id), "Emprestimo renovado.");
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{exemplarId, pessoaId, diasPrazo, idDevolucao, idRenovacao, realizar, devolver, renovar, atualizarLista}) {
            componente.setEnabled(valor);
        }
    }
    private <T> void executar(Callable<T> operacao, String sucesso) {
        habilitar(false);
        estado.setText("Processando...");
        new SwingWorker<T, Void>() {
            protected T doInBackground() throws Exception { return operacao.call(); }
            protected void done() {
                try {
                    get();
                    exemplarId.setText(""); pessoaId.setText(""); diasPrazo.setText(""); idDevolucao.setText(""); idRenovacao.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelEmprestimos.this, sucesso);
                    listar();
                } catch (InterruptedException falha) {
                    Thread.currentThread().interrupt();
                    mostrarErro(falha);
                } catch (ExecutionException falha) {
                    mostrarErro(falha.getCause());
                } finally { habilitar(true); }
            }
        }.execute();
    }
    private void listar() {
        List<Emprestimo> emprestimos = controlador.listar();
        tabela.setRowCount(0);
        for (Emprestimo emprestimo : emprestimos) {
            tabela.addRow(new Object[]{emprestimo.id(), emprestimo.exemplarId(), emprestimo.pessoaId(), emprestimo.dataEmprestimo(), emprestimo.dataDevolucao(), emprestimo.dataDevolucaoReal()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorEmprestimos.mensagemErro(falha));
    }
}