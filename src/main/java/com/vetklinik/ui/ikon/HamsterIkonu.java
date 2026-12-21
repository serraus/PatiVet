package com.vetklinik.ui.ikon;

import java.awt.*;

/** KALITIM: Yanakları dolu hamster */
public class HamsterIkonu extends HayvanIkonu {

    @Override public String getTurAdi() { return "Hamster"; }
    @Override public Color arkaPlanRengi() { return new Color(0xFFF1C9); }

    @Override
    protected void cizim(Graphics2D g) {
        // kulaklar
        doldur(g, elips(16, 22, 22, 22), govde);
        doldur(g, elips(62, 22, 22, 22), govde);
        dolduKonturSuz(g, elips(21, 27, 12, 12), PEMBE);
        dolduKonturSuz(g, elips(67, 27, 12, 12), PEMBE);
        // gövde
        doldur(g, elips(10, 28, 80, 64), govde);
        // beyaz yüz maskesi ve tombul yanaklar
        dolduKonturSuz(g, elips(24, 50, 52, 38), acikTon);
        dolduKonturSuz(g, elips(14, 58, 26, 22), acikTon);
        dolduKonturSuz(g, elips(60, 58, 26, 22), acikTon);
        // gözler
        goz(g, 37, 53, 4.6);
        goz(g, 63, 53, 4.6);
        yanaklar(g, 26, 74, 66, 11, 6);
        // burun + ağız
        dolduKonturSuz(g, elips(46.5, 60, 7, 5), PEMBE);
        gulumseme(g, 50, 65.5, 4.5);
        // minik patiler
        doldur(g, elips(38, 80, 10, 8), PEMBE);
        doldur(g, elips(52, 80, 10, 8), PEMBE);
    }
}
