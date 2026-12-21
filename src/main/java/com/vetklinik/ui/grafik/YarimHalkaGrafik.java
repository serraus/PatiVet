package com.vetklinik.ui.grafik;

import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.Arc2D;

/** KALITIM: Yarım halka gösterge (ör. "Bugünkü klinik doluluğu %42") */
public class YarimHalkaGrafik extends GrafikPaneli {

    private double oran = -1;
    private String altYazi = "";
    private Color renk = Tema.NANE;

    public YarimHalkaGrafik(String baslik, Color renk) {
        super(baslik);
        this.renk = renk;
        vurguRengi(renk);
        setPreferredSize(new Dimension(260, 200));
    }

    public void setOran(double oran, String altYazi) {
        this.oran = oran;
        this.altYazi = altYazi;
        repaint();
    }

    @Override
    protected boolean veriYok() {
        return oran < 0;
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        int cap = Math.min(alan.width - 40, (alan.height - 30) * 2);
        int x = alan.x + (alan.width - cap) / 2, y = alan.y + 8;
        int kalinlik = Math.max(14, cap / 9);
        g.setStroke(new BasicStroke(kalinlik, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Arc2D iz = new Arc2D.Double(x + kalinlik / 2.0, y + kalinlik / 2.0, cap - kalinlik, cap - kalinlik, 180, -180, Arc2D.OPEN);
        g.setColor(new Color(0xF6EEE6));
        g.draw(iz);
        double o = Math.max(0, Math.min(1, oran));
        if (o > 0) {
            g.setPaint(new GradientPaint(x, 0, Tema.acik(renk, 0.25), x + cap, 0, Tema.koyu(renk, 0.1)));
            g.draw(new Arc2D.Double(x + kalinlik / 2.0, y + kalinlik / 2.0, cap - kalinlik, cap - kalinlik, 180, -180 * o, Arc2D.OPEN));
            double a = Math.toRadians(180 - 180 * o);
            double r = (cap - kalinlik) / 2.0;
            Illustrasyon.patiIzi(g, x + cap / 2.0 + Math.cos(a) * r, y + cap / 2.0 - Math.sin(a) * r + 2,
                    kalinlik * 0.9, 90 - Math.toDegrees(a), Color.WHITE);
        }
        String yuzde = "%" + Math.round(o * 100);
        g.setFont(Tema.DEV.deriveFont((float) Math.max(20, cap / 6.5)));
        g.setColor(Tema.METIN);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(yuzde, x + cap / 2 - fm.stringWidth(yuzde) / 2, y + cap / 2 - 2);
        g.setFont(Tema.KUCUK);
        g.setColor(Tema.SOLUK);
        g.drawString(altYazi, x + cap / 2 - g.getFontMetrics().stringWidth(altYazi) / 2, y + cap / 2 + 16);
        bolgeEkle(new Rectangle(x, y, cap, cap / 2 + 20), "<b>" + baslik + "</b><br>" + yuzde + " · " + altYazi);
    }
}
