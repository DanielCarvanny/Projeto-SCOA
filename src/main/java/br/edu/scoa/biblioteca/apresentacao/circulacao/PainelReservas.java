package br.edu.scoa.biblioteca.apresentacao.circulacao;
import br.edu.scoa.biblioteca.apresentacao.acervo.DialogosObra;
import br.edu.scoa.biblioteca.dominio.circulacao.Reserva;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
public final class PainelReservas extends JPanel {
    private final JTextField obraId = new JTextField(8);
    private final JTextField pessoaId = new JTextField(8);
    private final JButton reservar = new JButton("Reservar");
    private final JButton atualizarLista = new JButton("Atualizar lista");
    private final JLabel estado = new JLabel("Pronto.");
    private final DefaultTableModel tabela = new DefaultTableModel(new Object[]{"Id", "ObraId", "PessoaId", "Data", "Status"}, 0);
    private final ControladorReservas controlador;
    private final DialogosObra dialogos;
    public PainelReservas(ControladorReservas controlador, DialogosObra dialogos) {
        this.controlador = controlador;
        this.dialogos = dialogos;
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Reservas");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JPanel campos = new JPanel(new GridLayout(0, 2, 12, 12));
        campo(campos, "Id da obra", obraId, "obraId");
        campo(campos, "Id da pessoa", pessoaId, "pessoaId");
        reservar.setName("reservar"); atualizarLista.setName("atualizarLista");
        campos.add(reservar); campos.add(atualizarLista);
        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(campos, BorderLayout.NORTH);
        JTable grade = new JTable(tabela); grade.setName("reservas");
        centro.add(new JScrollPane(grade), BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        estado.setName("estado");
        add(estado, BorderLayout.SOUTH);
        reservar.addActionListener(evento -> reservar());
        atualizarLista.addActionListener(evento -> listar());
        listar();
    }
    private void reservar() {
        String obra = obraId.getText();
        String pessoa = pessoaId.getText();
        executar(() -> controlador.registrar(obra, pessoa), "Reserva registrada.");
    }
    private void campo(JPanel painel, String texto, JComponent componente, String nome) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setLabelFor(componente); componente.setName(nome);
        painel.add(rotulo); painel.add(componente);
    }
    private void habilitar(boolean valor) {
        for (JComponent componente : new JComponent[]{obraId, pessoaId, reservar, atualizarLista}) {
            componente.setEnabled(valor);
        }
    }
    private void executar(Callable<Reserva> operacao, String sucesso) {
        habilitar(false);
        estado.setText("Processando...");
        new SwingWorker<Reserva, Void>() {
            protected Reserva doInBackground() throws Exception { return operacao.call(); }
            protected void done() {
                try {
                    get();
                    obraId.setText(""); pessoaId.setText("");
                    estado.setText(sucesso);
                    dialogos.informar(PainelReservas.this, sucesso);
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
        List<Reserva> reservas = controlador.listar();
        tabela.setRowCount(0);
        for (Reserva reserva : reservas) {
            tabela.addRow(new Object[]{reserva.id(), reserva.obraId(), reserva.pessoaId(), reserva.dataReserva(), reserva.status()});
        }
    }
    private void mostrarErro(Throwable falha) {
        estado.setText("Operacao nao concluida.");
        dialogos.erro(this, ControladorReservas.mensagemErro(falha));
    }
}