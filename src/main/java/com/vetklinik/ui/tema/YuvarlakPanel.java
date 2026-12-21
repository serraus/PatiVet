package com.vetklinik.ui.tema;

import javax.swing.*;
import java.awt.*;

/** Köşeleri yuvarlatılmış, hafif gölgeli "kart" paneli. */
public class YuvarlakPanel extends JPanel {

    private final int yaricap;
    private Color renk;

    public YuvarlakPanel(LayoutManager yerlesim) {
        this(yerlesim, Tema.KART, 22);
    }

    public YuvarlakPanel(LayoutManager yerlesim, Color renk, int yaricap) {
        super(yerlesim);
        this.renk = renk;
        this.yaricap = yaricap;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 16, 16));
    }

    public void setRenk(Color renk) {
        this.renk = renk;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        int w = getWidth(), h = getHeight();
        // yumuşak gölge
        g2.setColor(new Color(150, 110, 80, 22));
        g2.fillRoundRect(2, 4, w - 4, h - 5, yaricap, yaricap);
        g2.setColor(renk);
        g2.fillRoundRect(0, 0, w - 3, h - 5, yaricap, yaricap);
        g2.dispose();
        super.paintComponent(g);
    }
}
