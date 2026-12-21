package com.vetklinik.ui.grafik;

import com.vetklinik.model.CalismaSaati;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * KALITIM: Hekimlerin haftalık çalışma çizelgesi.
 * Sütunlar haftanın günleri, dikey eksen saat (08:00–18:00); her hekim kendi renginde bir kapsül.
 * Öğle arası taralı, bugünün sütunu vurgulu, bu haftaki izinler soluk gösterilir.
 */
public class HaftalikPlanGrafik extends GrafikPaneli {

    private static final String[] GUNLER = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"};
    private static final int BAS_SAAT = 8, BIT_SAAT = 18;

    private List<Veteriner> hekimler = new ArrayList<>();
    private Map<Integer, Map<DayOfWeek, CalismaSaati>> planlar = new HashMap<>();
    private Set<String> izinler = new HashSet<>();   // "hekimId|gün" (bu hafta)

    public HaftalikPlanGrafik(String baslik) {
        super(baslik);
        vurguRengi(Tema.GOK);
        setPreferredSize(new Dimension(600, 330));
    }

    public void setVeri(List<Veteriner> hekimler, Map<Integer, Map<DayOfWeek, CalismaSaati>> planlar, Set<String> izinler) {
        this.hekimler = hekimler;
        this.planlar = planlar;
        this.izinler = izinler;
        vurgulu = -1;
        repaint();
    }

    @Override
    protected boolean veriYok() {
        return hekimler.isEmpty();
    }

    private double yHesapla(LocalTime t, int ust, int alt) {
        double saat = t.getHour() + t.getMinute() / 60.0;
        return ust + (saat - BAS_SAAT) / (BIT_SAAT - BAS_SAAT) * (alt - ust);
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        int lejantH = 34;
        int sol = alan.x + 42, sag = alan.x + alan.width - 6;
        int ust = alan.y + 24, alt = alan.y + alan.height - lejantH - 6;
        int sutunW = (sag - sol) / 7;
        int bugun = LocalDate.now().getDayOfWeek().getValue() - 1;

        // bugünün sütunu
        g.setColor(Tema.acik(Tema.LIMON, 0.75));
        g.fillRoundRect(sol + bugun * sutunW + 2, alan.y, sutunW - 4, alt - alan.y + 6, 14, 14);

        // saat çizgileri
        g.setFont(Tema.KUCUK);
        for (int s = BAS_SAAT; s <= BIT_SAAT; s += 2) {
            int y = (int) yHesapla(LocalTime.of(s, 0), ust, alt);
            kesikCizgi(g, sol, sag, y);
            g.setColor(Tema.SOLUK);
            g.drawString(String.format("%02d:00", s), alan.x + 2, y + 4);
        }
        // öğle arası şeridi
        int o1 = (int) yHesapla(LocalTime.NOON, ust, alt), o2 = (int) yHesapla(LocalTime.of(13, 0), ust, alt);
        g.setColor(new Color(240, 226, 214, 110));
        g.fillRect(sol, o1, sag - sol, o2 - o1);

        // gün başlıkları
        for (int d = 0; d < 7; d++) {
            g.setFont(d == bugun ? Tema.KALIN : Tema.NORMAL);
            g.setColor(d == bugun ? Tema.METIN : Tema.SOLUK);
            String ad = d == bugun ? GUNLER[d] + " •" : GUNLER[d];
            g.drawString(ad, sol + d * sutunW + sutunW / 2 - g.getFontMetrics().stringWidth(ad) / 2, alan.y + 14);
        }

        // kapsüller
        int n = hekimler.size();
        int ic = 6;
        double kw = Math.min(18, (sutunW - ic * 2.0) / Math.max(1, n) - 3);
        for (int d = 0; d < 7; d++) {
            DayOfWeek gun = DayOfWeek.of(d + 1);
            double x0 = sol + d * sutunW + (sutunW - n * (kw + 3)) / 2.0;
            for (int h = 0; h < n; h++) {
                Veteriner v = hekimler.get(h);
                CalismaSaati cs = planlar.getOrDefault(v.getId(), Map.of()).get(gun);
                if (cs == null) continue;
                Color renk = Tema.renk(v.getRenk(), Tema.NANE);
                boolean izinli = izinler.contains(v.getId() + "|" + gun);
                boolean vurgu = vurgulu == h;
                double x = x0 + h * (kw + 3);
                double y1 = yHesapla(cs.baslangic(), ust, alt), y2 = yHesapla(cs.bitis(), ust, alt);
                RoundRectangle2D k = new RoundRectangle2D.Double(x, y1, kw, y2 - y1, kw, kw);
                if (izinli) {
                    g.setColor(new Color(renk.getRed(), renk.getGreen(), renk.getBlue(), 60));
                    g.fill(k);
                    g.setColor(renk);
                    g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{3f, 3f}, 0));
                    g.draw(k);
                } else {
                    g.setPaint(new GradientPaint(0, (float) y1, Tema.acik(renk, 0.15), 0, (float) y2, renk));
                    g.fill(k);
                    if (vurgu || vurgulu < 0) {
                        g.setColor(new Color(255, 255, 255, 110));
                        g.fill(new RoundRectangle2D.Double(x + kw * 0.25, y1 + 4, kw * 0.2, Math.max(0, y2 - y1 - 10), 4, 4));
                    }
                    if (vurgulu >= 0 && !vurgu) {      // diğerleri soluklaşsın
                        g.setColor(new Color(255, 255, 255, 150));
                        g.fill(k);
                    }
                }
                bolgeEkle(k, "<b>" + v.getKisaAd() + "</b><br>" + cs.gunAdi() + "  " + cs.baslangic() + " – " + cs.bitis()
                        + (izinli ? "<br><i>Bu hafta izinli</i>" : ""), h);
            }
        }

        // lejant: avatar + isim
        int lx = sol, ly = alt + 12;
        g.setFont(Tema.KUCUK);
        for (int h = 0; h < n; h++) {
            Veteriner v = hekimler.get(h);
            String ad = v.getKisaAd();
            int w = 26 + g.getFontMetrics().stringWidth(ad) + 18;
            if (h == vurgulu) {
                g.setColor(Tema.acik(Tema.renk(v.getRenk(), Tema.NANE), 0.7));
                g.fillRoundRect(lx - 4, ly - 2, w - 8, 26, 22, 22);
            }
            g.drawImage(HekimAvatari.resim(v.getId(), v.getRenk(), 22), lx, ly, null);
            g.setColor(Tema.METIN);
            g.drawString(ad, lx + 26, ly + 15);
            bolgeEkle(new Rectangle(lx - 4, ly - 2, w - 8, 26), "<b>" + ad + "</b><br>" + v.getUzmanlik(), h);
            lx += w;
        }
    }
}
