package com.vetklinik.ui.ikon;

import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * Uygulamadaki büyük çizimler (Java2D): portal manzarası, uyuyan kedi, kutlama, pati izleri...
 * Hepsi STATİK yardımcı metotlardır; resim dosyası gerekmez.
 */
public final class Illustrasyon {

    private static final Color CIZGI = new Color(0x5A4636);

    private Illustrasyon() { }

    // ======================= KÜÇÜK PARÇALAR =======================

    /** Pati izi (açı derece cinsinden) */
    public static void patiIzi(Graphics2D g0, double x, double y, double boyut, double aci, Color renk) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.rotate(Math.toRadians(aci));
        g.scale(boyut / 40.0, boyut / 40.0);
        g.setColor(renk);
        g.fill(new Ellipse2D.Double(-11, -2, 22, 18));
        g.fill(new Ellipse2D.Double(-17, -12, 8, 10));
        g.fill(new Ellipse2D.Double(-8, -19, 8, 10));
        g.fill(new Ellipse2D.Double(1, -19, 8, 10));
        g.fill(new Ellipse2D.Double(10, -12, 8, 10));
        g.dispose();
    }

    /** Yumuşak beyaz bulut */
    public static void bulut(Graphics2D g, double x, double y, double s) {
        Area a = new Area(new RoundRectangle2D.Double(x, y + s * 0.35, s * 1.7, s * 0.55, s * 0.55, s * 0.55));
        a.add(new Area(new Ellipse2D.Double(x + s * 0.25, y + s * 0.05, s * 0.7, s * 0.7)));
        a.add(new Area(new Ellipse2D.Double(x + s * 0.75, y - s * 0.12, s * 0.75, s * 0.8)));
        g.setColor(new Color(255, 255, 255, 60));
        g.fill(AffineTransform.getTranslateInstance(4, 5).createTransformedShape(a));
        g.setColor(new Color(255, 255, 255, 235));
        g.fill(a);
    }

    /** Beş yapraklı minik çiçek */
    public static void cicek(Graphics2D g, double cx, double cy, double r, Color yaprak) {
        g.setColor(new Color(0x7DBF6A));
        g.setStroke(new BasicStroke((float) Math.max(1.2, r * 0.25), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) cx, (int) (cy + r), (int) cx, (int) (cy + r * 3));
        g.setColor(yaprak);
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(i * 72 - 90);
            g.fill(new Ellipse2D.Double(cx + Math.cos(a) * r - r * 0.75, cy + Math.sin(a) * r - r * 0.75, r * 1.5, r * 1.5));
        }
        g.setColor(Tema.LIMON);
        g.fill(new Ellipse2D.Double(cx - r * 0.6, cy - r * 0.6, r * 1.2, r * 1.2));
    }

    /** Kalp */
    public static void kalp(Graphics2D g, double x, double y, double s, Color c) {
        Path2D p = new Path2D.Double();
        p.moveTo(x + s / 2, y + s * 0.9);
        p.curveTo(x - s * 0.1, y + s * 0.45, x + s * 0.05, y - s * 0.05, x + s / 2, y + s * 0.25);
        p.curveTo(x + s * 0.95, y - s * 0.05, x + s * 1.1, y + s * 0.45, x + s / 2, y + s * 0.9);
        g.setColor(c);
        g.fill(p);
    }

    /** Gülen güneş */
    public static void gunes(Graphics2D g0, double cx, double cy, double r) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setColor(new Color(255, 217, 125, 120));
        g.setStroke(new BasicStroke((float) (r * 0.16), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30);
            g.drawLine((int) (cx + Math.cos(a) * r * 1.25), (int) (cy + Math.sin(a) * r * 1.25),
                    (int) (cx + Math.cos(a) * r * 1.6), (int) (cy + Math.sin(a) * r * 1.6));
        }
        g.setColor(Tema.LIMON);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(CIZGI);
        g.setStroke(new BasicStroke((float) (r * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(cx - r * 0.5, cy - r * 0.25, r * 0.3, r * 0.25, 0, 180, Arc2D.OPEN));
        g.draw(new Arc2D.Double(cx + r * 0.2, cy - r * 0.25, r * 0.3, r * 0.25, 0, 180, Arc2D.OPEN));
        g.draw(new Arc2D.Double(cx - r * 0.3, cy - r * 0.05, r * 0.6, r * 0.5, 200, 140, Arc2D.OPEN));
        g.setColor(new Color(255, 140, 140, 120));
        g.fill(new Ellipse2D.Double(cx - r * 0.75, cy + r * 0.05, r * 0.35, r * 0.22));
        g.fill(new Ellipse2D.Double(cx + r * 0.4, cy + r * 0.05, r * 0.35, r * 0.22));
        g.dispose();
    }

    /** Tepenin arkasından bakan hayvan: kafa + tepeye dayanan iki minik pati */
    public static void bakanHayvan(Graphics2D g, String tur, String renkHex, double cx, double tabanY, double boyut) {
        HayvanIkonu ikon = IkonFabrikasi.getir(tur);
        Color govde = Tema.renk(renkHex, new Color(0xD9B58F));
        ikon.ciz(g, cx - boyut / 2, tabanY - boyut * 0.86, boyut, govde);
        double p = boyut * 0.2;
        for (double dx : new double[]{-boyut * 0.22, boyut * 0.22 - p}) {
            Ellipse2D pati = new Ellipse2D.Double(cx + dx, tabanY - p * 0.55, p, p * 0.75);
            g.setColor(govde);
            g.fill(pati);
            g.setColor(CIZGI);
            g.setStroke(new BasicStroke((float) (boyut * 0.022)));
            g.draw(pati);
        }
    }

    // ======================= BÜYÜK SAHNELER =======================

    /**
     * Online randevu portalının üst manzarası: gökyüzü, güneş, bulutlar, tepeler, klinik binası
     * ve tepenin arkasından bakan hayvanlar.
     */
    public static void portalManzarasi(Graphics2D g0, int w, int h) {
        Graphics2D g = (Graphics2D) g0.create();
        Tema.antialias(g);
        g.setPaint(new GradientPaint(0, 0, new Color(0xD7ECFA), 0, h, new Color(0xFFF3E6)));
        g.fillRect(0, 0, w, h);

        gunes(g, w - 90, 52, 26);
        bulut(g, w * 0.48, 26, 40);
        bulut(g, w * 0.70, 58, 30);
        bulut(g, w * 0.30, 70, 24);

        // arka tepe
        Path2D arka = new Path2D.Double();
        arka.moveTo(0, h * 0.78);
        arka.curveTo(w * 0.25, h * 0.55, w * 0.45, h * 0.70, w * 0.62, h * 0.62);
        arka.curveTo(w * 0.80, h * 0.54, w * 0.92, h * 0.60, w, h * 0.58);
        arka.lineTo(w, h); arka.lineTo(0, h); arka.closePath();
        g.setColor(new Color(0xBFE5D6));
        g.fill(arka);

        // klinik binası
        double bina = Math.min(120, w * 0.2);
        klinikBinasi(g, w * 0.78 - bina * 0.1, h * 0.60 - bina * 0.77, bina);

        // ön tepe
        Path2D on = new Path2D.Double();
        on.moveTo(0, h * 0.90);
        on.curveTo(w * 0.30, h * 0.80, w * 0.55, h * 0.98, w * 0.75, h * 0.84);
        on.curveTo(w * 0.88, h * 0.76, w * 0.95, h * 0.82, w, h * 0.80);
        on.lineTo(w, h); on.lineTo(0, h); on.closePath();

        // hayvanlar ön tepenin arkasından bakar (önce hayvan, sonra tepe)
        double tepeY = h * 0.86;
        bakanHayvan(g, "KOPEK", "#E8B54D", w * 0.50, tepeY + 4, 74);
        bakanHayvan(g, "KEDI", "#FFFFFF", w * 0.585, tepeY + 2, 62);
        bakanHayvan(g, "TAVSAN", "#F3E4D2", w * 0.665, tepeY - 2, 58);
        g.setColor(new Color(0xA8D9B5));
        g.fill(on);
        bakanHayvan(g, "KUS", "#FFE066", w * 0.43, h * 0.93, 38);
        bakanHayvan(g, "HAMSTER", "#E8B872", w * 0.735, h * 0.89, 42);

        // çiçekler
        Color[] cicekRenk = {Tema.PEMBE, Color.WHITE, Tema.LAVANTA, Tema.SEFTALI};
        Random r = new Random(7);
        for (int i = 0; i < 16; i++) {
            double x = r.nextDouble() * w;
            if (x > w * 0.40 && x < w * 0.78) continue;
            cicek(g, x, h * 0.90 + r.nextDouble() * h * 0.06, 3.2 + r.nextDouble() * 1.8, cicekRenk[i % 4]);
        }
        // uçuşan kalpler
        kalp(g, w * 0.56, h * 0.36, 14, new Color(246, 166, 193, 200));
        kalp(g, w * 0.62, h * 0.28, 10, new Color(246, 166, 193, 160));
        kalp(g, w * 0.52, h * 0.24, 8, new Color(246, 166, 193, 130));
        g.dispose();
    }

    /** Pati tabelalı sevimli klinik binası */
    public static void klinikBinasi(Graphics2D g, double x, double y, double s) {
        double gw = s, gh = s * 0.78;
        RoundRectangle2D govde = new RoundRectangle2D.Double(x, y + s * 0.28, gw, gh, 14, 14);
        g.setColor(new Color(0xFFFBF5));
        g.fill(govde);
        g.setColor(CIZGI);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(govde);
        // çatı
        Path2D cati = new Path2D.Double();
        cati.moveTo(x - s * 0.1, y + s * 0.34);
        cati.lineTo(x + gw / 2, y);
        cati.lineTo(x + gw + s * 0.1, y + s * 0.34);
        cati.closePath();
        g.setColor(Tema.SEFTALI);
        g.fill(cati);
        g.setColor(CIZGI);
        g.draw(cati);
        // tabela: pati
        Ellipse2D tabela = new Ellipse2D.Double(x + gw / 2 - s * 0.13, y + s * 0.10, s * 0.26, s * 0.26);
        g.setColor(Color.WHITE);
        g.fill(tabela);
        g.setColor(CIZGI);
        g.draw(tabela);
        patiIzi(g, x + gw / 2, y + s * 0.245, s * 0.17, 0, Tema.NANE_KOYU);
        // kapı
        RoundRectangle2D kapi = new RoundRectangle2D.Double(x + gw / 2 - s * 0.14, y + s * 0.62, s * 0.28, s * 0.44, 12, 12);
        g.setColor(Tema.NANE);
        g.fill(kapi);
        g.setColor(CIZGI);
        g.draw(kapi);
        g.fill(new Ellipse2D.Double(x + gw / 2 + s * 0.07, y + s * 0.84, 4, 4));
        // pencereler
        for (double px : new double[]{x + s * 0.09, x + gw - s * 0.29}) {
            RoundRectangle2D p = new RoundRectangle2D.Double(px, y + s * 0.5, s * 0.2, s * 0.2, 8, 8);
            g.setColor(new Color(0xD7ECFA));
            g.fill(p);
            g.setColor(CIZGI);
            g.draw(p);
            g.drawLine((int) (px + s * 0.1), (int) (y + s * 0.5), (int) (px + s * 0.1), (int) (y + s * 0.7));
        }
        // artı işareti
        g.setColor(Tema.KIRMIZI);
        g.fillRoundRect((int) (x + s * 0.80), (int) (y + s * 0.33), (int) (s * 0.06), (int) (s * 0.14), 3, 3);
        g.fillRoundRect((int) (x + s * 0.76), (int) (y + s * 0.37), (int) (s * 0.14), (int) (s * 0.06), 3, 3);
    }

    /** Minderinde kıvrılmış uyuyan kedi + "z z Z" — boş durumlar ve "hekim izinde" mesajı için */
    public static void uyuyanKedi(Graphics2D g0, double x, double y, double s) {
        Graphics2D g = (Graphics2D) g0.create();
        Tema.antialias(g);
        g.translate(x, y);
        g.scale(s / 100.0, s / 100.0);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Color govde = new Color(0xF3C98B);
        Color koyu = new Color(0xE0A95E);
        // minder
        Ellipse2D minder = new Ellipse2D.Double(4, 62, 92, 28);
        g.setColor(Tema.acik(Tema.LAVANTA, 0.35));
        g.fill(minder);
        g.setColor(CIZGI);
        g.draw(minder);
        // gövde
        Ellipse2D beden = new Ellipse2D.Double(22, 40, 64, 40);
        g.setColor(govde);
        g.fill(beden);
        g.setColor(CIZGI);
        g.draw(beden);
        // çizgiler
        g.setColor(koyu);
        g.draw(new Arc2D.Double(50, 42, 14, 20, 60, 80, Arc2D.OPEN));
        g.draw(new Arc2D.Double(62, 44, 14, 20, 60, 80, Arc2D.OPEN));
        // kuyruk
        Path2D kuyruk = new Path2D.Double();
        kuyruk.moveTo(84, 64);
        kuyruk.curveTo(96, 74, 74, 86, 46, 80);
        g.setColor(govde);
        g.setStroke(new BasicStroke(9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(kuyruk);
        // kafa
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D kulak1 = ucgen(16, 48, 20, 30, 32, 42);
        Path2D kulak2 = ucgen(36, 40, 44, 26, 48, 44);
        for (Path2D k : new Path2D[]{kulak1, kulak2}) {
            g.setColor(govde);
            g.fill(k);
            g.setColor(CIZGI);
            g.draw(k);
        }
        Ellipse2D kafa = new Ellipse2D.Double(12, 38, 40, 34);
        g.setColor(govde);
        g.fill(kafa);
        g.setColor(CIZGI);
        g.draw(kafa);
        // kapalı gözler, burun, yanak
        g.draw(new Arc2D.Double(19, 51, 9, 6, 180, 180, Arc2D.OPEN));
        g.draw(new Arc2D.Double(35, 51, 9, 6, 180, 180, Arc2D.OPEN));
        g.setColor(new Color(0xF4A0B0));
        g.fill(ucgen(29, 59, 34, 59, 31.5, 62));
        g.setColor(new Color(255, 140, 150, 110));
        g.fill(new Ellipse2D.Double(15, 58, 8, 5));
        g.fill(new Ellipse2D.Double(40, 58, 8, 5));
        // minik pati
        g.setColor(govde);
        Ellipse2D pati = new Ellipse2D.Double(36, 68, 14, 9);
        g.fill(pati);
        g.setColor(CIZGI);
        g.draw(pati);
        // z z Z
        g.setColor(Tema.LAVANTA.darker());
        g.setFont(new Font(Tema.YAZI_AILESI, Font.BOLD, 10));
        g.drawString("z", 54, 30);
        g.setFont(new Font(Tema.YAZI_AILESI, Font.BOLD, 13));
        g.drawString("z", 62, 20);
        g.setFont(new Font(Tema.YAZI_AILESI, Font.BOLD, 17));
        g.drawString("Z", 72, 8);
        g.dispose();
    }

    /** Konfeti yağmuru (aynı tohum → aynı desen) */
    public static void konfeti(Graphics2D g0, int w, int h, int adet, long tohum) {
        Graphics2D g = (Graphics2D) g0.create();
        Random r = new Random(tohum);
        for (int i = 0; i < adet; i++) {
            g.setColor(Tema.PALET[r.nextInt(Tema.PALET.length)]);
            double x = r.nextDouble() * w, y = r.nextDouble() * h;
            Graphics2D p = (Graphics2D) g.create();
            p.translate(x, y);
            p.rotate(r.nextDouble() * Math.PI);
            if (r.nextBoolean()) p.fill(new RoundRectangle2D.Double(-5, -2.5, 10, 5, 3, 3));
            else p.fill(new Ellipse2D.Double(-3.5, -3.5, 7, 7));
            p.dispose();
        }
        g.dispose();
    }

    /** Büyük onay işareti (nane rengi daire içinde) */
    public static void onayIsareti(Graphics2D g, double cx, double cy, double r) {
        g.setColor(Tema.acik(Tema.NANE, 0.5));
        g.fill(new Ellipse2D.Double(cx - r * 1.25, cy - r * 1.25, r * 2.5, r * 2.5));
        g.setColor(Tema.NANE_KOYU);
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) (r * 0.22), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D t = new Path2D.Double();
        t.moveTo(cx - r * 0.45, cy + r * 0.02);
        t.lineTo(cx - r * 0.1, cy + r * 0.35);
        t.lineTo(cx + r * 0.5, cy - r * 0.3);
        g.draw(t);
    }

    private static Path2D ucgen(double x1, double y1, double x2, double y2, double x3, double y3) {
        Path2D p = new Path2D.Double();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        p.lineTo(x3, y3);
        p.closePath();
        return p;
    }
}
