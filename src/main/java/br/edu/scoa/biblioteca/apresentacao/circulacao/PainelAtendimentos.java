package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.apresentacao.acervo.DialogosObra;
import br.edu.scoa.biblioteca.dominio.circulacao.Atendimento;
import br.edu.scoa.biblioteca.dominio.circulacao.Pendencia;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelAtendimentos extends JPanel {
    private final JTextField emprestimoId = new JTextField(8);
    private final JTextField atendenteId = new JTextField(8);
    private final JTextField pessoaId = new JTextField(8);
    private final JButton registrarAtendente = new JButton("Registrar atendente");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JButton consultarPendencia = new JButton("Consultar pendencia");
    private final JLabel estado = new JLabel("Pronto.");
    private final JLabel resultadoPendencia = new JLabel(" ");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "EmprestimoId", "AtendenteId", "Data"}, 0);
    private final ControladorAtendimentos controlador;
    private final DialogosObra dialogos;
    public PainelAtendimentos(ControladorAtendimentos controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Atendimentos");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Id do emprestimo", emprestimoId, "emprestimoId");
        campo(campos, "Id do atendente", atendenteId, "atendenteId");
        campo(campos, "Id da pessoa (pendencia)", pessoaId, "pessoaId");
        registrarAtendente.setName("registrarAtendente"); atualizarLista.setName("atualizarLista"); consultarPendencia.setName("consultarPendencia");
        campos.add(registrarAtendente); campos.add(atualizarLista); campos.add(consultarPendencia);
        resultadoPendencia.setName("resultadoPendencia");
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        JPanel topo = new JPanel(new BorderLayout(4, 4));
        topo.add(campos, BorderLayout.NORTH);
        topo.add(resultadoPendencia, BorderLayout.SOUTH);
        centro.add(topo, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("atendimentos");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        registrarAtendente.addActionListener(evento -> registrarAtendente());
        atualizarLista.addActionListener(evento -> listar());
        consultarPendencia.addActionListener(evento -> consultarPendencia());
        listar();
    }
    private void registrarAtendente() {
        String emprestimo = emprestimoId.getText();
        String atendente = atendenteId.getText();
        executar(() -> controlador.registrar(emprestimo, atendente), "Atendente registrado.");
    }
    private void consultarPendencia() {
        try {
            Pendencia p = controlador.consultarPendencia(pessoaId.getText());
            resultadoPendencia.setText("Pessoa " + p.pessoaId() + ": " + p.emprestimosEmAtraso() + " em atraso, multas R$ " + p.totalMultas() + (p.temPendencia() ? " (TEM PENDENCIA)" : " (sem pendencia)"));
            estado.setText("Pendencia consultada.");
        } catch (RuntimeException falha) {
            estado.setText("Operacao nao concluida.");
            dialogos.erro(this, ControladorAtendimentos.mensagemErro(falha));
        }
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{emprestimoId, atendenteId, pessoaId, registrarAtendente, atualizarLista, consultarPendencia}) {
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
                    emprestimoId.setText(""); atendenteId.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelAtendimentos.this, sucesso);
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
        List<Atendimento> atendimentos = controlador.listar();
        tabela.setRowCount(0);
        for (Atendimento atendimento : atendimentos) {
            tabela.addRow(new Object[]{atendimento.id(), atendimento.emprestimoId(), atendimento.atendenteId(), atendimento.data()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorAtendimentos.mensagemErro(falha));
    }
}
