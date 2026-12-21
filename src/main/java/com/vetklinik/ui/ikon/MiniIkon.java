package com.vetklinik.ui.ikon;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Yan menü için küçük çizgisel ikonlar (javax.swing.Icon arayüzünü uygular). */
public class MiniIkon implements Icon {

    public enum Tip { PANO, SAHIP, MUAYENE, ASI, VETERINER, RAPOR, CIKIS, ODEME, KILIT, KALKAN, ANKET, ODUL }

    private final Tip tip;
    private final int boyut;
    private final Color renk;

    public MiniIkon(Tip tip, int boyut, Color renk) {
        this.tip = tip;
        this.boyut = boyut;
        this.renk = renk;
    }

    @Override public int getIconWidth() { return boyut; }
    @Override public int getIconHeight() { return boyut; }

    @Override
    public void paintIcon(Component c, Graphics g0, int x, int y) {
        Graphics2D g = (Graphics2D) g0.create();
        Tema.antialias(g);
        g.translate(x, y);
        g.scale(boyut / 24.0, boyut / 24.0);
        g.setColor(renk);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (tip) {   // switch ile enum kullanımı
            case PANO: {
                Path2D ev = new Path2D.Double();
                ev.moveTo(3, 11); ev.lineTo(12, 3); ev.lineTo(21, 11);
                g.draw(ev);
                g.draw(new RoundRectangle2D.Double(5.5, 10, 13, 10.5, 3, 3));
                g.fillRoundRect(10, 14, 4, 6, 2, 2);
                break;
            }
            case SAHIP:
                g.drawOval(8, 3, 8, 8);
                g.drawArc(4, 13, 16, 14, 0, 180);
                break;
            case MUAYENE: {
                Path2D kalp = new Path2D.Double();
                kalp.moveTo(12, 20);
                kalp.curveTo(2, 13, 3, 4, 9, 5);
                kalp.curveTo(11, 5.5, 12, 7, 12, 8);
                kalp.curveTo(12, 7, 13, 5.5, 15, 5);
                kalp.curveTo(21, 4, 22, 13, 12, 20);
                g.draw(kalp);
                Path2D nabiz = new Path2D.Double();
                nabiz.moveTo(6, 12); nabiz.lineTo(9, 12); nabiz.lineTo(11, 9); nabiz.lineTo(13, 15);
                nabiz.lineTo(15, 12); nabiz.lineTo(18, 12);
                g.draw(nabiz);
                break;
            }
            case ASI:
                g.rotate(Math.toRadians(45), 12, 12);
                g.draw(new RoundRectangle2D.Double(9, 5, 6, 12, 2, 2));
                g.drawLine(12, 17, 12, 22);
                g.drawLine(9, 2, 15, 2);
                g.drawLine(12, 2, 12, 5);
                g.drawLine(9, 9, 11, 9);
                g.drawLine(9, 12, 11, 12);
                break;
            case VETERINER:
                g.drawOval(5, 3, 8, 8);
                g.drawArc(1, 13, 16, 14, 0, 180);
                g.drawLine(19, 6, 19, 14);
                g.drawLine(15, 10, 23, 10);
                break;
            case RAPOR:
                g.fillRoundRect(3, 13, 4, 8, 2, 2);
                g.fillRoundRect(10, 8, 4, 13, 2, 2);
                g.fillRoundRect(17, 4, 4, 17, 2, 2);
                break;
            case CIKIS:
                g.drawRoundRect(3, 4, 11, 16, 3, 3);
                g.drawLine(10, 12, 21, 12);
                g.drawLine(17, 8, 21, 12);
                g.drawLine(17, 16, 21, 12);
                break;
            case ODEME: // cüzdan
                g.draw(new RoundRectangle2D.Double(3, 7, 18, 13, 4, 4));
                g.drawLine(5, 7, 15, 3);
                g.drawLine(15, 3, 17, 7);
                g.draw(new RoundRectangle2D.Double(14, 11, 7, 5, 2, 2));
                g.fillOval(16, 12, 3, 3);
                break;
            case KILIT: // asma kilit
                g.draw(new RoundRectangle2D.Double(5, 10, 14, 11, 3, 3));
                g.drawArc(8, 3, 8, 12, 0, 180);
                g.drawLine(8, 9, 8, 10);
                g.drawLine(16, 9, 16, 10);
                g.fillOval(11, 14, 3, 3);
                break;
            case KALKAN: { // kalkan + onay
                Path2D k = new Path2D.Double();
                k.moveTo(12, 2.5); k.lineTo(20, 5.5); k.lineTo(20, 11);
                k.curveTo(20, 16.5, 16, 19.5, 12, 21.5);
                k.curveTo(8, 19.5, 4, 16.5, 4, 11);
                k.lineTo(4, 5.5); k.closePath();
                g.draw(k);
                g.drawPolyline(new int[]{8, 11, 16}, new int[]{12, 15, 9}, 3);
                break;
            }
            case ANKET: // konuşma balonu + gülen yüz
                g.draw(new RoundRectangle2D.Double(3, 3, 18, 14, 6, 6));
                g.drawLine(8, 17, 6, 21);
                g.drawLine(6, 21, 12, 17);
                g.fillOval(8, 7, 2, 2);
                g.fillOval(14, 7, 2, 2);
                g.drawArc(8, 8, 8, 5, 200, 140);
                break;
            case ODUL: // madalya
                g.drawLine(8, 2, 11, 10);
                g.drawLine(16, 2, 13, 10);
                g.drawOval(6, 10, 12, 12);
                g.fillOval(10, 14, 4, 4);
                break;
            default:
                break;
        }
        g.dispose();
    }
}
