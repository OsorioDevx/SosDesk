import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

enum IconeSosDesk {
    HEADSET, MAIS, HISTORICO, MONITOR, CODIGO, INTERNET, ACESSO, IMAGEM, SETA, CHECK;

    Icon criar(int tamanho, Color cor) {
        return criar(tamanho, cor, cor);
    }

    Icon criar(int tamanho, Color inicio, Color fim) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return tamanho;
            }

            @Override
            public int getIconHeight() {
                return tamanho;
            }

            @Override
            public void paintIcon(Component componente, Graphics graficos, int x, int y) {
                Graphics2D g = (Graphics2D) graficos.create();
                try {
                    g.translate(x, y);
                    g.scale(tamanho / 24.0, tamanho / 24.0);
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setPaint(new GradientPaint(3, 4, inicio, 21, 21, fim));
                    g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    desenhar(g);
                } finally {
                    g.dispose();
                }
            }
        };
    }

    private void desenhar(Graphics2D g) {
        switch (this) {
            case HEADSET -> {
                g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(3.8, 3, 16.4, 16.4, 0, 180, Arc2D.OPEN));
                g.fill(new RoundRectangle2D.Double(1.7, 10.8, 5.3, 7, 3.7, 3.7));
                g.fill(new RoundRectangle2D.Double(17, 10.8, 5.3, 7, 3.7, 3.7));
                var microfone = new Path2D.Double();
                microfone.moveTo(19.4, 16.8);
                microfone.curveTo(19.4, 19.6, 17.7, 21, 15.4, 21);
                microfone.lineTo(12, 21);
                g.draw(microfone);
                g.fill(new RoundRectangle2D.Double(10.3, 19.8, 4.1, 2.4, 2.4, 2.4));
            }
            case MAIS -> {
                linha(g, 12, 5, 12, 19);
                linha(g, 5, 12, 19, 12);
            }
            case HISTORICO -> {
                g.draw(new Arc2D.Double(4, 4, 16, 16, 145, 315, Arc2D.OPEN));
                linha(g, 3, 5, 3, 10, 8, 10);
                linha(g, 12, 8, 12, 12, 15, 14);
            }
            case MONITOR -> {
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 13, 3, 3));
                linha(g, 12, 17, 12, 21);
                linha(g, 8, 21, 16, 21);
            }
            case CODIGO -> {
                linha(g, 8, 7, 3, 12, 8, 17);
                linha(g, 16, 7, 21, 12, 16, 17);
                linha(g, 14, 5, 10, 19);
            }
            case INTERNET -> {
                g.draw(new Arc2D.Double(1, 6, 22, 20, 45, 90, Arc2D.OPEN));
                g.draw(new Arc2D.Double(5, 10, 14, 12, 45, 90, Arc2D.OPEN));
                g.draw(new Arc2D.Double(9, 14, 6, 5, 45, 90, Arc2D.OPEN));
                g.fillOval(11, 18, 2, 2);
            }
            case ACESSO -> {
                g.draw(new Arc2D.Double(8, 4, 8, 11, 0, 180, Arc2D.OPEN));
                linha(g, 8, 9, 8, 11);
                linha(g, 16, 9, 16, 11);
                g.draw(new RoundRectangle2D.Double(5, 11, 14, 10, 3, 3));
                linha(g, 12, 15, 12, 17);
            }
            case IMAGEM -> {
                g.draw(new RoundRectangle2D.Double(3, 4, 18, 16, 3, 3));
                g.drawOval(7, 8, 3, 3);
                linha(g, 4, 17, 9, 13, 13, 16, 17, 11, 20, 14);
            }
            case SETA -> linha(g, 7, 10, 12, 15, 17, 10);
            case CHECK -> linha(g, 5, 12, 10, 17, 19, 7);
        }
    }

    private static void linha(Graphics2D g, int... pontos) {
        var caminho = new Path2D.Double();
        caminho.moveTo(pontos[0], pontos[1]);
        for (int i = 2; i < pontos.length; i += 2) {
            caminho.lineTo(pontos[i], pontos[i + 1]);
        }
        g.draw(caminho);
    }
}
