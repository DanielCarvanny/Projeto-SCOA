package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.apresentacao.acervo.DialogosObra;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelAvisos extends JPanel {
    private final JTextField idAviso = new JTextField(8);
    private final JTextField resultado = new JTextField(12);
    private final JButton gerarAvisos = new JButton("Gerar avisos");
    private final JButton registrarResultado = new JButton("Registrar resultado");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "EmprestimoId", "PessoaId", "Vencimento", "Data aviso", "Resultado"}, 0);
    private final ControladorAvisos controlador;
    private final DialogosObra dialogos;
    public PainelAvisos(ControladorAvisos controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Avisos");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Id do aviso", idAviso, "idAviso");
        campo(campos, "Resultado", resultado, "resultado");
        gerarAvisos.setName("gerarAvisos"); registrarResultado.setName("registrarResultado"); atualizarLista.setName("atualizarLista");
        campos.add(gerarAvisos); campos.add(registrarResultado); campos.add(atualizarLista);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("avisos");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        gerarAvisos.addActionListener(evento -> gerarAvisos());
        registrarResultado.addActionListener(evento -> registrarResultado());
        atualizarLista.addActionListener(evento -> listar());
        listar();
    }
    private void gerarAvisos() {
        executar(() -> controlador.gerarAvisos(), "Avisos gerados.");
    }
    private void registrarResultado() {
        String id = idAviso.getText();
        String res = resultado.getText();
        executar(() -> controlador.registrarResultado(id, res), "Resultado registrado.");
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{idAviso, resultado, gerarAvisos, registrarResultado, atualizarLista}) {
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
                    idAviso.setText(""); resultado.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelAvisos.this, sucesso);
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
        List<Aviso> avisos = controlador.listar();
        tabela.setRowCount(0);
        for (Aviso aviso : avisos) {
            tabela.addRow(new Object[]{aviso.id(), aviso.emprestimoId(), aviso.pessoaId(), aviso.dataVencimento(), aviso.dataAviso(), aviso.resultado()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorAvisos.mensagemErro(falha));
    }
}