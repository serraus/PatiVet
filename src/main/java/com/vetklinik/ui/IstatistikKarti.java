package com.vetklinik.ui;

import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;

/** Ana sayfadaki renkli sayı kartı: "12 Hasta" gibi */
public class IstatistikKarti extends YuvarlakPanel {

    private final JLabel deger = new JLabel("0");

    public IstatistikKarti(String baslik, Icon ikon, Color renk) {
        super(new BorderLayout(12, 0), Tema.acik(renk, 0.55), 22);
        JLabel ik = new JLabel(ikon);
        deger.setFont(Tema.DEV);
        deger.setForeground(Tema.METIN);
        JLabel b = new JLabel(baslik);
        b.setForeground(Tema.koyu(renk, 0.45));
        b.setFont(Tema.KALIN);
        JPanel yazi = new JPanel(new GridLayout(2, 1));
        yazi.setOpaque(false);
        yazi.add(deger);
        yazi.add(b);
        add(ik, BorderLayout.WEST);
        add(yazi, BorderLayout.CENTER);
    }

    public void setDeger(String d) {
        deger.setText(d);
        deger.setFont(d.length() > 7 ? Tema.DEV.deriveFont(23f) : Tema.DEV);   // uzun değerler sığsın
    }
}
