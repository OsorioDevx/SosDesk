import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.Timer;
import javax.swing.border.AbstractBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.text.JTextComponent;

final class TemaSosDesk {
    static final Color FUNDO = new Color(0x0B0D1A);
    static final Color LATERAL = new Color(0x101224);
    static final Color PAINEL = new Color(0x15182C);
    static final Color CARTAO = new Color(0x1C2038);
    static final Color CAMPO = new Color(0x111428);
    static final Color BORDA = new Color(0x323653);
    static final Color TEXTO = new Color(0xF8FAFC);
    static final Color SECUNDARIO = new Color(0xA6B3CB);
    static final Color ROXO = new Color(0x7C3AED);
    static final Color VIOLETA = new Color(0xA78BFA);
    static final Color AZUL = new Color(0x6366F1);
    static final Color AZUL_MARCA = new Color(0x91A8FA);
    static final Color BRILHO_VIOLETA = new Color(0x497C3AED, true);
    static final Color BRILHO_AZUL = new Color(0x426366F1, true);
    static final Color TRANSPARENTE = new Color(0, true);
    static final Color ERRO = new Color(0xFDA4AF);
    static final Color SUCESSO = new Color(0x6EE7B7);
    static final Color AVISO = new Color(0xFCD58C);
    static final Color SELECAO = new Color(0x30216A);
    private static final Color PAIRAR = new Color(0x2C3150);
    private static final Color AZUL_BOTAO = new Color(0x5151D5);

    static final int ESPACO = 16;
    static final int MARGEM = 24;
    static final int RAIO = 16;
    static final int ALTURA_CAMPO = 42;

    private TemaSosDesk() {
    }

    static Font fonte(int estilo, float tamanho) {
        return new Font("SansSerif", estilo, Math.round(tamanho));
    }

    static JLabel rotulo(String texto, int estilo, int tamanho, Color cor) {
        JLabel rotulo = new JLabel(texto);
        rotulo.setFont(fonte(estilo, tamanho));
        rotulo.setForeground(cor);
        return rotulo;
    }

    static Graphics2D suavizar(Graphics graficos) {
        Graphics2D g = (Graphics2D) graficos.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    static JPanel painelArredondado(Color cor, int raio, int margem) {
        JPanel painel = new JPanel() {
            @Override
            protected void paintComponent(Graphics graficos) {
                Graphics2D g = suavizar(graficos);
                try {
                    g.setColor(cor);
                    g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, raio, raio));
                } finally {
                    g.dispose();
                }
                super.paintComponent(graficos);
            }
        };
        painel.setOpaque(false);
        painel.setBorder(new BordaArredondada(raio, new Insets(margem, margem, margem, margem), null));
        return painel;
    }

    static void estilizarTexto(JTextComponent campo) {
        campo.setBackground(CAMPO);
        campo.setForeground(TEXTO);
        campo.setDisabledTextColor(SECUNDARIO);
        campo.setCaretColor(TEXTO);
        campo.setSelectionColor(SELECAO);
        campo.setSelectedTextColor(TEXTO);
        campo.setFont(fonte(Font.PLAIN, 14));
    }

    static void estilizarEntrada(JTextComponent campo) {
        estilizarTexto(campo);
        campo.setBorder(new BordaArredondada(12, new Insets(8, 12, 8, 12), campo));
    }

    static void estilizarCombo(JComboBox<String> combo) {
        combo.setBackground(CAMPO);
        combo.setForeground(TEXTO);
        combo.setFont(fonte(Font.PLAIN, 14));
        combo.setOpaque(false);
        combo.setBorder(new BordaArredondada(12, new Insets(2, 9, 2, 4), combo));
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton seta = new JButton(IconeSosDesk.SETA.criar(17, VIOLETA));
                seta.setBorder(BorderFactory.createEmptyBorder());
                seta.setOpaque(false);
                seta.setContentAreaFilled(false);
                return seta;
            }

            @Override
            public void paintCurrentValueBackground(Graphics graficos, Rectangle limites, boolean foco) {
                Graphics2D g = suavizar(graficos);
                try {
                    g.setColor(CAMPO);
                    g.fillRoundRect(1, 1, comboBox.getWidth() - 2, comboBox.getHeight() - 2, 12, 12);
                } finally {
                    g.dispose();
                }
            }

            @Override
            protected ComboPopup createPopup() {
                var popup = new BasicComboPopup(comboBox);
                popup.setBorder(BorderFactory.createLineBorder(BORDA));
                popup.getList().setBackground(CAMPO);
                return popup;
            }
        });
        combo.setRenderer((lista, valor, indice, selecionado, foco) -> {
            boolean menu = indice >= 0;
            JLabel item = rotulo(valor == null ? "" : valor, Font.PLAIN, 14, TEXTO);
            item.setOpaque(menu);
            item.setBackground(selecionado ? SELECAO : CAMPO);
            if (menu) {
                item.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
            }
            return item;
        });
    }

    static void rolagem(JScrollPane painel, Color fundo) {
        painel.setOpaque(false);
        painel.getViewport().setBackground(fundo);
        barra(painel.getVerticalScrollBar());
        barra(painel.getHorizontalScrollBar());
    }

    private static void barra(JScrollBar barra) {
        barra.setPreferredSize(new Dimension(10, 10));
        barra.setUnitIncrement(16);
        barra.setOpaque(false);
        barra.setUI(new BasicScrollBarUI() {
            @Override
            protected JButton createDecreaseButton(int orientacao) {
                return semSeta();
            }

            @Override
            protected JButton createIncreaseButton(int orientacao) {
                return semSeta();
            }

            @Override
            protected void paintTrack(Graphics g, JComponent componente, Rectangle limites) {
                // O trilho usa o fundo do painel.
            }

            @Override
            protected void paintThumb(Graphics graficos, JComponent componente, Rectangle limites) {
                Graphics2D g = suavizar(graficos);
                try {
                    g.setColor(isDragging || isThumbRollover() ? VIOLETA : BORDA);
                    g.fillRoundRect(limites.x + 2, limites.y + 2, limites.width - 4, limites.height - 4, 6, 6);
                } finally {
                    g.dispose();
                }
            }

            private JButton semSeta() {
                JButton botao = new JButton();
                botao.setPreferredSize(new Dimension(0, 0));
                return botao;
            }
        });
    }

    static void botao(AbstractButton botao, EstiloBotao estilo) {
        botao.setUI(new BasicButtonUI() {
            @Override
            public void paint(Graphics graficos, JComponent componente) {
                Graphics2D g = suavizar(graficos);
                try {
                    boolean ativo = botao.isSelected() || botao.getModel().isPressed();
                    boolean principal = estilo == EstiloBotao.PRINCIPAL;
                    var forma = new RoundRectangle2D.Double(1, 1, botao.getWidth() - 3, botao.getHeight() - 3, 14, 14);
                    double brilho = botao.getClientProperty("brilho") instanceof Double valor ? valor : 0;
                    if (principal && botao.isEnabled()) {
                        g.setPaint(new GradientPaint(0, 0, misturar(ROXO, VIOLETA, brilho * 0.22),
                                botao.getWidth(), botao.getHeight(), misturar(AZUL_BOTAO, AZUL, brilho * 0.55)));
                    } else {
                        Color base = ativo ? SELECAO : estilo == EstiloBotao.NAVEGACAO ? LATERAL : CARTAO;
                        g.setColor(misturar(base, PAIRAR, brilho));
                    }
                    g.fill(forma);
                    if (estilo != EstiloBotao.NAVEGACAO || ativo || botao.isFocusOwner()) {
                        g.setColor(botao.isFocusOwner() || ativo ? VIOLETA : principal ? ROXO : BORDA);
                        g.draw(forma);
                    }
                    super.paint(g, componente);
                } finally {
                    g.dispose();
                }
            }

            @Override
            protected void paintText(Graphics g, AbstractButton componente, Rectangle limites, String texto) {
                g.setFont(componente.getFont());
                g.setColor(componente.isEnabled() ? componente.getForeground() : SECUNDARIO);
                g.drawString(texto, limites.x, limites.y + g.getFontMetrics().getAscent());
            }
        });
        botao.setFont(fonte(Font.BOLD, 13));
        botao.setForeground(TEXTO);
        botao.setOpaque(false);
        botao.setContentAreaFilled(false);
        botao.setFocusPainted(false);
        botao.setRolloverEnabled(true);
        botao.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        botao.setBorder(BorderFactory.createEmptyBorder(10, 13, 10, 13));

        var animacao = new Timer(16, evento -> {
            double atual = botao.getClientProperty("brilho") instanceof Double valor ? valor : 0;
            double alvo = botao.isEnabled() && botao.getModel().isRollover() ? 1 : 0;
            double proximo = atual + Math.clamp(alvo - atual, -0.16, 0.16);
            botao.putClientProperty("brilho", proximo);
            botao.repaint();
            if (proximo == alvo) {
                ((Timer) evento.getSource()).stop();
            }
        });
        botao.getModel().addChangeListener(evento -> {
            if (botao.isShowing() && !animacao.isRunning()) {
                animacao.start();
            }
        });
    }

    static Color misturar(Color a, Color b, double proporcao) {
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * proporcao),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * proporcao),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * proporcao));
    }

    enum EstiloBotao { PRINCIPAL, SECUNDARIO, NAVEGACAO }

    static final class BordaArredondada extends AbstractBorder {
        private final int raio;
        private final Insets margem;
        private final Component campo;

        BordaArredondada(int raio, Insets margem, Component campo) {
            this.raio = raio;
            this.margem = margem;
            this.campo = campo;
        }

        @Override
        public Insets getBorderInsets(Component componente, Insets destino) {
            destino.set(margem.top, margem.left, margem.bottom, margem.right);
            return destino;
        }

        @Override
        public void paintBorder(Component componente, Graphics graficos, int x, int y, int largura, int altura) {
            Graphics2D g = suavizar(graficos);
            try {
                var forma = new RoundRectangle2D.Double(x + 0.5, y + 0.5, largura - 1, altura - 1, raio, raio);
                g.setColor(campo != null && campo.isFocusOwner() ? VIOLETA : BORDA);
                g.draw(forma);
            } finally {
                g.dispose();
            }
        }
    }
}
