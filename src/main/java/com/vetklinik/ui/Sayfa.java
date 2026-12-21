package com.vetklinik.ui;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;

/**
 * SOYUT SINIF: Tüm sayfaların ortak başlık alanı ve yerleşimi.
 * Alt sınıflar içeriği kurar ve yenile() metodunu yazar.
 */
public abstract class Sayfa extends JPanel implements Yenilenebilir {

    private final JPanel sagUst = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    protected final JPanel icerik = new JPanel(new BorderLayout(16, 16));

    protected Sayfa(String baslik, String aciklama) {
        super(new BorderLayout(0, 16));
        setBackground(Tema.ARKA_PLAN);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel basliklar = new JPanel(new GridLayout(2, 1, 0, 2));
        basliklar.setOpaque(false);
        basliklar.add(UiYardimci.baslik(baslik));
        JLabel alt = new JLabel(aciklama);
        alt.setForeground(Tema.SOLUK);
        basliklar.add(alt);

        sagUst.setOpaque(false);
        JPanel ust = new JPanel(new BorderLayout());
        ust.setOpaque(false);
        ust.add(basliklar, BorderLayout.WEST);
        ust.add(sagUst, BorderLayout.EAST);

        icerik.setOpaque(false);
        add(ust, BorderLayout.NORTH);
        add(icerik, BorderLayout.CENTER);
    }

    /** Başlığın sağına buton vb. ekler */
    protected void ustEkle(JComponent c) {
        sagUst.add(c);
    }
}
