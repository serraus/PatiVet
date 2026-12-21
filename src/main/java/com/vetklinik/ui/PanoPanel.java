package com.vetklinik.ui;

import com.vetklinik.model.Kullanici;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * SOYUT SINIF + FABRİKA METODU: Her rolün kendi ana sayfası vardır.
 *   Yönetici → YoneticiPanosu, Sekreter → ResepsiyonPanosu, Veteriner → HekimPanosu
 */
public abstract class PanoPanel extends Sayfa {

    protected final Kullanici kullanici;

    protected PanoPanel(Kullanici kullanici, String aciklama) {
        super(selamla() + ", " + kullanici.getGorunenAd() + "!", aciklama);
        this.kullanici = kullanici;
        JLabel tarih = new JLabel(LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE",
                Locale.forLanguageTag("tr"))));
        tarih.setFont(Tema.KALIN);
        tarih.setForeground(Tema.koyu(Tema.NANE_KOYU, 0.15));
        ustEkle(tarih);
    }

    /** STATİK FABRİKA METODU: role göre doğru panoyu üretir (switch ifadesi) */
    public static PanoPanel olustur(Kullanici k) {
        return switch (k.getRol()) {
            case ADMIN -> new YoneticiPanosu(k);
            case SEKRETER -> new ResepsiyonPanosu(k);
            case VETERINER -> new HekimPanosu(k);
        };
    }

    /** Saate göre selamlama */
    protected static String selamla() {
        int saat = LocalTime.now().getHour();
        if (saat < 6) return "İyi geceler";
        if (saat < 12) return "Günaydın";
        if (saat < 18) return "İyi günler";
        return "İyi akşamlar";
    }

    /** VARARGS: istatistik kartlarını yan yana dizer */
    static JPanel kartSirasi(IstatistikKarti... kartlar) {
        JPanel p = new JPanel(new GridLayout(1, kartlar.length, 16, 0));
        p.setOpaque(false);
        for (IstatistikKarti k : kartlar) p.add(k);
        return p;
    }

    /** Başlıklı beyaz kart içinde bileşen */
    protected static YuvarlakPanel kart(String baslik, JComponent icerik) {
        YuvarlakPanel k = new YuvarlakPanel(new BorderLayout(0, 8));
        if (baslik != null) k.add(UiYardimci.altBaslik(baslik), BorderLayout.NORTH);
        k.add(icerik, BorderLayout.CENTER);
        return k;
    }

    protected static JScrollPane sade(JComponent c) {
        if (c instanceof JList<?> l) l.setFixedCellWidth(80);   // satırlar kart genişliğine uysun (yatay kaydırma olmasın)
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Tema.KART);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /** Liste boşsa uyuyan kedi, doluysa liste görünsün diye iki kartlı CardLayout */
    protected static JPanel bosVeyaListe(JComponent liste, com.vetklinik.ui.bilesen.BosDurum bos) {
        JPanel p = new JPanel(new CardLayout());
        p.setOpaque(false);
        p.add(sade(liste), "liste");
        p.add(bos, "bos");
        return p;
    }

    protected static void goster(JPanel bosVeyaListe, boolean bos) {
        ((CardLayout) bosVeyaListe.getLayout()).show(bosVeyaListe, bos ? "bos" : "liste");
    }
}
