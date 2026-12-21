package com.vetklinik.ui.grafik;

import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SOYUT SINIF + ŞABLON METOT: Tüm grafikler için ortak başlık, veri, boş durum çizimi
 * ve fareyle üzerine gelince vurgulama / ipucu (tooltip) altyapısı.
 * Alt sınıflar sadece grafikCiz(...) metodunu yazar ve tıklanabilir bölgelerini bolgeEkle(...) ile bildirir.
 */
public abstract class GrafikPaneli extends JComponent {

    protected final String baslik;
    protected String aciklama;                       // başlığın altındaki küçük yazı (isteğe bağlı)
    protected Map<String, Double> veri = new LinkedHashMap<>();
    protected int vurgulu = -1;                      // fare hangi parçanın üzerinde?
    private Color vurguRengi = Tema.NANE;

    /** İÇ SINIF: ekrandaki bir parçanın şekli ve ipucu metni */
    private static final class Bolge {
        final Shape sekil;
        final String ipucu;
        final int anahtar;     // vurgulanacak parçanın numarası
        Bolge(Shape sekil, String ipucu, int anahtar) { this.sekil = sekil; this.ipucu = ipucu; this.anahtar = anahtar; }
    }

    private final List<Bolge> bolgeler = new ArrayList<>();

    protected GrafikPaneli(String baslik) {
        this.baslik = baslik;
        setPreferredSize(new Dimension(360, 260));
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter fare = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = bolgeBul(e.getPoint());
                if (i != vurgulu) {
                    vurgulu = i;
                    setCursor(Cursor.getPredefinedCursor(i >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                vurgulu = -1;
                repaint();
            }
        };
        addMouseMotionListener(fare);
        addMouseListener(fare);
    }

    public void setVeri(Map<String, Double> veri) {
        this.veri = veri;
        vurgulu = -1;
        repaint();
    }

    public GrafikPaneli aciklamaEkle(String a) {
        this.aciklama = a;
        return this;
    }

    public GrafikPaneli vurguRengi(Color c) {
        this.vurguRengi = c;
        return this;
    }

    /** Grafiğin kendisi – alt sınıflar yazar */
    protected abstract void grafikCiz(Graphics2D g, Rectangle alan);

    /** Gösterilecek veri yok mu? Farklı veri tutan grafikler bu metodu ezer. */
    protected boolean veriYok() {
        return veri.isEmpty() || veri.values().stream().allMatch(d -> d == 0);   // STREAM
    }

    /** Alt sınıflar her parça için çağırır: fare üstüne gelince ipucu gösterilir ve parça vurgulanır */
    protected void bolgeEkle(Shape s, String ipucu) {
        bolgeEkle(s, ipucu, bolgeler.size());
    }

    /** AŞIRI YÜKLEME: aynı parçaya ait birden çok bölge (dilim + açıklama satırı) aynı anahtarı kullanır */
    protected void bolgeEkle(Shape s, String ipucu, int anahtar) {
        bolgeler.add(new Bolge(s, ipucu, anahtar));
    }

    private Bolge bolge(Point p) {
        for (int i = bolgeler.size() - 1; i >= 0; i--) {
            if (bolgeler.get(i).sekil.contains(p)) return bolgeler.get(i);
        }
        return null;
    }

    private int bolgeBul(Point p) {
        Bolge b = bolge(p);
        return b == null ? -1 : b.anahtar;
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        Bolge b = bolge(e.getPoint());
        return b == null ? null : "<html><div style='padding:3px'>" + b.ipucu + "</div></html>";
    }

    @Override
    protected final void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        bolgeler.clear();

        // başlık: renkli minik pati + yazı
        Illustrasyon.patiIzi(g2, 12, 15, 15, -12, vurguRengi);
        g2.setFont(Tema.ALT_BASLIK);
        g2.setColor(Tema.METIN);
        g2.drawString(baslik, 26, 20);
        int ust = 34;
        if (aciklama != null) {
            g2.setFont(Tema.KUCUK);
            g2.setColor(Tema.SOLUK);
            g2.drawString(aciklama, 26, 36);
            ust = 46;
        }

        Rectangle alan = new Rectangle(4, ust, getWidth() - 8, getHeight() - ust - 6);
        if (veriYok()) {
            double s = Math.min(110, alan.height * 0.7);
            Illustrasyon.uyuyanKedi(g2, alan.x + alan.width / 2.0 - s / 2, alan.y + alan.height / 2.0 - s * 0.62, s);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.SOLUK);
            String m = "Henüz veri yok";
            g2.drawString(m, alan.x + alan.width / 2 - g2.getFontMetrics().stringWidth(m) / 2,
                    (int) (alan.y + alan.height / 2.0 + s * 0.48));
        } else {
            grafikCiz(g2, alan);
        }
        g2.dispose();
    }

    protected static Color renk(int i) {
        return Tema.PALET[i % Tema.PALET.length];
    }

    /** Değer balonu: yuvarlak köşeli küçük kutu içinde yazı (altında minik üçgen) */
    protected static void balon(Graphics2D g, String yazi, int cx, int altY, Color renk) {
        g.setFont(Tema.KALIN.deriveFont(11f));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(yazi) + 14, h = 20;
        int x = cx - w / 2, y = altY - h - 6;
        g.setColor(new Color(0, 0, 0, 25));
        g.fillRoundRect(x + 1, y + 2, w, h, 10, 10);
        g.setColor(renk);
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.fillPolygon(new int[]{cx - 5, cx + 5, cx}, new int[]{y + h - 1, y + h - 1, y + h + 5}, 3);
        g.setColor(Color.WHITE);
        g.drawString(yazi, x + 7, y + 14);
    }

    /** Kesikli yatay yardımcı çizgi */
    protected static void kesikCizgi(Graphics2D g, int x1, int x2, int y) {
        Stroke eski = g.getStroke();
        g.setColor(Tema.CIZGI);
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 5f}, 0f));
        g.drawLine(x1, y, x2, y);
        g.setStroke(eski);
    }

    /** Ekseni güzel sayıya yuvarlar: 873 → 1000, 37 → 40 */
    protected static double guzelMaks(double max) {
        if (max <= 0) return 1;
        double us = Math.pow(10, Math.floor(Math.log10(max)));
        for (double k : new double[]{1, 1.2, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10}) {
            if (k * us >= max) return k * us;
        }
        return 10 * us;
    }
}
