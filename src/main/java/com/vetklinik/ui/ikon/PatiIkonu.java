package com.vetklinik.ui.ikon;

import java.awt.*;

/** Logo ve bilinmeyen türler için pati izi */
public class PatiIkonu extends HayvanIkonu {

    @Override public String getTurAdi() { return "Pati"; }
    @Override public Color arkaPlanRengi() { return new Color(0xFFEFE3); }

    @Override
    protected void cizim(Graphics2D g) {
        dolduKonturSuz(g, elips(28, 46, 44, 38), govde);
        dolduKonturSuz(g, donukElips(12, 30, 16, 20, -20), govde);
        dolduKonturSuz(g, elips(30, 14, 16, 22), govde);
        dolduKonturSuz(g, elips(54, 14, 16, 22), govde);
        dolduKonturSuz(g, donukElips(72, 30, 16, 20, 20), govde);
    }
}
