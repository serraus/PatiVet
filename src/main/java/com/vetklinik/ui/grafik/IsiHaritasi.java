package com.vetklinik.ui.grafik;

import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * KALITIM: Haftanın günleri × saatler ısı haritası ("klinik en çok ne zaman yoğun?").
 * Hücre rengi kremden mercana doğru koyulaşır. Veri 2 boyutlu DİZİ olarak tutulur.
 */
public class IsiHaritasi extends GrafikPaneli {

    private static final String[] GUNLER = {"Pzt", "Sal", "Çar", "Per", "Cum", "Cmt"};
    private static final String[] GUN_TAM = {"Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};
    private static final Color[] SKALA = {new Color(0xFFF6EC), new Color(0xFFD9C4), new Color(0xFFB39E), new Color(0xF4846E)};

    private int[][] matris = new int[6][10];

    public IsiHaritasi(String baslik) {
        super(baslik);
        vurguRengi(Tema.SEFTALI);
    }

    public void setMatris(int[][] m) {
        this.matris = m;
        repaint();
    }

    @Override
    protected boolean veriYok() {
        for (int[] satir : matris) for (int v : satir) if (v > 0) return false;
        return true;
    }

    /** 0..1 arası oranı renk skalasında karşılık gelen renge çevirir (doğrusal ara değer) */
    static Color skala(double t) {
        t = Math.max(0, Math.min(1, t)) * (SKALA.length - 1);
        int i = Math.min((int) t, SKALA.length - 2);
        double f = t - i;
        Color a = SKALA[i], b = SKALA[i + 1];
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * f),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * f),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * f));
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        int max = 1;
        for (int[] s : matris) for (int v : s) max = Math.max(max, v);
        int satirSay = matris.length, sutunSay = matris[0].length;
        int sol = alan.x + 40, ust = alan.y + 6;
        int lejant = 26;
        int hucreW = (alan.width - 48) / sutunSay;
        int hucreH = Math.min(34, (alan.height - 24 - lejant) / satirSay);
        int bosluk = 4;

        g.setFont(Tema.KUCUK);
        for (int r = 0; r < satirSay; r++) {
            g.setColor(Tema.SOLUK);
            g.drawString(GUNLER[r], alan.x + 6, ust + r * hucreH + hucreH / 2 + 4);
            for (int c = 0; c < sutunSay; c++) {
                int v = matris[r][c];
                int x = sol + c * hucreW, y = ust + r * hucreH;
                boolean vurgu = vurgulu == r * sutunSay + c;
                RoundRectangle2D h = new RoundRectangle2D.Double(x + bosluk / 2.0, y + bosluk / 2.0,
                        hucreW - bosluk, hucreH - bosluk, 10, 10);
                g.setColor(v == 0 ? new Color(0xFBF4EC) : skala((double) v / max));
                g.fill(h);
                if (vurgu) {
                    g.setColor(Tema.koyu(Tema.SEFTALI, 0.3));
                    g.setStroke(new BasicStroke(2f));
                    g.draw(h);
                }
                if (v > 0) {
                    g.setFont(Tema.KALIN.deriveFont(11f));
                    g.setColor(v >= max * 0.7 ? Color.WHITE : Tema.METIN);
                    String s = String.valueOf(v);
                    g.drawString(s, x + hucreW / 2 - g.getFontMetrics().stringWidth(s) / 2, y + hucreH / 2 + 4);
                    if (v == max) Illustrasyon.patiIzi(g, x + hucreW - 9, y + 10, 8, 15, new Color(255, 255, 255, 200));
                }
                bolgeEkle(h, "<b>" + GUN_TAM[r] + " " + String.format("%02d:00", 9 + c) + "</b><br>" + v + " randevu",
                        r * sutunSay + c);
            }
        }
        // saat etiketleri
        g.setFont(Tema.KUCUK);
        g.setColor(Tema.SOLUK);
        int altY = ust + satirSay * hucreH + 14;
        for (int c = 0; c < sutunSay; c += 1) {
            String s = String.format("%02d", 9 + c);
            g.drawString(s, sol + c * hucreW + hucreW / 2 - g.getFontMetrics().stringWidth(s) / 2, altY);
        }
        // renk lejantı
        int ly = altY + 10, lx = sol, lw = Math.min(180, hucreW * 5);
        g.drawString("Sakin", lx, ly + 11);
        int bx = lx + 40;
        for (int i = 0; i < lw; i++) {
            g.setColor(skala(i / (double) lw));
            g.fillRect(bx + i, ly + 2, 1, 10);
        }
        g.setColor(Tema.SOLUK);
        g.drawString("Yoğun", bx + lw + 8, ly + 11);
    }
}
