package com.vetklinik.ui.tema;

import javax.swing.*;
import java.awt.*;

/** Renkli hap şeklinde durum etiketi: "Sağlıklı", "Tedavide" ... */
public class Rozet extends JLabel {

    private Color renk;

    public Rozet(String yazi, Color renk) {
        super(yazi, SwingConstants.CENTER);
        this.renk = renk;
        setFont(Tema.KALIN.deriveFont(11f));
        setForeground(Tema.koyu(renk, 0.35));
        setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
    }

    public void guncelle(String yazi, Color yeniRenk) {
        setText(yazi);
        this.renk = yeniRenk;
        setForeground(Tema.koyu(yeniRenk, 0.35));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        g2.setColor(Tema.acik(renk, 0.72));
        int h = getHeight();
        g2.fillRoundRect(0, 0, getWidth(), h, h, h);
        g2.dispose();
        super.paintComponent(g);
    }
}
