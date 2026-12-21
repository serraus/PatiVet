package com.vetklinik.ui.ikon;

import java.awt.*;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/** KALITIM: Sarkık kulaklı köpek */
public class KopekIkonu extends HayvanIkonu {

    @Override public String getTurAdi() { return "Köpek"; }
    @Override public Color arkaPlanRengi() { return new Color(0xFFE3D6); }

    @Override
    protected void cizim(Graphics2D g) {
        // kafa
        doldur(g, elips(17, 18, 66, 68), govde);
        // sarkık kulaklar (kafanın üstüne)
        doldur(g, donukElips(6, 22, 24, 46, 18), koyuTon);
        doldur(g, donukElips(70, 22, 24, 46, -18), koyuTon);
        // ağız çevresi
        doldur(g, elips(31, 54, 38, 28), acikTon);
        // gözler
        goz(g, 38, 46, 5.2);
        goz(g, 62, 46, 5.2);
        yanaklar(g, 29, 71, 60, 11, 6);
        // burun
        g.setColor(GOZ);
        g.fill(elips(42.5, 56, 15, 10.5));
        g.setColor(Color.WHITE);
        g.fill(elips(46, 57.5, 4.5, 2.5));
        // ağız + dil
        g.setColor(com.vetklinik.ui.ikon.HayvanIkonu.CIZGI);
        g.draw(new Line2D.Double(50, 66.5, 50, 70));
        doldur(g, new RoundRectangle2D.Double(45.5, 71, 9, 10, 8, 8), new Color(0xF27A8F));
        gulumseme(g, 50, 70, 7);
    }
}
