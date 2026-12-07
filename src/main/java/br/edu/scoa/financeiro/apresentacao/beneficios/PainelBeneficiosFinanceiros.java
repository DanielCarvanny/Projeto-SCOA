package br.edu.scoa.financeiro.apresentacao.beneficios;

import br.edu.scoa.financeiro.dominio.Beneficio;
import br.edu.scoa.financeiro.dominio.FalhaFinanceiro;
import br.edu.scoa.financeiro.dominio.TipoBeneficio;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.DefaultListCellRenderer;

public final class PainelBeneficiosFinanceiros extends JPanel {
    private final ControladorBeneficiosFinanceiros controlador;
    private final JTextField contratoId = new JTextField(16);
    private final JComboBox<TipoBeneficio> tipo = new JComboBox<>(TipoBeneficio.values());
    private final JTextField descricao = new JTextField(16);
    private final JTextField percentual = new JTextField(16);
    private final JTextField inicio = new JTextField(16);
    private final JTextField fim = new JTextField(16);
    private final JTextField categoria = new JTextField(16);
    private final JTextField fonte = new JTextField(16);
    private final JTextField taxaJuros = new JTextField(16);
    private final JTextField programa = new JTextField(16);
    private final JTextField agente = new JTextField(16);
    private final JCheckBox adimplente = new JCheckBox("Adimplente");
    private final JButton registrar = new JButton("Registrar benefício");
    private final JLabel estado = new JLabel("Informe o benefício e sua vigência.");
    private String operacaoId = UUID.randomUUID().toString();
    private final JButton consultar = new JButton("Consultar beneficios do contrato");
    private final JTextArea lista = new JTextArea(8, 40);

    public PainelBeneficiosFinanceiros(ControladorBeneficiosFinanceiros controlador) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var campos = new JPanel(new GridLayout(0, 2, 8, 8));
        campo(campos, "Contrato", contratoId, "contratoBeneficio");
        tipo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice,
                    boolean selecionado, boolean foco) {
                var rotulo = (JLabel) super.getListCellRendererComponent(lista, valor, indice,
                        selecionado, foco);
                if (valor instanceof TipoBeneficio beneficio) rotulo.setText(nomeTipo(beneficio));
                return rotulo;
            }
        });
        campo(campos, "Tipo", tipo, "tipoBeneficio");
        campo(campos, "Descrição", descricao, "descricaoBeneficio");
        campo(campos, "Percentual (0 a 100)", percentual, "percentualBeneficio");
        campo(campos, "Início (AAAA-MM-DD)", inicio, "inicioBeneficio");
        campo(campos, "Fim (AAAA-MM-DD)", fim, "fimBeneficio");
        campo(campos, "Categoria", categoria, "categoriaBeneficio");
        campo(campos, "Fonte", fonte, "fonteBeneficio");
        campo(campos, "Taxa de juros", taxaJuros, "taxaJurosBeneficio");
        campo(campos, "Programa", programa, "programaBeneficio");
        campo(campos, "Agente", agente, "agenteBeneficio");
        campos.add(new JLabel("Situação"));
        adimplente.setName("adimplenteBeneficio");
        campos.add(adimplente);
        var corpo = new JPanel(new BorderLayout(8, 8));
        corpo.add(campos, BorderLayout.NORTH);
        lista.setName("listaBeneficios");
        lista.setEditable(false);
        corpo.add(new JScrollPane(lista), BorderLayout.CENTER);
        add(corpo, BorderLayout.CENTER);

        var rodape = new JPanel(new BorderLayout(8, 8));
        registrar.setName("registrarBeneficio");
        consultar.setName("consultarBeneficios");
        estado.setName("estadoBeneficio");
        var botoes = new JPanel(new GridLayout(1, 2, 8, 8));
        botoes.add(registrar);
        botoes.add(consultar);
        rodape.add(botoes, BorderLayout.WEST);
        rodape.add(estado, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
        registrar.addActionListener(evento -> registrar());
        consultar.addActionListener(evento -> consultar());
    }

    private void campo(JPanel painel, String titulo, JTextField campo, String nome) {
        campo.setName(nome);
        painel.add(new JLabel(titulo));
        painel.add(campo);
    }

    private void campo(JPanel painel, String titulo, JComboBox<TipoBeneficio> campo, String nome) {
        campo.setName(nome);
        painel.add(new JLabel(titulo));
        painel.add(campo);
    }

    private void registrar() {
        registrar.setEnabled(false);
        estado.setText("Registrando benefício...");
        var contratoTexto = contratoId.getText();
        var tipoSelecionado = (TipoBeneficio) tipo.getSelectedItem();
        var descricaoTexto = descricao.getText();
        var percentualTexto = percentual.getText();
        var inicioTexto = inicio.getText();
        var fimTexto = fim.getText();
        var categoriaTexto = categoria.getText();
        var fonteTexto = fonte.getText();
        var taxaTexto = taxaJuros.getText();
        var programaTexto = programa.getText();
        var agenteTexto = agente.getText();
        var estaAdimplente = adimplente.isSelected();
        new SwingWorker<Beneficio, Void>() {
            @Override
            protected Beneficio doInBackground() {
                return controlador.registrar(operacaoId, contratoTexto, tipoSelecionado, descricaoTexto,
                        percentualTexto, inicioTexto, fimTexto, categoriaTexto, fonteTexto, taxaTexto,
                        programaTexto, agenteTexto, estaAdimplente);
            }

            @Override
            protected void done() {
                try {
                    var salvo = get();
                    estado.setText("Benefício " + salvo.id() + " registrado.");
                    operacaoId = UUID.randomUUID().toString();
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Operação interrompida. Tente novamente.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagem(erro.getCause()));
                } finally {
                    registrar.setEnabled(true);
                }
            }
        }.execute();
    }

    private void consultar() {
        consultar.setEnabled(false);
        estado.setText("Consultando benefícios...");
        var contratoTexto = contratoId.getText();
        new SwingWorker<List<Beneficio>, Void>() {
            @Override
            protected List<Beneficio> doInBackground() {
                return controlador.consultar(contratoTexto);
            }

            @Override
            protected void done() {
                try {
                    mostrar(get());
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    estado.setText("Consulta interrompida. Tente novamente.");
                } catch (ExecutionException erro) {
                    estado.setText(mensagemConsulta(erro.getCause()));
                } finally {
                    consultar.setEnabled(true);
                }
            }
        }.execute();
    }

    private void mostrar(List<Beneficio> beneficios) {
        if (beneficios.isEmpty()) {
            lista.setText("Nenhum benefício cadastrado para este contrato.");
            estado.setText("Consulta concluída.");
            return;
        }
        var texto = new StringBuilder();
        for (var beneficio : beneficios) {
            if (texto.length() > 0) texto.append("\n\n");
            texto.append(nomeTipo(beneficio.tipo())).append(" | ").append(beneficio.descricao())
                    .append(" | ").append(beneficio.percentual()).append("% | ")
                    .append(beneficio.inicio()).append(" a ").append(beneficio.fim());
            if (beneficio.programa() != null) texto.append(" | Programa: ").append(beneficio.programa());
            if (beneficio.fonte() != null) texto.append(" | Fonte: ").append(beneficio.fonte());
            if (beneficio.agente() != null) texto.append(" | Agente: ").append(beneficio.agente());
            if (beneficio.categoria() != null) texto.append(" | Categoria: ").append(beneficio.categoria());
            if (beneficio.taxaJuros() != null) texto.append(" | Juros: ").append(beneficio.taxaJuros()).append("%");
            texto.append(" | Adimplente: ").append(beneficio.adimplente() ? "Sim" : "Não");
        }
        lista.setText(texto.toString());
        estado.setText(beneficios.size() + " benefício(s) encontrado(s).");
    }

    private String mensagemConsulta(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case NAO_AUTORIZADO -> "Sem permissão para consultar os benefícios deste contrato.";
                case NAO_ENCONTRADO -> "Contrato financeiro não encontrado.";
                case DADOS_INVALIDOS -> "Informe um contrato válido.";
                case INDISPONIVEL -> "Serviço indisponível. Tente novamente.";
                default -> "Não foi possível consultar os benefícios.";
            };
        }
        return "Não foi possível consultar os benefícios.";
    }

    private String mensagem(Throwable erro) {
        if (erro instanceof FalhaFinanceiro falha) {
            return switch (falha.codigo()) {
                case NAO_AUTORIZADO -> "Você não tem permissão para registrar benefícios neste contrato.";
                case NAO_ENCONTRADO -> "Contrato financeiro não encontrado.";
                case DADOS_INVALIDOS -> "Confira os campos e a vigência informados.";
                case CONFLITO -> "Esta operação já foi registrada com outros dados.";
                case INDISPONIVEL -> "Serviço indisponível. Tente novamente.";
                case OPERACAO_REPETIDA -> "Esta operação já foi processada.";
            };
        }
        return "Não foi possível registrar o benefício.";
    }

    private String nomeTipo(TipoBeneficio tipo) {
        return switch (tipo) {
            case BOLSA_PROUNI -> "Bolsa ProUni";
            case BOLSA_INSTITUCIONAL -> "Bolsa institucional";
            case FINANCIAMENTO_PUBLICO -> "Financiamento público";
            case FINANCIAMENTO_PRIVADO -> "Financiamento privado";
        };
    }
}
