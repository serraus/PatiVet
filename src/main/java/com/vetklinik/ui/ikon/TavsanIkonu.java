package com.vetklinik.ui.ikon;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/** KALITIM: Uzun kulaklı tavşan */
public class TavsanIkonu extends HayvanIkonu {

    @Override public String getTurAdi() { return "Tavşan"; }
    @Override public Color arkaPlanRengi() { return new Color(0xFDE2EC); }

    @Override
    protected void cizim(Graphics2D g) {
        // kulaklar
        doldur(g, donukElips(26, 2, 17, 48, -8), govde);
        doldur(g, donukElips(57, 2, 17, 48, 8), govde);
        dolduKonturSuz(g, donukElips(30.5, 9, 8, 34, -8), PEMBE);
        dolduKonturSuz(g, donukElips(61.5, 9, 8, 34, 8), PEMBE);
        // kafa
        doldur(g, elips(16, 36, 68, 58), govde);
        // gözler
        goz(g, 37, 62, 5.2);
        goz(g, 63, 62, 5.2);
        yanaklar(g, 27, 73, 73, 11, 6);
        // burun, ağız, dişler
        dolduKonturSuz(g, elips(46.5, 69, 7, 5), PEMBE);
        doldur(g, new RoundRectangle2D.Double(46.5, 76, 7, 6.5, 2, 2), Color.WHITE);
        gulumseme(g, 50, 75, 5);
    }
}
