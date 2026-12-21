package com.vetklinik.ui;

import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.util.FotoUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * Hayvanın yuvarlak profil resmi.
 * Gerçek fotoğraf varsa onu, yoksa ırk rengindeki çizimi gösterir.
 */
public class HayvanResmi extends JComponent {

    private final int boyut;
    private BufferedImage resim;

    public HayvanResmi(int boyut) {
        this.boyut = boyut;
        setPreferredSize(new Dimension(boyut + 8, boyut + 8));
        setMinimumSize(getPreferredSize());
    }

    public void goster(String fotoYolu, String turKodu, String irkRenk) {
        BufferedImage foto = FotoUtil.yuvarlakResim(fotoYolu, boyut);
        resim = foto != null ? foto : IkonFabrikasi.resim(turKodu, irkRenk, boyut);
        repaint();
    }

    public void temizle() {
        resim = IkonFabrikasi.resim("PATI", "#FFB39E", boyut);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        int x = (getWidth() - boyut) / 2, y = (getHeight() - boyut) / 2;
        g2.setColor(Color.WHITE);
        g2.fillOval(x - 4, y - 4, boyut + 8, boyut + 8);
        g2.setColor(Tema.CIZGI);
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(x - 4, y - 4, boyut + 8, boyut + 8);
        if (resim != null) g2.drawImage(resim, x, y, null);
        g2.dispose();
    }
}
