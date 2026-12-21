package com.vetklinik.ui.bilesen;

import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/** Liste boşken gösterilen sevimli durum: minderinde uyuyan kedi + mesaj */
public class BosDurum extends JComponent {

    private String mesaj;
    private String altMesaj;

    public BosDurum(String mesaj, String altMesaj) {
        this.mesaj = mesaj;
        this.altMesaj = altMesaj;
        setPreferredSize(new Dimension(260, 190));
    }

    public void setMesaj(String mesaj, String altMesaj) {
        this.mesaj = mesaj;
        this.altMesaj = altMesaj;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        int w = getWidth(), h = getHeight();
        double s = Math.min(120, h * 0.55);
        double y = h / 2.0 - s * 0.75;
        Illustrasyon.uyuyanKedi(g2, w / 2.0 - s / 2, y, s);
        g2.setFont(Tema.ALT_BASLIK);
        g2.setColor(Tema.METIN);
        FontMetrics fm = g2.getFontMetrics();
        int ty = (int) (y + s * 0.95) + 18;
        g2.drawString(mesaj, w / 2 - fm.stringWidth(mesaj) / 2, ty);
        if (altMesaj != null) {
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.SOLUK);
            g2.drawString(altMesaj, w / 2 - g2.getFontMetrics().stringWidth(altMesaj) / 2, ty + 20);
        }
        g2.dispose();
    }
}
