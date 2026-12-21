package com.vetklinik.ui;

import com.vetklinik.dao.GunlukDao;
import com.vetklinik.db.Veritabani;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.Kullanici;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.ikon.MiniIkon.Tip;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.util.Oturum;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Yan menülü ana pencere. Menüde sadece kullanıcının ROLÜNE uygun sayfalar görünür (iş bölümü):
 *  Yönetici  → hepsi + Klinik Yönetimi + Raporlar
 *  Sekreter  → Ana Sayfa, Hayvan Sahipleri, Hastalarımız, Muayeneler, Aşı Takvimi, Ödemeler
 *  Veteriner → Ana Sayfa, Hastalarımız, Muayeneler, Aşı Takvimi, Irk Rehberi
 */
public class AnaPencere extends JFrame {

    /** RECORD: menüdeki bir sayfanın tanımı. Sayfa, yetki varsa Supplier ile (geç) oluşturulur. */
    private record MenuOgesi(String ad, Icon ikon, Predicate<Rol> yetki, Supplier<JComponent> sayfa) { }

    private final CardLayout kartlar = new CardLayout();
    private final JPanel icerik = new JPanel(kartlar);
    private final Map<String, JComponent> sayfalar = new LinkedHashMap<>();
    private final List<MenuButonu> butonlar = new ArrayList<>();
    private final SaatThread saatThread;
    private OturumKilidi oturumKilidi;     // hareketsizlikte ekranı kilitler (hasta kaydı güvenliği)

    public AnaPencere(Kullanici kullanici) {
        super("PatiVet - Veteriner Klinik Otomasyonu");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1340, 840);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);
        Rol rol = kullanici.getRol();

        JPanel menu = new JPanel();
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Tema.YAN_MENU);
        menu.setBorder(BorderFactory.createEmptyBorder(18, 12, 14, 12));
        menu.setPreferredSize(new Dimension(226, 0));

        JLabel logo = new JLabel("PatiVet", IkonFabrikasi.ikon("PATI", "#FFA08A", 40), SwingConstants.LEFT);
        logo.setFont(Tema.BASLIK);
        logo.setForeground(Tema.METIN);
        logo.setIconTextGap(10);
        logo.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(logo);
        menu.add(Box.createVerticalStrut(20));

        // ---- Rol'e göre sayfalar (Predicate + Supplier: FONKSİYONEL ARAYÜZLER) ----
        MenuOgesi[] ogeler = {
            new MenuOgesi("Ana Sayfa", new MiniIkon(Tip.PANO, 20, Tema.METIN), r -> true,
                    () -> PanoPanel.olustur(kullanici)),
            new MenuOgesi("Hayvan Sahipleri", new MiniIkon(Tip.SAHIP, 20, Tema.METIN), Rol::sahipYonetebilir,
                    () -> new SahipPanel(rol)),
            new MenuOgesi("Hastalarımız", IkonFabrikasi.ikon("KEDI", "#FFFFFF", 22), r -> true,
                    () -> new HayvanPanel(rol)),
            new MenuOgesi("Muayeneler", new MiniIkon(Tip.MUAYENE, 20, Tema.METIN), r -> true,
                    () -> new MuayenePanel(kullanici)),
            new MenuOgesi("Aşı Takvimi", new MiniIkon(Tip.ASI, 20, Tema.METIN), r -> true,
                    () -> new AsiPanel(rol)),
            new MenuOgesi("Ödemeler", new MiniIkon(Tip.ODEME, 20, Tema.METIN), Rol::odemeGorebilir,
                    () -> new OdemePanel(kullanici)),
            new MenuOgesi("Irk Rehberi", IkonFabrikasi.ikon("KOPEK", "#E8B54D", 22), Rol::irkRehberiGorebilir,
                    () -> new IrkRehberiPanel(rol)),
            new MenuOgesi("Klinik Yönetimi", new MiniIkon(Tip.VETERINER, 20, Tema.METIN), Rol::yonetimGorebilir,
                    () -> new YonetimPanel(kullanici)),
            new MenuOgesi("Raporlar", new MiniIkon(Tip.RAPOR, 20, Tema.METIN), Rol::raporGorebilir,
                    RaporPanel::new),
            new MenuOgesi("Memnuniyet", new MiniIkon(Tip.ANKET, 20, Tema.METIN), Rol::raporGorebilir,
                    MemnuniyetPanel::new),
        };
        for (MenuOgesi o : ogeler) {
            if (o.yetki().test(rol)) sayfaEkle(menu, o.ad(), o.ikon(), o.sayfa().get());
        }

        menu.add(Box.createVerticalGlue());
        menu.add(kullaniciKarti(kullanici));
        menu.add(Box.createVerticalStrut(8));
        JLabel lblSaat = new JLabel(" ");
        lblSaat.setFont(Tema.KUCUK);
        lblSaat.setForeground(Tema.SOLUK);
        lblSaat.setAlignmentX(LEFT_ALIGNMENT);
        lblSaat.setBorder(BorderFactory.createEmptyBorder(0, 6, 4, 0));
        menu.add(lblSaat);
        MenuButonu cikis = new MenuButonu("Oturumu Kapat", new MiniIkon(Tip.CIKIS, 20, Tema.KIRMIZI));
        cikis.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { oturumuKapat(); }
        });
        menu.add(cikis);

        icerik.setBackground(Tema.ARKA_PLAN);
        add(menu, BorderLayout.WEST);
        add(icerik, BorderLayout.CENTER);

        sayfaGoster(sayfalar.keySet().iterator().next());

        saatThread = new SaatThread(lblSaat);
        saatThread.start();
        oturumKilidi = new OturumKilidi(this, kullanici, this::oturumuKapat);   // METOT REFERANSI → Runnable

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (UiYardimci.onay(AnaPencere.this, "Programdan çıkmak istiyor musunuz?")) {
                    saatThread.durdur();
                    oturumKilidi.durdur();
                    Veritabani.getInstance().kapat();
                    System.exit(0);
                }
            }
        });
    }

    /** Sol alttaki kullanıcı kartı: hekimse kendi avatarı, değilse rol renginde pati */
    private JComponent kullaniciKarti(Kullanici k) {
        Icon ikon = k.hekimMi()
                ? HekimAvatari.ikon(k.getVeterinerId(), hekimRengi(k.getVeterinerId()), 40)
                : IkonFabrikasi.ikon("PATI", String.format("#%06X", k.getRol().getRenk()), 40);
        JLabel resim = new JLabel(ikon);
        JLabel ad = new JLabel(k.getGorunenAd());
        ad.setFont(Tema.KALIN);
        ad.setForeground(Tema.METIN);
        Rozet rol = new Rozet(k.getRol().toString(), new Color(k.getRol().getRenk()));
        JPanel yazi = new JPanel(new GridLayout(2, 1, 0, 2));
        yazi.setOpaque(false);
        yazi.add(ad);
        JPanel rozetSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rozetSatiri.setOpaque(false);
        rozetSatiri.add(rol);
        yazi.add(rozetSatiri);
        JPanel p = new JPanel(new BorderLayout(10, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.antialias(g2);
                g2.setColor(new Color(255, 255, 255, 150));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JLabel kilit = new JLabel(new MiniIkon(Tip.KILIT, 20, Tema.SOLUK));
        kilit.setToolTipText("Ekranı kilitle (bilgisayarın başından kalkarken)");
        kilit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        kilit.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { oturumKilidi.kilitle(false); }
        });
        p.add(resim, BorderLayout.WEST);
        p.add(yazi, BorderLayout.CENTER);
        p.add(kilit, BorderLayout.EAST);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        return p;
    }

    private static String hekimRengi(int id) {
        try {
            return new com.vetklinik.dao.VeterinerDao().bul(id).map(v -> v.getRenk()).orElse("#7FCDBB");
        } catch (java.sql.SQLException e) {
            return "#7FCDBB";
        }
    }

    private void sayfaEkle(JPanel menu, String ad, Icon ikon, JComponent sayfa) {
        sayfalar.put(ad, sayfa);
        icerik.add(sayfa, ad);
        MenuButonu b = new MenuButonu(ad, ikon);
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { sayfaGoster(ad); }
        });
        butonlar.add(b);
        menu.add(b);
        menu.add(Box.createVerticalStrut(4));
    }

    /** Başka sayfalardan da çağrılır (ör. panodaki "Tümünü gör") */
    void sayfaGoster(String ad) {
        if (!sayfalar.containsKey(ad)) return;
        kartlar.show(icerik, ad);
        for (MenuButonu b : butonlar) b.setSecili(b.getText().equals(ad));
        JComponent sayfa = sayfalar.get(ad);
        if (sayfa instanceof Yenilenebilir) ((Yenilenebilir) sayfa).yenile();   // ÇOK BİÇİMLİLİK
    }

    private void oturumuKapat() {
        GunlukDao.yaz("Oturumu kapattı");
        Oturum.kapat();
        saatThread.durdur();
        oturumKilidi.durdur();
        dispose();
        new GirisEkrani().setVisible(true);
    }

    /** Yan menüdeki yuvarlak vurgulu buton */
    private static class MenuButonu extends JLabel {
        private boolean secili;
        private boolean uzerinde;

        MenuButonu(String yazi, Icon ikon) {
            super(yazi, ikon, SwingConstants.LEFT);
            setFont(Tema.KALIN);
            setForeground(Tema.METIN);
            setIconTextGap(12);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { uzerinde = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { uzerinde = false; repaint(); }
            });
        }

        void setSecili(boolean s) {
            secili = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (secili || uzerinde) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.antialias(g2);
                g2.setColor(secili ? Color.WHITE : new Color(255, 255, 255, 120));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                if (secili) {
                    g2.setColor(Tema.NANE);
                    g2.fillRoundRect(0, 10, 4, getHeight() - 20, 4, 4);
                }
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
