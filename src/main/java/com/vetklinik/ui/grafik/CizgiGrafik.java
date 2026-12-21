package com.vetklinik.ui.grafik;

import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

/** KALITIM: Yumuşak eğrili (Catmull-Rom) çizgi grafik: hasta kilo takibi, aylık muayene sayısı */
public class CizgiGrafik extends GrafikPaneli {

    private final String birim;
    private Color renk = Tema.NANE_KOYU;

    public CizgiGrafik(String baslik, String birim) {
        super(baslik);
        this.birim = birim;
    }

    public CizgiGrafik renk(Color c) {
        this.renk = c;
        vurguRengi(c);
        return this;
    }

    private String yaz(double d) {
        return (d == Math.rint(d) && Math.abs(d) >= 1 ? String.valueOf((long) d) : String.format("%.1f", d))
                + (birim.isEmpty() ? "" : " " + birim);
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        List<Double> degerler = new ArrayList<>(veri.values());
        List<String> etiketler = new ArrayList<>(veri.keySet());
        double min = degerler.stream().mapToDouble(d -> d).min().orElse(0);
        double max = degerler.stream().mapToDouble(d -> d).max().orElse(1);
        double pay = Math.max((max - min) * 0.3, max * 0.08 + 0.01);
        min = Math.max(0, min - pay);
        max = max + pay;

        int sol = alan.x + 26, sag = alan.x + alan.width - 26;
        int ust = alan.y + 24, alt = alan.y + alan.height - 26;
        int n = degerler.size();

        for (int k = 1; k <= 3; k++) kesikCizgi(g, sol - 10, sag + 10, alt - k * (alt - ust) / 3);
        g.setColor(Tema.CIZGI);
        g.drawLine(sol - 10, alt, sag + 10, alt);

        Point2D[] p = new Point2D[n];
        for (int i = 0; i < n; i++) {
            double x = n == 1 ? (sol + sag) / 2.0 : sol + i * (sag - sol) / (double) (n - 1);
            double y = alt - (degerler.get(i) - min) / (max - min) * (alt - ust);
            p[i] = new Point2D.Double(x, y);
        }

        // Catmull-Rom → kübik Bezier: noktalardan geçen yumuşak eğri
        Path2D egri = new Path2D.Double();
        egri.moveTo(p[0].getX(), p[0].getY());
        for (int i = 0; i < n - 1; i++) {
            Point2D p0 = p[Math.max(0, i - 1)], p1 = p[i], p2 = p[i + 1], p3 = p[Math.min(n - 1, i + 2)];
            egri.curveTo(p1.getX() + (p2.getX() - p0.getX()) / 6, p1.getY() + (p2.getY() - p0.getY()) / 6,
                    p2.getX() - (p3.getX() - p1.getX()) / 6, p2.getY() - (p3.getY() - p1.getY()) / 6,
                    p2.getX(), p2.getY());
        }
        Path2D dolgu = new Path2D.Double(egri);
        dolgu.lineTo(p[n - 1].getX(), alt);
        dolgu.lineTo(p[0].getX(), alt);
        dolgu.closePath();
        g.setPaint(new GradientPaint(0, ust, Tema.acik(renk, 0.55), 0, alt, Tema.acik(renk, 0.95)));
        g.fill(dolgu);
        g.setColor(renk);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(egri);

        for (int i = 0; i < n; i++) {
            double x = p[i].getX(), y = p[i].getY();
            boolean v = i == vurgulu;
            double r = v ? 8 : 6;
            if (v) {
                g.setColor(Tema.acik(renk, 0.6));
                g.setStroke(new BasicStroke(1f));
                g.drawLine((int) x, (int) y, (int) x, alt);
            }
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
            g.setColor(renk);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
            bolgeEkle(new Rectangle((int) x - 16, ust - 20, 32, alt - ust + 30),
                    "<b>" + etiketler.get(i) + "</b><br>" + yaz(degerler.get(i)));
            if (v) {
                balon(g, yaz(degerler.get(i)), (int) x, (int) (y - r), Tema.koyu(renk, 0.15));
            } else if (n <= 8) {
                g.setFont(Tema.KALIN.deriveFont(11f));
                g.setColor(Tema.METIN);
                String d = yaz(degerler.get(i));
                g.drawString(d, (int) x - g.getFontMetrics().stringWidth(d) / 2, (int) (y - 12));
            }
            g.setFont(Tema.KUCUK);
            g.setColor(v ? Tema.METIN : Tema.SOLUK);
            String e = etiketler.get(i);
            g.drawString(e, (int) x - g.getFontMetrics().stringWidth(e) / 2, alt + 18);
        }
    }
}
