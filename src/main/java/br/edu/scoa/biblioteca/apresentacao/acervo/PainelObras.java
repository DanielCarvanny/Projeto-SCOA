package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Obra;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelObras extends JPanel {
    private final JTextField codigo = new JTextField(10);
    private final JTextField titulo = new JTextField(20);
    private final JTextField anoPublicacao = new JTextField(6);
    private final JButton cadastrar = new JButton("Cadastrar");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "Codigo", "Titulo", "Ano"}, 0);
    private final ControladorObras controlador;
    private final DialogosObra dialogos;
    public PainelObras(ControladorObras controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Cadastro de obras");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Codigo", codigo, "codigo");
        campo(campos, "Titulo", titulo, "titulo");
        campo(campos, "Ano de publicacao", anoPublicacao, "anoPublicacao");
        cadastrar.setName("cadastrar"); atualizarLista.setName("atualizarLista");
        campos.add(cadastrar); campos.add(atualizarLista);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("obras");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        cadastrar.addActionListener(evento -> cadastrar());
        atualizarLista.addActionListener(evento -> listar());
        listar();
    }
    private void cadastrar() {
        String cod = codigo.getText();
        String nome = titulo.getText();
        String ano = anoPublicacao.getText();
        executar(() -> controlador.cadastrar(cod, nome, ano), "Obra cadastrada.");
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{codigo, titulo, anoPublicacao, cadastrar, atualizarLista}) {
            componente.setEnabled(valor);
        }
    }
    private void executar(Callable<Obra> operacao, String sucesso) {
        habilitar(false);
        estado.setText("Processando...");
        new SwingWorker<Obra, Void>() {
            protected Obra doInBackground() throws Exception { return operacao.call(); }
            protected void done() {
                try {
                    get();
                    codigo.setText(""); titulo.setText(""); anoPublicacao.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelObras.this, sucesso);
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
        List<Obra> obras = controlador.listar();
        tabela.setRowCount(0);
        for (Obra obra : obras) {
            tabela.addRow(new Object[]{obra.id(), obra.codigo(), obra.titulo(), obra.anoPublicacao()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorObras.mensagemErro(falha));
    }
}