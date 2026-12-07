package br.edu.scoa.administrativo.apresentacao;

import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.administrativo.aplicacao.GestaoAdministrativa;
import br.edu.scoa.administrativo.dominio.CentroCusto;
import br.edu.scoa.administrativo.dominio.Funcionario;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Consulta Swing de funcionários e centros de custo, restrita pelo caso de uso a coordenador ativo. */
public final class PainelConsultaAdministrativa extends JPanel {
    private final GestaoAdministrativa gestao;
    private final Sessao sessao;
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[]{"Vínculo", "Centro de custo", "Tipo de vínculo", "Situação"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JButton atualizar = new JButton("Atualizar consulta");
    private final JLabel estado = new JLabel("Pronto.");

    public PainelConsultaAdministrativa(GestaoAdministrativa gestao, Sessao sessao) {
        this.gestao = Objects.requireNonNull(gestao);
        this.sessao = Objects.requireNonNull(sessao);
        setLayout(new BorderLayout(8, 8));
        var titulo = new JLabel("Administrativo — funcionários e centros de custo");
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
        atualizar.setEnabled(false);
        estado.setText("Consultando...");
        new SwingWorker<Consulta, Void>() {
            @Override protected Consulta doInBackground() {
                var funcionarios = gestao.listarFuncionarios(sessao);
                var centros = gestao.listarCentrosCusto(sessao).stream().collect(
                        java.util.stream.Collectors.toMap(CentroCusto::id, CentroCusto::codigo));
                return new Consulta(funcionarios, centros);
            }

            @Override protected void done() {
                try {
                    modelo.setRowCount(0);
                    var consulta = get();
                    for (var funcionario : consulta.funcionarios()) modelo.addRow(new Object[]{funcionario.id(),
                            consulta.centros().getOrDefault(funcionario.centroCustoId(), "Centro " + funcionario.centroCustoId()), funcionario.tipoVinculo(),
                            funcionario.estaAtivo() ? "Ativo" : "Inativo"});
                    estado.setText(modelo.getRowCount() + " vínculo(s) funcional(is) consultado(s).");
                } catch (Exception erro) {
                    estado.setText("Consulta indisponível.");
                    JOptionPane.showMessageDialog(PainelConsultaAdministrativa.this,
                            mensagem(erro), "Falha na consulta", JOptionPane.ERROR_MESSAGE);
                } finally { atualizar.setEnabled(true); }
            }
        }.execute();
    }

    private record Consulta(List<Funcionario> funcionarios, Map<Long, String> centros) {}

    private static String mensagem(Exception erro) {
        Throwable causa = erro;
        while (causa.getCause() != null) causa = causa.getCause();
        return causa instanceof SecurityException ? "Acesso permitido somente a coordenador ativo."
                : causa instanceof IllegalArgumentException ? "Sessão inválida ou expirada. Entre novamente."
                : "Não foi possível consultar os vínculos funcionais. Verifique o banco e tente novamente.";
    }
}
