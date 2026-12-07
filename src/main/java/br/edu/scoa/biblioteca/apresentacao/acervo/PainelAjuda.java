package br.edu.scoa.biblioteca.apresentacao.acervo;
import java.awt.*;
import javax.swing.*;
public final class PainelAjuda extends JPanel {
    public PainelAjuda() {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel tituloTela = new JLabel("SCOA - Ajuda");
        tituloTela.setFont(tituloTela.getFont().deriveFont(Font.BOLD, 22f));
        add(tituloTela, BorderLayout.NORTH);
        JTextArea instrucoes = new JTextArea();
        instrucoes.setName("instrucoes");
        instrucoes.setEditable(false);
        instrucoes.setLineWrap(true);
        instrucoes.setWrapStyleWord(true);
        instrucoes.setText(texto());
        add(new JScrollPane(instrucoes), BorderLayout.CENTER);
    }
    private static String texto() {
        return String.join("\n",
            "Obras: cadastre livros, revistas, filmes, albuns e artigos na aba Obras.",
            "Exemplares: cadastre exemplares de uma obra na aba Exemplares.",
            "Autores: cadastre autores e vincule-os a obras na aba Autores.",
            "Emprestimos: empreste, devolva e renove exemplares na aba Emprestimos.",
            "Reservas: registre reservas de obras na aba Reservas.",
            "Multas: gere multas de atraso e registre multas de dano na aba Multas.",
            "Avisos: gere avisos de vencimento e registre o resultado na aba Avisos.",
            "Relatorios: consulte emprestimos em atraso e multas por pessoa na aba Relatorios.");
    }
}