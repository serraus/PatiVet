package com.vetklinik.ui.grafik;

import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.function.Function;

/**
 * KALITIM: Üstü yuvarlak, renk geçişli dikey çubuk grafik.
 * Eksen çizgileri, en yüksek çubukta minik pati, fareyle üzerine gelince değer balonu.
 */
public class CubukGrafik extends GrafikPaneli {

    private final Function<Double, String> etiketBicimi;   // değerin nasıl yazılacağı (lambda)
    private final Color renk;
    private final boolean sonuncuyuVurgula;

    /** AŞIRI YÜKLENMİŞ KURUCULAR (constructor overloading) */
    public CubukGrafik(String baslik, Color renk, Function<Double, String> etiketBicimi) {
        this(baslik, renk, etiketBicimi, false);
    }

    public CubukGrafik(String baslik, Color renk, Function<Double, String> etiketBicimi, boolean sonuncuyuVurgula) {
        super(baslik);
        this.renk = renk;
        this.etiketBicimi = etiketBicimi;
        this.sonuncuyuVurgula = sonuncuyuVurgula;
        vurguRengi(renk);
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        double gercekMaks = veri.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        double maks = guzelMaks(gercekMaks);
        boolean tamSayi = veri.values().stream().allMatch(d -> d == Math.rint(d));
        if (tamSayi) maks = Math.max(4, Math.ceil(maks / 4) * 4);   // eksende 0,1,1,2 gibi tekrar olmasın
        int n = veri.size();
        int sol = alan.x + 44, sag = alan.x + alan.width - 6;
        int ust = alan.y + 26, taban = alan.y + alan.height - 24;
        int yukseklik = taban - ust;

        // yatay yardımcı çizgiler + eksen değerleri
        g.setFont(Tema.KUCUK);
        FontMetrics fm = g.getFontMetrics();
        for (int k = 0; k <= 4; k++) {
            int y = taban - k * yukseklik / 4;
            if (k > 0) kesikCizgi(g, sol, sag, y);
            String d = etiketBicimi.apply(maks * k / 4);
            g.setColor(Tema.SOLUK);
            g.drawString(d, sol - 8 - fm.stringWidth(d), y + 4);
        }
        g.setColor(Tema.CIZGI);
        g.drawLine(sol, taban, sag, taban);

        int aralik = (sag - sol) / n;
        int genislik = Math.min(48, (int) (aralik * 0.58));
        int i = 0;
        for (Map.Entry<String, Double> e : veri.entrySet()) {
            int h = (int) (e.getValue() / maks * yukseklik);
            int x = sol + i * aralik + (aralik - genislik) / 2;
            boolean vurgu = i == vurgulu || (sonuncuyuVurgula && i == n - 1 && vurgulu < 0);
            Color c = vurgu ? Tema.koyu(renk, 0.12) : renk;

            // sadece üst köşeleri yuvarlak çubuk
            Area cubuk = new Area(new RoundRectangle2D.Double(x, taban - h, genislik, Math.max(h, 4), 16, 16));
            if (h > 10) cubuk.add(new Area(new Rectangle2D.Double(x, taban - h / 2.0, genislik, h / 2.0)));
            g.setPaint(new GradientPaint(0, taban - h, c, 0, taban, Tema.acik(c, 0.45)));
            g.fill(cubuk);
            // parlama
            g.setColor(new Color(255, 255, 255, 70));
            g.fillRoundRect(x + 5, taban - h + 5, 5, Math.max(0, h - 14), 5, 5);

            bolgeEkle(new Rectangle(x - 4, ust - 20, genislik + 8, taban - ust + 20),
                    "<b>" + e.getKey() + "</b><br>" + etiketBicimi.apply(e.getValue()));

            String deger = etiketBicimi.apply(e.getValue());
            if (vurgu) {
                balon(g, deger, x + genislik / 2, taban - h, Tema.koyu(renk, 0.3));
            } else {
                g.setFont(Tema.KALIN.deriveFont(11f));
                g.setColor(Tema.METIN);
                g.drawString(deger, x + genislik / 2 - g.getFontMetrics().stringWidth(deger) / 2, taban - h - 6);
            }
            if (e.getValue() == gercekMaks && gercekMaks > 0 && !vurgu) {   // en yüksek çubuğa pati
                Illustrasyon.patiIzi(g, x + genislik / 2.0, taban - h - 26, 13, 0, Tema.koyu(renk, 0.25));
            }
            g.setFont(Tema.KUCUK);
            String ad = e.getKey().length() > 12 ? e.getKey().substring(0, 11) + "…" : e.getKey();
            g.setColor(i == vurgulu ? Tema.METIN : Tema.SOLUK);
            g.drawString(ad, x + genislik / 2 - g.getFontMetrics().stringWidth(ad) / 2, taban + 17);
            i++;
        }
    }
}
