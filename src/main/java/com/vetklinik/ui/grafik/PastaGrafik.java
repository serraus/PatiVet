package com.vetklinik.ui.grafik;

import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.util.HashMap;
import java.util.Map;

/**
 * KALITIM: Halka (donut) grafik. Dilimler arasında boşluk, fareyle üzerine gelince dilim dışarı çıkar.
 * Açıklamada tür adı varsa (Kedi, Köpek...) sevimli hayvan ikonu çizilir, yoksa renkli kare.
 */
public class PastaGrafik extends GrafikPaneli {

    /** tür adı → {ikon kodu, tüy rengi} */
    private static final Map<String, String[]> TUR_KODLARI = new HashMap<>();
    static {
        TUR_KODLARI.put("Kedi", new String[]{"KEDI", "#F3C98B"});
        TUR_KODLARI.put("Köpek", new String[]{"KOPEK", "#E8B54D"});
        TUR_KODLARI.put("Kuş", new String[]{"KUS", "#7FD18B"});
        TUR_KODLARI.put("Tavşan", new String[]{"TAVSAN", "#F3E4D2"});
        TUR_KODLARI.put("Hamster", new String[]{"HAMSTER", "#E8B872"});
        TUR_KODLARI.put("Kaplumbağa", new String[]{"KAPLUMBAGA", "#6EA34E"});
    }

    private Color[] renkler;       // null → tema paleti
    private String ortaYazi = "toplam";

    public PastaGrafik(String baslik) {
        super(baslik);
    }

    /** Dilim renklerini sabitler (ör. sağlık durumları kendi renginde) */
    public PastaGrafik renkler(Color... r) {
        this.renkler = r;
        return this;
    }

    public PastaGrafik ortaYazi(String y) {
        this.ortaYazi = y;
        return this;
    }

    private Color dilimRengi(int i) {
        return renkler != null && i < renkler.length ? renkler[i] : renk(i);
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        double toplam = veri.values().stream().mapToDouble(Double::doubleValue).sum();
        int cap = Math.min(alan.height - 16, (int) (alan.width * 0.46));
        int x = alan.x + 14, y = alan.y + (alan.height - cap) / 2;
        double mx = x + cap / 2.0, my = y + cap / 2.0;

        double baslangic = 90;
        int i = 0;
        for (Map.Entry<String, Double> e : veri.entrySet()) {
            double aci = e.getValue() / toplam * 360;
            if (aci > 0) {
                double orta = Math.toRadians(baslangic - aci / 2);
                double kay = i == vurgulu ? 7 : 0;      // vurgulanan dilim dışarı kayar
                double dx = Math.cos(orta) * kay, dy = -Math.sin(orta) * kay;
                Arc2D dilim = new Arc2D.Double(x + dx, y + dy, cap, cap, baslangic, -aci, Arc2D.PIE);
                g.setColor(dilimRengi(i));
                g.fill(dilim);
                g.setColor(Tema.KART);
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(dilim);
                bolgeEkle(dilim, "<b>" + e.getKey() + "</b><br>" + e.getValue().intValue() + " adet · %"
                        + Math.round(e.getValue() * 100 / toplam), i);
            }
            baslangic -= aci;
            i++;
        }
        // ortadaki delik → halka
        double delik = cap * 0.56;
        g.setColor(Tema.KART);
        g.fill(new Ellipse2D.Double(mx - delik / 2, my - delik / 2, delik, delik));
        g.setColor(Tema.acik(Tema.CIZGI, 0.3));
        g.fill(new Ellipse2D.Double(mx - delik / 2 + 6, my - delik / 2 + 6, delik - 12, delik - 12));

        String ust, alt;
        if (vurgulu >= 0 && vurgulu < veri.size()) {
            Map.Entry<String, Double> e = veri.entrySet().stream().skip(vurgulu).findFirst().orElseThrow();
            ust = "%" + Math.round(e.getValue() * 100 / toplam);
            alt = e.getKey();
        } else {
            ust = String.valueOf((int) toplam);
            alt = ortaYazi;
        }
        Illustrasyon.patiIzi(g, mx, my - cap * 0.13, cap * 0.09, 0, Tema.acik(Tema.SEFTALI, 0.2));
        g.setColor(Tema.METIN);
        g.setFont(Tema.DEV.deriveFont((float) Math.max(16, cap * 0.13)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(ust, (int) (mx - fm.stringWidth(ust) / 2.0), (int) (my + cap * 0.06));
        g.setFont(Tema.KUCUK);
        g.setColor(Tema.SOLUK);
        alt = alt.length() > 14 ? alt.substring(0, 13) + "…" : alt;
        g.drawString(alt, (int) (mx - g.getFontMetrics().stringWidth(alt) / 2.0), (int) (my + cap * 0.17));

        // açıklamalar: ikon + ad + sayı + yüzde çubuğu
        int lx = x + cap + 26, lw = alan.x + alan.width - lx - 6;
        int satir = Math.min(34, Math.max(24, (alan.height - 4) / Math.max(1, veri.size())));
        int ly = alan.y + Math.max(4, (alan.height - satir * veri.size()) / 2);
        i = 0;
        for (Map.Entry<String, Double> e : veri.entrySet()) {
            Color c = dilimRengi(i);
            String[] kod = TUR_KODLARI.get(e.getKey());
            int ik = Math.min(22, satir - 6);
            if (kod != null) {
                g.drawImage(IkonFabrikasi.resim(kod[0], kod[1], ik), lx, ly + (satir - ik) / 2 - 2, null);
            } else {
                g.setColor(c);
                g.fillRoundRect(lx + 3, ly + satir / 2 - 9, 15, 15, 7, 7);
            }
            g.setFont(i == vurgulu ? Tema.KALIN : Tema.NORMAL);
            g.setColor(Tema.METIN);
            g.drawString(e.getKey(), lx + ik + 8, ly + satir / 2 + 1);
            String sayi = e.getValue().intValue() + "";
            g.setFont(Tema.KALIN);
            g.drawString(sayi, lx + lw - g.getFontMetrics().stringWidth(sayi), ly + satir / 2 + 1);
            // ince yüzde çubuğu
            int bx = lx + ik + 8, bw = Math.max(10, lw - ik - 8);
            g.setColor(Tema.acik(Tema.CIZGI, 0.3));
            g.fillRoundRect(bx, ly + satir / 2 + 5, bw, 4, 4, 4);
            g.setColor(c);
            g.fillRoundRect(bx, ly + satir / 2 + 5, (int) Math.max(4, bw * e.getValue() / toplam), 4, 4, 4);
            bolgeEkle(new Rectangle(lx, ly, lw, satir), "<b>" + e.getKey() + "</b><br>" + sayi + " adet · %"
                    + Math.round(e.getValue() * 100 / toplam), i);
            ly += satir;
            i++;
        }
    }
}
