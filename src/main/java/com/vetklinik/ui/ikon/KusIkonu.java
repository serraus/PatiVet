package com.vetklinik.ui.ikon;

import java.awt.*;
import java.awt.geom.Line2D;

/** KALITIM: Tombul kuş */
public class KusIkonu extends HayvanIkonu {

    private static final Color GAGA = new Color(0xF6A54A);

    @Override public String getTurAdi() { return "Kuş"; }
    @Override public Color arkaPlanRengi() { return new Color(0xDDEFFC); }

    @Override
    protected void cizim(Graphics2D g) {
        // ayaklar
        g.setColor(GAGA);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(42, 84, 40, 93));
        g.draw(new Line2D.Double(58, 84, 60, 93));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // tepelik
        doldur(g, donukElips(42, 8, 9, 22, -18), koyuTon);
        doldur(g, donukElips(50, 8, 9, 22, 18), govde);
        // gövde
        doldur(g, elips(17, 20, 66, 66), govde);
        // karın
        dolduKonturSuz(g, elips(30, 50, 40, 32), acikTon);
        // kanatlar
        doldur(g, donukElips(9, 46, 20, 30, 25), koyuTon);
        doldur(g, donukElips(71, 46, 20, 30, -25), koyuTon);
        // gözler
        goz(g, 39, 45, 4.8);
        goz(g, 61, 45, 4.8);
        yanaklar(g, 30, 70, 56, 10, 6);
        // gaga
        doldur(g, ucgen(44, 52, 56, 52, 50, 61), GAGA);
    }
}
