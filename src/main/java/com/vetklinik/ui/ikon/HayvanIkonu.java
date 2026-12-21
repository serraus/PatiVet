package com.vetklinik.ui.ikon;

import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * SOYUT SINIF + ŞABLON METOT (Template Method) tasarım deseni.
 *
 * ciz(...) metodu ortak hazırlığı yapar (kenar yumuşatma, ölçekleme, renk tonları),
 * asıl çizimi alt sınıfların yazdığı cizim(...) metoduna bırakır.
 * Her tür (Kedi, Köpek, Kuş ...) kendi sevimli yüzünü çizer → ÇOK BİÇİMLİLİK.
 *
 * Alt sınıflar 100x100'lük sanal bir tuval üzerinde çizer; boyut ne olursa olsun ölçeklenir.
 */
public abstract class HayvanIkonu {

    protected static final Color CIZGI = new Color(0x5A4636);
    protected static final Color GOZ = new Color(0x2E2420);
    protected static final Color PEMBE = new Color(0xF4A0B0);
    protected static final Color YANAK = new Color(255, 140, 150, 110);

    protected Color govde;
    protected Color koyuTon;
    protected Color acikTon;

    /** Türün adı (ör. "Kedi") */
    public abstract String getTurAdi();

    /** Ikon arka planındaki pastel daire rengi */
    public abstract Color arkaPlanRengi();

    /** Alt sınıfların 0..100 koordinatlarında yaptığı çizim */
    protected abstract void cizim(Graphics2D g);

    /** ŞABLON METOT: final → alt sınıflar değiştiremez. */
    public final void ciz(Graphics2D g, double x, double y, double boyut, Color govdeRengi) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        g2.translate(x, y);
        g2.scale(boyut / 100.0, boyut / 100.0);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        this.govde = govdeRengi;
        this.koyuTon = Tema.koyu(govdeRengi, 0.18);
        this.acikTon = Tema.acik(govdeRengi, 0.55);
        cizim(g2);
        g2.dispose();
    }

    // ------------- Alt sınıfların kullandığı yardımcılar -------------

    /** Şekli doldurur ve kahverengi kontur çizer */
    protected void doldur(Graphics2D g, Shape s, Color c) {
        g.setColor(c);
        g.fill(s);
        g.setColor(CIZGI);
        g.draw(s);
    }

    protected void dolduKonturSuz(Graphics2D g, Shape s, Color c) {
        g.setColor(c);
        g.fill(s);
    }

    protected static Ellipse2D elips(double x, double y, double w, double h) {
        return new Ellipse2D.Double(x, y, w, h);
    }

    /** Merkezine göre döndürülmüş elips */
    protected static Shape donukElips(double x, double y, double w, double h, double derece) {
        AffineTransform t = AffineTransform.getRotateInstance(Math.toRadians(derece), x + w / 2, y + h / 2);
        return t.createTransformedShape(elips(x, y, w, h));
    }

    protected static Path2D ucgen(double x1, double y1, double x2, double y2, double x3, double y3) {
        Path2D p = new Path2D.Double();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        p.lineTo(x3, y3);
        p.closePath();
        return p;
    }

    /** Parlak noktalı sevimli göz */
    protected void goz(Graphics2D g, double cx, double cy, double r) {
        g.setColor(GOZ);
        g.fill(elips(cx - r, cy - r * 1.2, r * 2, r * 2.4));
        g.setColor(Color.WHITE);
        g.fill(elips(cx - r * 0.55, cy - r * 0.85, r * 0.8, r * 0.8));
        g.fill(elips(cx + r * 0.15, cy + r * 0.25, r * 0.4, r * 0.4));
    }

    protected void yanaklar(Graphics2D g, double solX, double sagX, double y, double w, double h) {
        g.setColor(YANAK);
        g.fill(elips(solX - w / 2, y - h / 2, w, h));
        g.fill(elips(sagX - w / 2, y - h / 2, w, h));
    }

    /** "w" şeklinde gülümseyen ağız */
    protected void gulumseme(Graphics2D g, double cx, double y, double genislik) {
        Path2D p = new Path2D.Double();
        double y0 = y;
        p.moveTo(cx - genislik, y0);
        p.quadTo(cx - genislik / 2, y0 + genislik * 0.9, cx, y0);
        p.quadTo(cx + genislik / 2, y0 + genislik * 0.9, cx + genislik, y0);
        g.setColor(CIZGI);
        g.draw(p);
    }
}
