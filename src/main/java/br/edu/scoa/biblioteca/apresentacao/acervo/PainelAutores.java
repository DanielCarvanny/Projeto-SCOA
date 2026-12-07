package br.edu.scoa.biblioteca.apresentacao.acervo;
import br.edu.scoa.biblioteca.dominio.acervo.Autor;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelAutores extends JPanel {
    private final JTextField nome = new JTextField(24);
    private final JButton cadastrar = new JButton("Cadastrar");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "Nome"}, 0);
    private final ControladorAutores controlador;
    private final DialogosObra dialogos;
    private final JTextField autorIdVinculo = new JTextField(6);
    private final JTextField obraIdVinculo = new JTextField(6);
    private final JButton vincular = new JButton("Vincular");
    private final JButton verAutoresObra = new JButton("Ver autores da obra");
    public PainelAutores(ControladorAutores controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Cadastro de autores");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Nome", nome, "nome");
        campo(campos, "Id do autor (vinculo)", autorIdVinculo, "autorIdVinculo");
        campo(campos, "Id da obra (vinculo)", obraIdVinculo, "obraIdVinculo");
        cadastrar.setName("cadastrar"); atualizarLista.setName("atualizarLista");
        vincular.setName("vincular"); verAutoresObra.setName("verAutoresObra");
        campos.add(cadastrar); campos.add(atualizarLista);
        campos.add(vincular); campos.add(verAutoresObra);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("autores");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        cadastrar.addActionListener(evento -> cadastrar());
        atualizarLista.addActionListener(evento -> listar());
        vincular.addActionListener(evento -> vincular());
        verAutoresObra.addActionListener(evento -> verAutoresObra());
        listar();
    }
    private void cadastrar() {
        String valor = nome.getText();
        executar(() -> controlador.cadastrar(valor), "Autor cadastrado.");
    }
        private void vincular() {
        try {
            controlador.vincular(autorIdVinculo.getText(), obraIdVinculo.getText());
            autorIdVinculo.setText(""); obraIdVinculo.setText("");
            estado.setText("Autor vinculado a obra.");
            dialogos.informar(this, "Autor vinculado a obra.");
            listar();
        } catch (RuntimeException falha) {
            estado.setText("Operacao nao concluida.");
            dialogos.erro(this, ControladorAutores.mensagemErro(falha));
        }
    }
    private void verAutoresObra() {
        try {
            List<Autor> autores = controlador.listarPorObra(obraIdVinculo.getText());
            tabela.setRowCount(0);
            for (Autor autor : autores) {
                tabela.addRow(new Object[]{autor.id(), autor.nome()});
            }
            estado.setText("Autores da obra listados.");
        } catch (RuntimeException falha) {
            estado.setText("Operacao nao concluida.");
            dialogos.erro(this, ControladorAutores.mensagemErro(falha));
        }
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nomeComp) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nomeComp);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{nome, cadastrar, atualizarLista}) {
            componente.setEnabled(valor);
        }
    }
    private void executar(Callable<Autor> operacao, String sucesso) {
        habilitar(false);
        estado.setText("Processando...");
        new SwingWorker<Autor, Void>() {
            protected Autor doInBackground() throws Exception { return operacao.call(); }
            protected void done() {
                try {
                    get();
                    nome.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelAutores.this, sucesso);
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
        List<Autor> autores = controlador.listar();
        tabela.setRowCount(0);
        for (Autor autor : autores) {
            tabela.addRow(new Object[]{autor.id(), autor.nome()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorAutores.mensagemErro(falha));
    }
}