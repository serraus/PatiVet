package com.vetklinik.ui.ikon;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** KALITIM: Gülümseyen kaplumbağa (govde rengi = kabuk) */
public class KaplumbagaIkonu extends HayvanIkonu {

    private static final Color DERI = new Color(0xB5DC8F);

    @Override public String getTurAdi() { return "Kaplumbağa"; }
    @Override public Color arkaPlanRengi() { return new Color(0xDDF3E8); }

    @Override
    protected void cizim(Graphics2D g) {
        // bacaklar ve kuyruk
        doldur(g, elips(16, 64, 15, 18), DERI);
        doldur(g, elips(56, 64, 15, 18), DERI);
        doldur(g, ucgen(6, 62, 14, 58, 14, 66), DERI);
        // kafa
        doldur(g, elips(66, 36, 28, 26), DERI);
        goz(g, 82, 46, 3.6);
        yanaklar(g, 89, 89, 54, 6, 4);
        g.setColor(CIZGI);
        Path2D agiz = new Path2D.Double();
        agiz.moveTo(76, 53);
        agiz.quadTo(81, 57, 86, 53);
        g.draw(agiz);
        // kabuk (kubbe)
        Arc2D kubbe = new Arc2D.Double(8, 26, 70, 72, 0, 180, Arc2D.CHORD);
        doldur(g, kubbe, govde);
        // kabuk deseni
        g.setColor(koyuTon);
        Path2D desen = new Path2D.Double();
        desen.moveTo(33, 46); desen.lineTo(53, 46); desen.lineTo(58, 56);
        desen.lineTo(53, 62);  desen.lineTo(33, 62); desen.lineTo(28, 56); desen.closePath();
        g.fill(desen);
        g.setColor(CIZGI);
        g.draw(desen);
        g.drawLine(33, 46, 26, 36);
        g.drawLine(53, 46, 60, 36);
        g.drawLine(28, 56, 13, 56);
        g.drawLine(58, 56, 73, 56);
        // kabuk alt kenarı
        doldur(g, new RoundRectangle2D.Double(6, 58, 74, 9, 8, 8), koyuTon);
    }
}
