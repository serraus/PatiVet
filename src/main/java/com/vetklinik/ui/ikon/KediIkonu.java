package com.vetklinik.ui.ikon;

import java.awt.*;
import java.awt.geom.Line2D;

/** KALITIM: Sevimli kedi yüzü */
public class KediIkonu extends HayvanIkonu {

    @Override public String getTurAdi() { return "Kedi"; }
    @Override public Color arkaPlanRengi() { return new Color(0xE9E2FB); }

    @Override
    protected void cizim(Graphics2D g) {
        // kulaklar
        doldur(g, ucgen(16, 46, 24, 8, 48, 28), govde);
        doldur(g, ucgen(84, 46, 76, 8, 52, 28), govde);
        dolduKonturSuz(g, ucgen(23, 38, 27, 17, 40, 30), PEMBE);
        dolduKonturSuz(g, ucgen(77, 38, 73, 17, 60, 30), PEMBE);
        // kafa
        doldur(g, elips(11, 22, 78, 66), govde);
        // alın çizgileri (tekir deseni)
        g.setColor(koyuTon);
        g.draw(new Line2D.Double(50, 29, 50, 38));
        g.draw(new Line2D.Double(43, 31, 44, 37));
        g.draw(new Line2D.Double(57, 31, 56, 37));
        // gözler, yanaklar
        goz(g, 36, 56, 5.5);
        goz(g, 64, 56, 5.5);
        yanaklar(g, 26, 74, 67, 12, 7);
        // burun + ağız
        dolduKonturSuz(g, ucgen(46, 63, 54, 63, 50, 67.5), PEMBE);
        gulumseme(g, 50, 68, 5.5);
        // bıyıklar
        g.setColor(CIZGI);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(30, 64, 10, 60));
        g.draw(new Line2D.Double(30, 69, 11, 71));
        g.draw(new Line2D.Double(70, 64, 90, 60));
        g.draw(new Line2D.Double(70, 69, 89, 71));
    }
}
