package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Exemplar;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelExemplares extends JPanel {
    private final JTextField numeroTombo = new JTextField(14);
    private final JTextField obraId = new JTextField(8);
    private final JButton cadastrar = new JButton("Cadastrar");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "Tombo", "Disponivel", "ObraId"}, 0);
    private final ControladorExemplares controlador;
    private final DialogosObra dialogos;
    public PainelExemplares(ControladorExemplares controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Cadastro de exemplares");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Numero de tombo", numeroTombo, "numeroTombo");
        campo(campos, "Id da obra", obraId, "obraId");
        cadastrar.setName("cadastrar"); atualizarLista.setName("atualizarLista");
        campos.add(cadastrar); campos.add(atualizarLista);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("exemplares");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        cadastrar.addActionListener(evento -> cadastrar());
        atualizarLista.addActionListener(evento -> listar());
        listar();
    }
    private void cadastrar() {
        String tombo = numeroTombo.getText();
        String obra = obraId.getText();
        executar(() -> controlador.cadastrar(tombo, obra), "Exemplar cadastrado.");
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{numeroTombo, obraId, cadastrar, atualizarLista}) {
            componente.setEnabled(valor);
        }
    }
    private void executar(Callable<Exemplar> operacao, String sucesso) {
        habilitar(false);
        estado.setText("Processando...");
        new SwingWorker<Exemplar, Void>() {
            protected Exemplar doInBackground() throws Exception { return operacao.call(); }
            protected void done() {
                try {
                    get();
                    numeroTombo.setText(""); obraId.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelExemplares.this, sucesso);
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
        List<Exemplar> exemplares = controlador.listar();
        tabela.setRowCount(0);
        for (Exemplar exemplar : exemplares) {
            tabela.addRow(new Object[]{exemplar.id(), exemplar.numeroTombo(), exemplar.disponivel(), exemplar.obraId()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorExemplares.mensagemErro(falha));
    }
}