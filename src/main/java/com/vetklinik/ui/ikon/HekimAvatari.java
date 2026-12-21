package com.vetklinik.ui.ikon;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Veteriner hekimler için sevimli avatar: önlük, steteskop, pati rozeti.
 * Her hekimin saç modeli (id'ye göre) ve rengi farklıdır. 100x100'lük sanal tuvalde çizilir.
 */
public final class HekimAvatari {

    private static final Color CIZGI = new Color(0x5A4636);
    private static final Color TEN = new Color(0xF7D6BC);
    private static final Color[] SAC_RENKLERI = {
        new Color(0x6B4A3A), new Color(0x3B2F2A), new Color(0xA8553A), new Color(0x8A5A3C)
    };
    private static final Map<String, BufferedImage> ONBELLEK = new HashMap<>();

    private HekimAvatari() { }

    /** Pastel daire içinde avatar (önbellekli) */
    public static BufferedImage resim(int hekimId, String renkHex, int boyut) {
        String anahtar = hekimId + "|" + renkHex + "|" + boyut;
        return ONBELLEK.computeIfAbsent(anahtar, k -> {   // LAMBDA + Map.computeIfAbsent
            Color renk = Tema.renk(renkHex, Tema.NANE);
            BufferedImage img = new BufferedImage(boyut, boyut, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            Tema.antialias(g);
            g.setColor(Tema.acik(renk, 0.6));
            g.fillOval(0, 0, boyut, boyut);
            g.setClip(new Ellipse2D.Double(0, 0, boyut, boyut));
            ciz(g, 0, boyut * 0.04, boyut, hekimId, renk);
            g.dispose();
            return img;
        });
    }

    public static ImageIcon ikon(int hekimId, String renkHex, int boyut) {
        return new ImageIcon(resim(hekimId, renkHex, boyut));
    }

    /** Avatarı istenen yere çizer */
    public static void ciz(Graphics2D g0, double x, double y, double boyut, int hekimId, Color renk) {
        Graphics2D g = (Graphics2D) g0.create();
        Tema.antialias(g);
        g.translate(x, y);
        g.scale(boyut / 100.0, boyut / 100.0);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int stil = Math.floorMod(hekimId - 1, 4);
        Color sac = SAC_RENKLERI[stil];

        // uzun saçlı stilde saçın arka kısmı kafanın arkasında kalır
        if (stil == 2) doldur(g, new RoundRectangle2D.Double(23, 24, 54, 60, 30, 30), sac);

        // önlük (omuzlar)
        Path2D onluk = new Path2D.Double();
        onluk.moveTo(8, 104);
        onluk.curveTo(10, 84, 22, 78, 38, 76);
        onluk.lineTo(62, 76);
        onluk.curveTo(78, 78, 90, 84, 92, 104);
        onluk.closePath();
        doldur(g, onluk, Color.WHITE);
        // içteki forma (hekimin rengi) ve yakalar
        Path2D forma = new Path2D.Double();
        forma.moveTo(40, 76); forma.lineTo(50, 92); forma.lineTo(60, 76); forma.closePath();
        doldur(g, forma, renk);
        g.setColor(CIZGI);
        g.draw(new QuadCurve2D.Double(38, 76, 40, 88, 46, 100));
        g.draw(new QuadCurve2D.Double(62, 76, 60, 88, 54, 100));
        // boyun
        doldur(g, new RoundRectangle2D.Double(43, 64, 14, 14, 6, 6), Tema.koyu(TEN, 0.05));

        // kafa
        doldur(g, new Ellipse2D.Double(27, 22, 46, 50), TEN);
        // kulaklar
        doldur(g, new Ellipse2D.Double(23, 45, 8, 11), TEN);
        doldur(g, new Ellipse2D.Double(69, 45, 8, 11), TEN);

        sacCiz(g, stil, sac);

        // yüz: parlak gözler, kaşlar, yanaklar, gülümseme
        goz(g, 41, 51);
        goz(g, 59, 51);
        g.setColor(Tema.koyu(sac, 0.1));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(36, 42, 10, 5, 20, 140, Arc2D.OPEN));
        g.draw(new Arc2D.Double(54, 42, 10, 5, 20, 140, Arc2D.OPEN));
        g.setColor(new Color(255, 130, 140, 110));
        g.fill(new Ellipse2D.Double(31, 56, 9, 6));
        g.fill(new Ellipse2D.Double(60, 56, 9, 6));
        g.setColor(CIZGI);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(44, 55, 12, 9, 200, 140, Arc2D.OPEN));

        // steteskop
        Color gri = new Color(0x7E8794);
        g.setColor(gri);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D boru = new Path2D.Double();
        boru.moveTo(39, 77);
        boru.curveTo(36, 90, 46, 96, 52, 94);
        boru.moveTo(61, 77);
        boru.curveTo(66, 86, 64, 92, 60, 95);
        g.draw(boru);
        g.setColor(new Color(0xD9DEE5));
        g.fill(new Ellipse2D.Double(53.5, 91, 8, 8));
        g.setColor(gri);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Ellipse2D.Double(53.5, 91, 8, 8));

        // cepte minik pati rozeti
        g.setColor(renk);
        g.fill(new Ellipse2D.Double(25, 92, 7, 6));
        g.fill(new Ellipse2D.Double(23, 88.5, 3, 3.4));
        g.fill(new Ellipse2D.Double(26.5, 86.8, 3, 3.4));
        g.fill(new Ellipse2D.Double(30, 88.5, 3, 3.4));
        g.dispose();
    }

    /** 4 farklı saç modeli (switch ile) */
    private static void sacCiz(Graphics2D g, int stil, Color sac) {
        switch (stil) {
            case 0: { // topuz
                doldur(g, new Ellipse2D.Double(41, 6, 18, 16), sac);
                Path2D p = new Path2D.Double();
                p.moveTo(26, 50);
                p.curveTo(22, 22, 44, 16, 52, 18);
                p.curveTo(70, 18, 80, 32, 74, 50);
                p.curveTo(70, 38, 60, 32, 50, 34);
                p.curveTo(40, 32, 31, 38, 26, 50);
                doldur(g, p, sac);
                break;
            }
            case 1: { // kısa saç, kirpi perçem
                Path2D p = new Path2D.Double();
                p.moveTo(27, 46);
                p.curveTo(24, 24, 40, 16, 52, 17);
                p.curveTo(66, 17, 78, 26, 73, 46);
                p.lineTo(68, 36); p.lineTo(63, 40); p.lineTo(57, 33); p.lineTo(51, 39);
                p.lineTo(45, 33); p.lineTo(39, 40); p.lineTo(33, 35);
                p.closePath();
                doldur(g, p, sac);
                break;
            }
            case 2: { // uzun saç, yandan ayrık
                Path2D p = new Path2D.Double();
                p.moveTo(26, 58);
                p.curveTo(20, 26, 40, 16, 54, 18);
                p.curveTo(70, 20, 80, 34, 74, 58);
                p.curveTo(72, 42, 66, 34, 58, 32);
                p.curveTo(50, 38, 38, 40, 26, 58);
                doldur(g, p, sac);
                // tokası
                doldur(g, new Ellipse2D.Double(63, 27, 8, 6), new Color(0xFFD97D));
                break;
            }
            default: { // kıvırcık
                double[][] buklar = {{26, 34}, {33, 24}, {43, 18}, {54, 18}, {64, 23}, {71, 32}, {28, 44}, {70, 43}};
                for (double[] b : buklar) doldur(g, new Ellipse2D.Double(b[0] - 7, b[1] - 6, 15, 14), sac);
                doldur(g, new Ellipse2D.Double(30, 22, 40, 16), sac);
            }
        }
    }

    private static void goz(Graphics2D g, double cx, double cy) {
        g.setColor(new Color(0x2E2420));
        g.fill(new Ellipse2D.Double(cx - 3.2, cy - 3.8, 6.4, 7.6));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(cx - 1.8, cy - 2.8, 2.6, 2.6));
    }

    private static void doldur(Graphics2D g, Shape s, Color c) {
        g.setColor(c);
        g.fill(s);
        g.setColor(CIZGI);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(s);
    }
}
