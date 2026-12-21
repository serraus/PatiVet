package com.vetklinik.ui.bilesen;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.util.function.IntConsumer;

/**
 * Yıldız yerine 5 PATİ ile puan. İki kullanım:
 *  - GÖSTERİM: setPuan(4.6) → 4 dolu pati, beşincisi %60 dolu (kırpma/clip ile kısmi boyama)
 *  - SEÇİM   : etkilesimli(true) → fare üstündeyken patiler parlar, tıklayınca 1-5 puan seçilir
 */
public class PatiPuan extends JComponent {

    private static final Color BOS = new Color(0xEFE4DA);
    private static final Color DOLU = new Color(0xF2A65A);
    private static final Color VURGU = new Color(0xFFC46B);

    private final int boyut;
    private double puan;
    private int uzerinde;            // fare hangi patinin üstünde (0 = hiçbiri)
    private boolean etkilesimli;
    private IntConsumer degisince = p -> { };

    public PatiPuan(int boyut) {
        this.boyut = boyut;
        setPreferredSize(new Dimension(boyut * 5 + 4 * boyut / 4, boyut + 2));
        setOpaque(false);
        MouseAdapter fare = new MouseAdapter() {     // ANONİM SINIF: üç olayı tek nesnede yakalar
            @Override public void mouseMoved(MouseEvent e) {
                if (!etkilesimli) return;
                uzerinde = indeks(e.getX());
                repaint();
            }
            @Override public void mouseExited(MouseEvent e) {
                uzerinde = 0;
                repaint();
            }
            @Override public void mouseClicked(MouseEvent e) {
                if (!etkilesimli) return;
                int p = indeks(e.getX());
                if (p > 0) {
                    puan = p;
                    degisince.accept(p);
                    repaint();
                }
            }
        };
        addMouseListener(fare);
        addMouseMotionListener(fare);
    }

    public PatiPuan etkilesimli(IntConsumer dinleyici) {
        this.etkilesimli = true;
        this.degisince = dinleyici;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return this;
    }

    public void setPuan(double puan) {
        this.puan = Math.max(0, Math.min(5, puan));
        repaint();
    }

    public int getSecilenPuan() { return (int) Math.round(puan); }

    private int aralik() { return boyut / 4; }

    private int indeks(int x) {
        int i = x / (boyut + aralik()) + 1;
        return i < 1 || i > 5 ? 0 : i;
    }

    /** Bir patinin şekli (0..1 kutusunda) — Area ile 5 elips birleştirilir */
    static Shape patiSekli(double x, double y, double s) {
        Area a = new Area(new Ellipse2D.Double(0.22, 0.45, 0.56, 0.48));
        a.add(new Area(new Ellipse2D.Double(0.04, 0.24, 0.2, 0.26)));
        a.add(new Area(new Ellipse2D.Double(0.27, 0.05, 0.2, 0.27)));
        a.add(new Area(new Ellipse2D.Double(0.53, 0.05, 0.2, 0.27)));
        a.add(new Area(new Ellipse2D.Double(0.76, 0.24, 0.2, 0.26)));
        AffineTransform t = new AffineTransform();
        t.translate(x, y);
        t.scale(s, s);
        return t.createTransformedShape(a);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        cizIc(g2, 0, 0, boyut, uzerinde > 0 ? uzerinde : puan, uzerinde > 0 ? VURGU : DOLU);
        g2.dispose();
    }

    /** Bileşen oluşturmadan, başka bir çizimin içine pati puanı çizer (ör. özet kartı) */
    public static void ciz(Graphics2D g2, int x0, int y0, int boyut, double puan) {
        cizIc(g2, x0, y0, boyut, Math.max(0, Math.min(5, puan)), DOLU);
    }

    private static void cizIc(Graphics2D g2, int x0, int y0, int boyut, double goster, Color dolu) {
        int aralik = boyut / 4;
        for (int i = 0; i < 5; i++) {
            int x = x0 + i * (boyut + aralik);
            Shape s = patiSekli(x, y0 + 1, boyut);
            g2.setColor(BOS);
            g2.fill(s);
            double doluluk = Math.max(0, Math.min(1, goster - i));
            if (doluluk > 0) {
                Shape eski = g2.getClip();
                g2.clipRect(x, y0, (int) Math.ceil(boyut * doluluk), boyut + 2);   // yarım pati: Area + clip
                g2.setColor(dolu);
                g2.fill(s);
                g2.setClip(eski);
            }
        }
    }
}
