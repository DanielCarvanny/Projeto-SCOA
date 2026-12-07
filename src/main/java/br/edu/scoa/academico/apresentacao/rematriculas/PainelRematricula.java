package br.edu.scoa.academico.apresentacao.rematriculas;

import br.edu.scoa.academico.aplicacao.identidade.Sessao;
import br.edu.scoa.academico.aplicacao.rematriculas.AvaliarImpedimentosRematricula.ResultadoOrigem;
import br.edu.scoa.academico.aplicacao.rematriculas.GestaoRematricula;

import javax.swing.*;
import java.awt.BorderLayout;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

public final class PainelRematricula extends JPanel {
    private final JTextField matricula = new JTextField(10);
    private final JTextField periodo = new JTextField(10);
    private final JButton consultar = new JButton("Consultar impedimentos");
    private final JButton confirmar = new JButton("Confirmar rematrícula");
    private final JTextArea saida = new JTextArea(8, 35);

    public PainelRematricula(GestaoRematricula gestao, Sessao sessao) {
        super(new BorderLayout(8, 8));
        var campos = new JPanel();
        campos.add(new JLabel("ID da matrícula"));
        campos.add(matricula);
        campos.add(new JLabel("ID do período"));
        campos.add(periodo);
        campos.add(consultar);
        campos.add(confirmar);
        saida.setEditable(false);
        saida.setLineWrap(true);
        saida.setWrapStyleWord(true);
        add(campos, BorderLayout.NORTH);
        add(new JScrollPane(saida), BorderLayout.CENTER);
        consultar.addActionListener(e -> {
            var entrada = matricula.getText();
            executar(() -> {
                var resultado = gestao.consultarImpedimentos(sessao, lerId(entrada));
                return descrever(resultado.financeiro()) + "\n" + descrever(resultado.biblioteca());
            });
        });
        confirmar.addActionListener(e -> {
            var entradaMatricula = matricula.getText();
            var entradaPeriodo = periodo.getText();
            executar(() -> {
                var resultado = gestao.confirmar(sessao, lerId(entradaMatricula), lerId(entradaPeriodo), UUID.randomUUID());
                return "Rematrícula registrada. Protocolo: " + resultado.operacao();
            });
        });
    }

    private static long lerId(String entrada) {
        long id = Long.parseLong(entrada.strip());
        if (id <= 0) throw new IllegalArgumentException();
        return id;
    }

    private static String descrever(ResultadoOrigem origem) {
        var texto = new StringBuilder(origem.origem().name()).append(": ");
        if (!origem.disponivel()) return texto.append("consulta indisponível").toString();
        if (origem.impedimentos().isEmpty()) return texto.append("sem impedimentos registrados").toString();
        for (var item : origem.impedimentos()) {
            texto.append("\n").append(item.origemId()).append(" · ").append(item.situacao())
                    .append(" · ").append(item.motivo());
        }
        return texto.toString();
    }

    private void executar(Callable<String> trabalho) {
        consultar.setEnabled(false);
        confirmar.setEnabled(false);
        saida.setText("Consultando…");
        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() throws Exception {
                return trabalho.call();
            }

            @Override protected void done() {
                try {
                    saida.setText(get());
                } catch (InterruptedException erro) {
                    Thread.currentThread().interrupt();
                    saida.setText("Operação interrompida.");
                } catch (ExecutionException erro) {
                    saida.setText(mensagem(erro.getCause()));
                } finally {
                    consultar.setEnabled(true);
                    confirmar.setEnabled(true);
                }
            }
        }.execute();
    }

    private static String mensagem(Throwable erro) {
        if (erro instanceof IllegalArgumentException) return "Informe identificadores válidos.";
        if (!(erro instanceof GestaoRematricula.Falha falha)) return "Não foi possível concluir a operação.";
        return switch (falha.codigo()) {
            case NAO_AUTORIZADO -> "Operação reservada à coordenação.";
            case ENTRADA_INVALIDA -> "Informe identificadores válidos.";
            case MATRICULA_INAPTA -> "A matrícula e o aluno precisam estar ativos.";
            case JANELA_FECHADA -> "O período está fora da janela de matrícula.";
            case IMPEDIMENTO_ATIVO -> "Há impedimentos ativos. Consulte suas origens.";
            case INTEGRACAO_INDISPONIVEL -> "Uma fonte de impedimentos está indisponível. A rematrícula foi bloqueada.";
            case OPERACAO_REUTILIZADA -> "O protocolo já pertence a outra operação.";
        };
    }
}