package com.vetklinik.ui.bilesen;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Önümüzdeki günleri kutucuk olarak gösteren tarih seçici.
 * Her günün boş saat sayısı dışarıdan verilen bir FONKSİYONLA (lambda) hesaplanır:
 *   seritt.setBosSayisi(tarih -> musaitlik.bosSaatSayisi(hekimId, tarih));
 * Seçim değişince Consumer'a haber verilir (olay dinleyici).
 */
public class TarihSeridi extends JComponent {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private final int gunSayisi;
    private final int sutun;
    private final int kutuH;
    private final List<LocalDate> gunler = new ArrayList<>();
    private final List<Integer> bosSayilari = new ArrayList<>();
    private Function<LocalDate, Integer> bosSayisi = t -> 0;
    private Consumer<LocalDate> dinleyici = t -> { };
    private LocalDate secili;
    private int uzerinde = -1;

    public TarihSeridi(int gunSayisi, int sutun, int kutuH) {
        this.gunSayisi = gunSayisi;
        this.sutun = sutun;
        this.kutuH = kutuH;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int i = indeks(e.getPoint());
                if (i >= 0) sec(gunler.get(i));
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

    public void setBosSayisi(Function<LocalDate, Integer> f) {
        this.bosSayisi = f;
    }

    public void setDinleyici(Consumer<LocalDate> d) {
        this.dinleyici = d;
    }

    /** Günleri bugünden başlayarak yeniden hesaplar. Seçili gün yoksa ilk müsait gün seçilir. */
    public void yenile() {
        gunler.clear();
        bosSayilari.clear();
        LocalDate t = LocalDate.now();
        for (int i = 0; i < gunSayisi; i++, t = t.plusDays(1)) {
            gunler.add(t);
            bosSayilari.add(bosSayisi.apply(t));
        }
        if (secili == null || !gunler.contains(secili)) {
            secili = null;
            for (int i = 0; i < gunler.size(); i++) {
                if (bosSayilari.get(i) > 0) { secili = gunler.get(i); break; }
            }
            if (secili == null) secili = gunler.get(0);
        }
        revalidate();
        repaint();
        dinleyici.accept(secili);
    }

    public void sec(LocalDate t) {
        secili = t;
        repaint();
        dinleyici.accept(t);
    }

    public LocalDate getSecili() { return secili; }

    /** Seçili günden sonraki ilk müsait gün (yoksa null) */
    public LocalDate sonrakiMusaitGun() {
        for (int i = 0; i < gunler.size(); i++) {
            if (bosSayilari.get(i) > 0 && (secili == null || gunler.get(i).isAfter(secili))) return gunler.get(i);
        }
        return null;
    }

    private int satirSayisi() {
        return (gunSayisi + sutun - 1) / sutun;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(sutun * 52, satirSayisi() * (kutuH + 8));
    }

    private Rectangle kutu(int i) {
        int w = (getWidth() - (sutun - 1) * 8) / sutun;
        return new Rectangle((i % sutun) * (w + 8), (i / sutun) * (kutuH + 8), w, kutuH);
    }

    private int indeks(Point p) {
        for (int i = 0; i < gunler.size(); i++) if (kutu(i).contains(p)) return i;
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        for (int i = 0; i < gunler.size(); i++) {
            LocalDate t = gunler.get(i);
            int bos = bosSayilari.get(i);
            Rectangle r = kutu(i);
            boolean sec = t.equals(secili), musait = bos > 0, hover = i == uzerinde;
            Color zemin = sec ? Tema.NANE_KOYU : musait ? Color.WHITE : new Color(0xF6EFE8);
            g2.setColor(new Color(150, 110, 80, sec ? 40 : 18));
            g2.fillRoundRect(r.x, r.y + 2, r.width, r.height, 16, 16);
            g2.setColor(hover && !sec ? Tema.acik(Tema.NANE, 0.8) : zemin);
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 16, 16);
            if (!sec && musait) {
                g2.setColor(Tema.acik(Tema.NANE, 0.35));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(r.x, r.y, r.width - 1, r.height - 1, 16, 16);
            }
            Color yazi = sec ? Color.WHITE : musait ? Tema.METIN : Tema.SOLUK;
            String gunAdi = i == 0 ? "Bugün" : i == 1 ? "Yarın" : t.getDayOfWeek().getDisplayName(TextStyle.SHORT, TR);
            g2.setFont(Tema.KUCUK);
            g2.setColor(sec ? Color.WHITE : Tema.SOLUK);
            ortala(g2, gunAdi, r, r.y + 14);
            g2.setFont(Tema.BASLIK.deriveFont(kutuH > 64 ? 22f : 18f));
            g2.setColor(yazi);
            ortala(g2, String.valueOf(t.getDayOfMonth()), r, r.y + kutuH / 2 + 7);
            // alt satır: boş saat sayısını gösteren minik noktalar
            int ny = r.y + kutuH - 10;
            if (musait) {
                int nokta = Math.min(5, (bos + 2) / 3);
                int bx = r.x + r.width / 2 - (nokta * 7 - 3) / 2;
                g2.setColor(sec ? Color.WHITE : Tema.NANE);
                for (int k = 0; k < nokta; k++) g2.fillOval(bx + k * 7, ny - 2, 4, 4);
            } else {
                g2.setFont(Tema.KUCUK.deriveFont(9.5f));
                g2.setColor(sec ? Color.WHITE : Tema.acik(Tema.SOLUK, 0.2));
                ortala(g2, "kapalı", r, ny + 2);
            }
        }
        g2.dispose();
    }

    private static void ortala(Graphics2D g, String s, Rectangle r, int y) {
        g.drawString(s, r.x + r.width / 2 - g.getFontMetrics().stringWidth(s) / 2, y);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int i = indeks(e.getPoint());
        if (i < 0) return null;
        LocalDate t = gunler.get(i);
        String ad = t.getDayOfMonth() + " " + t.getMonth().getDisplayName(TextStyle.FULL, TR) + " "
                + t.getDayOfWeek().getDisplayName(TextStyle.FULL, TR);
        int b = bosSayilari.get(i);
        return "<html><b>" + ad + "</b><br>" + (b > 0 ? b + " boş saat" : "Boş saat yok") + "</html>";
    }

    @Override
    public void addNotify() {
        super.addNotify();
        ToolTipManager.sharedInstance().registerComponent(this);
    }
}
