package com.vetklinik.ui.bilesen;

import com.vetklinik.model.Basari;
import com.vetklinik.model.Enumlar.BasariTuru;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Hekimin başarılarını dikey bir ZAMAN ÇİZELGESİ olarak çizer:
 * solda yıl balonu, ortada noktalı çizgi ve türüne göre küçük rozet (madalya, sertifika, kep, kitap, mikrofon),
 * sağda başlık ve açıklama. Yükseklik madde sayısına göre büyür (kaydırma çubuğu içinde kullanılır).
 */
public class BasariZamanCizelgesi extends JComponent implements Scrollable {

    private static final int SATIR = 64;
    private List<Basari> basarilar = new ArrayList<>();

    public BasariZamanCizelgesi() {
        setOpaque(false);
    }

    public void setBasarilar(List<Basari> l) {
        basarilar = new ArrayList<>(l);
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(360, Math.max(110, basarilar.size() * SATIR + 16));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        if (basarilar.isEmpty()) {
            g2.setColor(Tema.SOLUK);
            g2.setFont(Tema.NORMAL);
            g2.drawString("Henüz başarı eklenmemiş.", 12, 40);
            g2.dispose();
            return;
        }
        int cizgiX = 86;
        g2.setColor(Tema.CIZGI);
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 7f}, 0));
        g2.drawLine(cizgiX, 24, cizgiX, 24 + (basarilar.size() - 1) * SATIR);
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < basarilar.size(); i++) {
            Basari b = basarilar.get(i);
            int y = 8 + i * SATIR;
            Color renk = new Color(b.tur().getRenk());
            // yıl balonu
            g2.setColor(Tema.acik(renk, 0.55));
            g2.fill(new RoundRectangle2D.Double(4, y + 4, 56, 26, 26, 26));
            g2.setColor(Tema.koyu(renk, 0.45));
            g2.setFont(Tema.KALIN);
            String yil = String.valueOf(b.yil());
            g2.drawString(yil, 32 - g2.getFontMetrics().stringWidth(yil) / 2, y + 22);
            // rozet
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(cizgiX - 17, y, 34, 34));
            g2.setColor(renk);
            g2.fill(new Ellipse2D.Double(cizgiX - 14, y + 3, 28, 28));
            rozetCiz(g2, b.tur(), cizgiX, y + 17);
            // yazılar
            int tx = cizgiX + 28;
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.KALIN.deriveFont(13.5f));
            g2.drawString(kirp(g2, b.baslik(), getWidth() - tx - 8), tx, y + 15);
            g2.setFont(Tema.KUCUK);
            g2.setColor(Tema.koyu(renk, 0.4));
            String alt = b.tur() + (b.aciklama() == null || b.aciklama().isBlank() ? "" : "  ·  " + b.aciklama());
            g2.drawString(kirp(g2, alt, getWidth() - tx - 8), tx, y + 33);
        }
        g2.dispose();
    }

    private static String kirp(Graphics2D g, String s, int w) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= w) return s;
        while (s.length() > 1 && fm.stringWidth(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    /** Türe göre minik beyaz simge — switch ile enum */
    static void rozetCiz(Graphics2D g, BasariTuru tur, int cx, int cy) {
        g.setColor(Color.WHITE);
        switch (tur) {
            case ODUL -> {        // madalya: kurdele + daire
                g.fillPolygon(new int[]{cx - 6, cx - 2, cx - 4}, new int[]{cy - 10, cy - 10, cy - 2}, 3);
                g.fillPolygon(new int[]{cx + 6, cx + 2, cx + 4}, new int[]{cy - 10, cy - 10, cy - 2}, 3);
                g.fillOval(cx - 6, cy - 4, 12, 12);
            }
            case SERTIFIKA -> {   // belge + onay
                g.drawRoundRect(cx - 7, cy - 8, 14, 16, 3, 3);
                g.drawPolyline(new int[]{cx - 4, cx - 1, cx + 4}, new int[]{cy, cy + 3, cy - 3}, 3);
            }
            case EGITIM -> {      // mezuniyet kepi
                Path2D kep = new Path2D.Double();
                kep.moveTo(cx - 9, cy - 2); kep.lineTo(cx, cy - 7); kep.lineTo(cx + 9, cy - 2); kep.lineTo(cx, cy + 3); kep.closePath();
                g.fill(kep);
                g.fillRect(cx - 5, cy + 1, 10, 5);
                g.drawLine(cx + 7, cy - 1, cx + 7, cy + 6);
            }
            case YAYIN -> {       // açık kitap
                g.drawLine(cx, cy - 6, cx, cy + 7);
                g.drawPolyline(new int[]{cx, cx - 8, cx - 8, cx}, new int[]{cy - 6, cy - 8, cy + 5, cy + 7}, 4);
                g.drawPolyline(new int[]{cx, cx + 8, cx + 8, cx}, new int[]{cy - 6, cy - 8, cy + 5, cy + 7}, 4);
            }
            case KONGRE -> {      // mikrofon
                g.fillRoundRect(cx - 3, cy - 9, 7, 11, 7, 7);
                g.drawArc(cx - 6, cy - 4, 13, 9, 180, 180);
                g.drawLine(cx, cy + 5, cx, cy + 8);
            }
        }
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return SATIR * 2; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
