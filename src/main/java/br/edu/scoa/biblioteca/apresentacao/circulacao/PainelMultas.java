package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.apresentacao.acervo.DialogosObra;
import br.edu.scoa.biblioteca.dominio.circulacao.Multa;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelMultas extends JPanel {
    private final JTextField emprestimoId = new JTextField(8);
    private final JTextField valorDano = new JTextField(8);
    private final JButton gerarAtraso = new JButton("Gerar multa de atraso");
    private final JButton registrarDano = new JButton("Registrar dano");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "EmprestimoId", "PessoaId", "Valor", "Tipo", "Data"}, 0);
    private final ControladorMultas controlador;
    private final DialogosObra dialogos;
    public PainelMultas(ControladorMultas controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Multas");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Id do emprestimo", emprestimoId, "emprestimoId");
        campo(campos, "Valor do dano", valorDano, "valorDano");
        gerarAtraso.setName("gerarAtraso"); registrarDano.setName("registrarDano"); atualizarLista.setName("atualizarLista");
        campos.add(gerarAtraso); campos.add(registrarDano); campos.add(atualizarLista);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("multas");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        gerarAtraso.addActionListener(evento -> gerarAtraso());
        registrarDano.addActionListener(evento -> registrarDano());
        atualizarLista.addActionListener(evento -> listar());
        listar();
    }
    private void gerarAtraso() {
        String emp = emprestimoId.getText();
        executar(() -> controlador.gerarAtraso(emp), "Multa de atraso gerada.");
    }
    private void registrarDano() {
        String emp = emprestimoId.getText();
        String valor = valorDano.getText();
        executar(() -> controlador.registrarDano(emp, valor), "Multa de dano registrada.");
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{emprestimoId, valorDano, gerarAtraso, registrarDano, atualizarLista}) {
            componente.setEnabled(valor);
        }
    }
    private void executar(Callable<Multa> operacao, String sucesso) {
        habilitar(false);
        estado.setText("Processando...");
        new SwingWorker<Multa, Void>() {
            protected Multa doInBackground() throws Exception { return operacao.call(); }
            protected void done() {
                try {
                    get();
                    emprestimoId.setText(""); valorDano.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelMultas.this, sucesso);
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
        List<Multa> multas = controlador.listar();
        tabela.setRowCount(0);
        for (Multa multa : multas) {
            tabela.addRow(new Object[]{multa.id(), multa.emprestimoId(), multa.pessoaId(), multa.valor(), multa.tipo(), multa.data()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorMultas.mensagemErro(falha));
    }
}