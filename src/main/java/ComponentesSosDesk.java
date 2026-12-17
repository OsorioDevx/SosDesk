import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

final class ComponentesSosDesk {
    private ComponentesSosDesk() { }

    static JPanel coluna() {
        JPanel painel = new JPanel();
        painel.setOpaque(false);
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        return painel;
    }

    static JPanel cartao() {
        JPanel painel = TemaSosDesk.painelArredondado(TemaSosDesk.PAINEL, TemaSosDesk.RAIO, 20);
        painel.setLayout(new BoxLayout(painel, BoxLayout.Y_AXIS));
        painel.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        return painel;
    }

    static JLabel titulo(String texto) {
        return TemaSosDesk.rotulo(texto, Font.BOLD, 24, TemaSosDesk.TEXTO);
    }

    static JLabel texto(String texto) {
        JLabel rotulo = TemaSosDesk.rotulo(texto, Font.PLAIN, 13, TemaSosDesk.SECUNDARIO);
        rotulo.putClientProperty("html.disable", true);
        return rotulo;
    }

    static JTextField entrada(int colunas) {
        var campo = new JTextField(colunas);
        TemaSosDesk.estilizarEntrada(campo);
        return campo;
    }

    static JButton botao(String texto, boolean principal, Runnable acao) {
        var botao = new JButton(texto);
        TemaSosDesk.botao(botao, principal ? TemaSosDesk.EstiloBotao.PRINCIPAL : TemaSosDesk.EstiloBotao.SECUNDARIO);
        botao.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        botao.setMaximumSize(new Dimension(Integer.MAX_VALUE, TemaSosDesk.ALTURA_CAMPO));
        if (acao != null) botao.addActionListener(evento -> acao.run());
        return botao;
    }

    static void campo(JPanel painel, String nome, JComponent campo) {
        JLabel rotulo = texto(nome);
        rotulo.setLabelFor(campo);
        campo.setAlignmentX(JComponent.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, TemaSosDesk.ALTURA_CAMPO));
        painel.add(rotulo);
        painel.add(Box.createVerticalStrut(4));
        painel.add(campo);
        painel.add(Box.createVerticalStrut(10));
    }

    static JScrollPane rolar(JComponent conteudo) {
        JScrollPane painel = new JScrollPane(conteudo);
        painel.setBorder(BorderFactory.createEmptyBorder());
        TemaSosDesk.rolagem(painel, TemaSosDesk.FUNDO);
        return painel;
    }

    static JTextArea area(String valor, int linhas, boolean editavel) {
        JTextArea texto = new JTextArea(valor == null ? "" : valor, linhas, 40);
        TemaSosDesk.estilizarTexto(texto);
        texto.setLineWrap(true);
        texto.setWrapStyleWord(true);
        texto.setEditable(editavel);
        texto.setMargin(new java.awt.Insets(8, 9, 8, 9));
        texto.setCaretPosition(0);
        return texto;
    }

    static JPanel pagina() {
        JPanel pagina = new JPanel(new BorderLayout(TemaSosDesk.ESPACO, TemaSosDesk.ESPACO));
        pagina.setBackground(TemaSosDesk.FUNDO);
        pagina.setBorder(BorderFactory.createEmptyBorder(TemaSosDesk.MARGEM, TemaSosDesk.MARGEM,
                TemaSosDesk.MARGEM, TemaSosDesk.MARGEM));
        return pagina;
    }
}
