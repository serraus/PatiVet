package com.vetklinik.ui;

import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.KullaniciDao;
import com.vetklinik.model.Kullanici;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;

/**
 * OTURUM KİLİDİ (hasta kayıtlarının güvenliği)
 * Personel bilgisayarın başından kalkarsa, ZAMAN_ASIMI_DK dakika boyunca fare/klavye hareketi olmayınca
 * pencerenin içeriği gizlenir ve şifre sorulur. Kilit ekranında hiçbir hasta bilgisi görünmez,
 * çünkü asıl içerik pencereden tamamen çıkarılır (setContentPane).
 *
 * Nasıl çalışır?
 *  - Toolkit'e eklenen AWTEventListener programdaki TÜM fare/klavye olaylarını duyar → son hareket zamanı güncellenir.
 *  - javax.swing.Timer 10 saniyede bir kontrol eder (Timer, Swing iş parçacığında (EDT) çalıştığı için arayüze güvenle dokunur).
 *  - Kullanıcı sol alttaki kilit simgesine basarak ekranı hemen de kilitleyebilir.
 *  - 3 yanlış şifrede oturum kapatılır.
 */
public class OturumKilidi {

    public static final int ZAMAN_ASIMI_DK = 5;
    private static final int KONTROL_MS = 10_000;
    private static final int MAKS_DENEME = 3;

    private final JFrame pencere;
    private final Kullanici kullanici;
    private final Runnable oturumuKapat;
    private final KullaniciDao dao = new KullaniciDao();
    private final AWTEventListener hareketDinleyici;
    private final Timer zamanlayici;
    private volatile long sonHareket = System.currentTimeMillis();
    private Container asilIcerik;
    private boolean kilitli;
    private int hataliDeneme;

    public OturumKilidi(JFrame pencere, Kullanici kullanici, Runnable oturumuKapat) {
        this.pencere = pencere;
        this.kullanici = kullanici;
        this.oturumuKapat = oturumuKapat;
        hareketDinleyici = e -> {
            if (!kilitli) sonHareket = System.currentTimeMillis();   // LAMBDA → AWTEventListener
        };
        Toolkit.getDefaultToolkit().addAWTEventListener(hareketDinleyici,
                AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_WHEEL_EVENT_MASK);
        zamanlayici = new Timer(KONTROL_MS, e -> {
            if (!kilitli && System.currentTimeMillis() - sonHareket >= ZAMAN_ASIMI_DK * 60_000L) kilitle(true);
        });
        zamanlayici.start();
    }

    public boolean isKilitli() { return kilitli; }

    /** Ekranı kilitler; otomatik=true ise hareketsizlikten */
    public void kilitle(boolean otomatik) {
        if (kilitli) return;
        kilitli = true;
        hataliDeneme = 0;
        asilIcerik = pencere.getContentPane();
        KilitEkrani ekran = new KilitEkrani(otomatik);
        pencere.setContentPane(ekran);
        pencere.revalidate();
        pencere.repaint();
        SwingUtilities.invokeLater(ekran.sifre::requestFocusInWindow);
        GunlukDao.yaz(otomatik ? "Ekran " + ZAMAN_ASIMI_DK + " dk hareketsizlik nedeniyle kilitlendi" : "Ekranı kilitledi");
    }

    private void kilidiAc() {
        kilitli = false;
        sonHareket = System.currentTimeMillis();
        pencere.setContentPane(asilIcerik);
        pencere.revalidate();
        pencere.repaint();
        GunlukDao.yaz("Ekran kilidini açtı");
    }

    /** Pencere kapanırken mutlaka çağrılmalı: dinleyici ve zamanlayıcı bellekte kalmasın */
    public void durdur() {
        zamanlayici.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(hareketDinleyici);
    }

    /** Kilit ekranı: uyuyan kedi + kullanıcı adı + şifre alanı (İÇ SINIF: dış sınıfın alanlarına erişir) */
    private class KilitEkrani extends JPanel {
        final JPasswordField sifre = new JPasswordField(16);
        private final JLabel hata = new JLabel(" ", SwingConstants.CENTER);

        KilitEkrani(boolean otomatik) {
            super(new GridBagLayout());
            setBackground(Tema.ARKA_PLAN);

            YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 12));
            kart.setBorder(BorderFactory.createEmptyBorder(22, 30, 22, 30));
            JComponent kedi = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Tema.antialias(g2);
                    Illustrasyon.uyuyanKedi(g2, getWidth() / 2.0 - 70, 6, 140);
                    g2.setColor(Tema.SOLUK);
                    g2.setFont(Tema.ALT_BASLIK);
                    g2.drawString("z", getWidth() / 2 + 60, 30);
                    g2.setFont(Tema.KALIN);
                    g2.drawString("z", getWidth() / 2 + 74, 16);
                    g2.dispose();
                }
            };
            kedi.setPreferredSize(new Dimension(360, 140));

            JLabel b = new JLabel("Ekran kilitlendi", new com.vetklinik.ui.ikon.MiniIkon(
                    com.vetklinik.ui.ikon.MiniIkon.Tip.KILIT, 24, Tema.METIN), SwingConstants.CENTER);
            b.setFont(Tema.BASLIK);
            b.setForeground(Tema.METIN);
            JLabel a = new JLabel("<html><div style='text-align:center'>" + (otomatik
                    ? ZAMAN_ASIMI_DK + " dakikadır işlem yapılmadığı için hasta kayıtlarını korumak amacıyla ekran kilitlendi."
                    : "Ekranı siz kilitlediniz.")
                    + "<br>Devam etmek için şifrenizi girin.</div></html>", SwingConstants.CENTER);
            a.setForeground(Tema.SOLUK);
            JLabel kim = new JLabel(kullanici.getGorunenAd() + "  (@" + kullanici.getKullaniciAdi() + ")",
                    IkonFabrikasi.ikon("PATI", String.format("#%06X", kullanici.getRol().getRenk()), 26), SwingConstants.CENTER);
            kim.setFont(Tema.ALT_BASLIK);
            kim.setForeground(Tema.METIN);

            sifre.setFont(Tema.NORMAL.deriveFont(16f));
            sifre.setPreferredSize(new Dimension(240, 38));
            hata.setForeground(Tema.KIRMIZI);
            hata.setFont(Tema.KALIN);
            YumusakButon ac = new YumusakButon("Kilidi aç", Tema.NANE_KOYU);
            ac.addActionListener(e -> dene());
            sifre.addActionListener(e -> dene());
            JLabel cikis = new JLabel("<html><u>Farklı kullanıcıyla gir / oturumu kapat</u></html>", SwingConstants.CENTER);
            cikis.setForeground(Tema.SOLUK);
            cikis.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            cikis.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { cik(); }
            });

            JPanel yazilar = new JPanel(new BorderLayout(0, 8));
            yazilar.setOpaque(false);
            yazilar.add(b, BorderLayout.NORTH);
            yazilar.add(a, BorderLayout.CENTER);
            yazilar.add(kim, BorderLayout.SOUTH);
            JPanel giris = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
            giris.setOpaque(false);
            giris.add(sifre);
            giris.add(ac);
            JPanel alt = new JPanel(new GridLayout(3, 1, 0, 6));
            alt.setOpaque(false);
            alt.add(giris);
            alt.add(hata);
            alt.add(cikis);

            JPanel ust = new JPanel(new BorderLayout(0, 8));
            ust.setOpaque(false);
            ust.add(kedi, BorderLayout.NORTH);
            ust.add(yazilar, BorderLayout.CENTER);
            kart.add(ust, BorderLayout.CENTER);
            kart.add(alt, BorderLayout.SOUTH);
            kart.setPreferredSize(new Dimension(540, 460));
            add(kart);
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            for (int i = 0; i < 14; i++) {   // arka planda dağınık pati izleri
                Illustrasyon.patiIzi(g2, (i * 173) % Math.max(1, getWidth()), (i * 97) % Math.max(1, getHeight()),
                        26, i * 25, Tema.acik(Tema.SEFTALI, 0.55));
            }
            g2.dispose();
        }

        private void dene() {
            String s = new String(sifre.getPassword());
            sifre.setText("");
            try {
                if (dao.sifreDogrula(kullanici.getId(), s)) {
                    kilidiAc();
                    return;
                }
            } catch (SQLException e) {
                UiYardimci.sqlHatasi(this, e);
                return;
            }
            hataliDeneme++;
            GunlukDao.yaz("Güvenlik", "Kilit ekranında hatalı şifre: @" + kullanici.getKullaniciAdi());
            if (hataliDeneme >= MAKS_DENEME) {
                UiYardimci.hata(this, MAKS_DENEME + " kez hatalı şifre girildi. Güvenlik için oturum kapatılıyor.");
                cik();
            } else {
                hata.setText("Şifre hatalı. Kalan deneme: " + (MAKS_DENEME - hataliDeneme));
            }
        }

        private void cik() {
            kilitli = false;
            pencere.setContentPane(asilIcerik);   // pencere kapanırken eski içerik düzgün kapansın
            oturumuKapat.run();
        }
    }
}
