package com.vetklinik.ui.bilesen;

import com.vetklinik.model.Enumlar.SlotDurumu;
import com.vetklinik.model.Slot;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Randevu saatlerini hap şeklinde kutucuklarla gösterir:
 * boş (seçilebilir) / dolu (üstü çizili) / geçmiş (soluk). Sabah ve öğleden sonra ayrı gruplanır.
 * Hiç saat yoksa uyuyan kedi ve nedeni gösterilir.
 */
public class SaatIzgarasi extends JComponent {

    private static final int KUTU_W = 70, KUTU_H = 32, ARA = 8, GRUP_BASLIK = 24;

    private List<Slot> slotlar = new ArrayList<>();
    private LocalTime secili;
    private int uzerinde = -1;
    private String bosNeden = "Önce bir gün seçin";
    private Consumer<LocalTime> dinleyici = t -> { };
    private final List<Rectangle> kutular = new ArrayList<>();

    public SaatIzgarasi() {
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = indeks(e.getPoint());
                if (i >= 0 && slotlar.get(i).bosMu()) {
                    secili = slotlar.get(i).saat();
                    repaint();
                    dinleyici.accept(secili);
                }
            }
            @Override public void mouseMoved(MouseEvent e) {
                int i = indeks(e.getPoint());
                if (i != uzerinde) { uzerinde = i; repaint(); }
            }
            @Override public void mouseExited(MouseEvent e) { uzerinde = -1; repaint(); }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    public void setDinleyici(Consumer<LocalTime> d) { this.dinleyici = d; }

    public void setSlotlar(List<Slot> s, String bosNeden) {
        this.slotlar = s;
        this.bosNeden = bosNeden;
        if (secili != null && s.stream().noneMatch(x -> x.saat().equals(secili) && x.bosMu())) secili = null;
        revalidate();
        repaint();
        dinleyici.accept(secili);
    }

    public LocalTime getSecili() { return secili; }

    public void temizle() {
        secili = null;
        repaint();
    }

    private int sutunSayisi() {
        int w = getWidth() > 0 ? getWidth() : 420;
        return Math.max(1, (w + ARA) / (KUTU_W + ARA));
    }

    @Override
    public Dimension getPreferredSize() {
        if (slotlar.isEmpty()) return new Dimension(300, 70);
        int s = sutunSayisi();
        long sabah = slotlar.stream().filter(x -> x.saat().getHour() < 12).count();
        long ogle = slotlar.size() - sabah;
        int satir = (int) ((sabah + s - 1) / s + (ogle + s - 1) / s);
        int grup = (sabah > 0 ? 1 : 0) + (ogle > 0 ? 1 : 0);
        return new Dimension(s * (KUTU_W + ARA), satir * (KUTU_H + ARA) + grup * GRUP_BASLIK + 4);
    }

    private int indeks(Point p) {
        for (int i = 0; i < kutular.size(); i++) if (kutular.get(i).contains(p)) return i;
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        kutular.clear();
        if (slotlar.isEmpty()) {   // yan yana: uyuyan kedi + neden
            double s = Math.max(56, Math.min(100, getVisibleRect().height - 8));
            g2.setFont(Tema.ALT_BASLIK);
            String alt = "Başka bir gün seçebilirsiniz.";
            int yaziW = Math.max(g2.getFontMetrics().stringWidth(bosNeden), g2.getFontMetrics(Tema.NORMAL).stringWidth(alt));
            int x = (int) Math.max(0, getWidth() / 2.0 - (s + 14 + yaziW) / 2);
            Illustrasyon.uyuyanKedi(g2, x, 4, s);
            int tx = (int) (x + s + 14), ty = (int) (4 + s / 2);
            g2.setColor(Tema.METIN);
            g2.drawString(bosNeden, tx, ty);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.SOLUK);
            g2.drawString(alt, tx, ty + 20);
            g2.dispose();
            return;
        }
        int s = sutunSayisi();
        int y = 0, sutunNo = 0;
        Boolean oncekiSabah = null;
        for (int i = 0; i < slotlar.size(); i++) {
            Slot sl = slotlar.get(i);
            boolean sabah = sl.saat().getHour() < 12;
            if (oncekiSabah == null || oncekiSabah != sabah) {   // grup başlığı
                if (oncekiSabah != null) y += KUTU_H + ARA;
                grupBasligi(g2, sabah ? "Sabah" : "Öğleden sonra", sabah, y);
                y += GRUP_BASLIK;
                sutunNo = 0;
                oncekiSabah = sabah;
            } else if (sutunNo == s) {
                sutunNo = 0;
                y += KUTU_H + ARA;
            }
            Rectangle r = new Rectangle(sutunNo * (KUTU_W + ARA), y, KUTU_W, KUTU_H);
            kutular.add(r);
            kutuCiz(g2, sl, r, sl.saat().equals(secili), i == uzerinde);
            sutunNo++;
        }
        g2.dispose();
    }

    private void grupBasligi(Graphics2D g, String yazi, boolean sabah, int y) {
        if (sabah) {
            g.setColor(Tema.LIMON);
            g.fillOval(0, y + 5, 12, 12);
        } else {
            g.setColor(Tema.SEFTALI);
            g.fillOval(0, y + 5, 12, 12);
            g.setColor(Tema.KART);
            g.fillOval(4, y + 2, 11, 11);
        }
        g.setFont(Tema.KALIN.deriveFont(12f));
        g.setColor(Tema.SOLUK);
        g.drawString(yazi, 18, y + 15);
    }

    private void kutuCiz(Graphics2D g, Slot sl, Rectangle r, boolean sec, boolean hover) {
        Color zemin, yazi;
        if (sec) { zemin = Tema.NANE_KOYU; yazi = Color.WHITE; }
        else if (sl.durum() == SlotDurumu.BOS) { zemin = hover ? Tema.acik(Tema.NANE, 0.6) : Tema.acik(Tema.NANE, 0.82); yazi = Tema.koyu(Tema.NANE_KOYU, 0.25); }
        else if (sl.durum() == SlotDurumu.DOLU) { zemin = new Color(0xF3E7E2); yazi = new Color(0xC2A9A0); }
        else { zemin = new Color(0xF7F2ED); yazi = new Color(0xD3C8BE); }
        g.setColor(zemin);
        g.fillRoundRect(r.x, r.y, r.width, r.height, r.height, r.height);
        g.setFont(Tema.KALIN);
        g.setColor(yazi);
        String s = sl.saat().toString();
        int tx = r.x + r.width / 2 - g.getFontMetrics().stringWidth(s) / 2;
        g.drawString(s, tx, r.y + r.height / 2 + 5);
        if (sl.durum() == SlotDurumu.DOLU) {
            g.setStroke(new BasicStroke(1.5f));
            g.drawLine(tx - 3, r.y + r.height / 2, tx + g.getFontMetrics().stringWidth(s) + 3, r.y + r.height / 2);
        }
        if (sec) Illustrasyon.patiIzi(g, r.x + r.width - 11, r.y + 12, 9, 20, new Color(255, 255, 255, 190));
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int i = indeks(e.getPoint());
        if (i < 0) return null;
        Slot sl = slotlar.get(i);
        return sl.saat() + " · " + (sl.durum() == SlotDurumu.BOS ? "Boş, seçebilirsiniz"
                : sl.durum() == SlotDurumu.DOLU ? "Dolu" : "Saati geçti");
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ToolTipManager.sharedInstance().registerComponent(this);
    }
}
