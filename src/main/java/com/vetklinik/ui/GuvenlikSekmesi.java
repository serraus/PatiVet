package com.vetklinik.ui;

import com.vetklinik.dao.ErisimDao;
import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.KullaniciDao;
import com.vetklinik.dao.SahipDao;
import com.vetklinik.db.Veritabani;
import com.vetklinik.model.Enumlar.ErisimIslemi;
import com.vetklinik.model.ErisimKaydi;
import com.vetklinik.model.Kullanici;
import com.vetklinik.ui.grafik.CubukGrafik;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Klinik Yönetimi → "Güvenlik" sekmesi (yönetici).
 *  - Hasta kaydı ERİŞİM GÜNLÜĞÜ (kim, hangi kayda, ne zaman baktı / düzenledi / sildi / dışa aktardı)
 *  - Olağandışı erişim uyarısı (1 saatte çok sayıda farklı kayda bakan kullanıcı)
 *  - Hatalı giriş, kilitli hesap, KVKK onayı ve şifre biçimi göstergeleri
 *  - Veritabanı yedeği alma
 */
class GuvenlikSekmesi extends JPanel implements Yenilenebilir {

    private final ErisimDao erisimDao = new ErisimDao();
    private final KullaniciDao kullaniciDao = new KullaniciDao();
    private final GunlukDao gunlukDao = new GunlukDao();
    private final SahipDao sahipDao = new SahipDao();

    private final IstatistikKarti kartErisim =
            new IstatistikKarti("Bugünkü kayıt erişimi", new MiniIkon(MiniIkon.Tip.KALKAN, 40, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartHatali =
            new IstatistikKarti("Hatalı giriş (24 saat)", new MiniIkon(MiniIkon.Tip.KILIT, 40, Tema.koyu(Tema.SEFTALI, 0.3)), Tema.SEFTALI);
    private final IstatistikKarti kartKilitli =
            new IstatistikKarti("Kilitli hesap", new MiniIkon(MiniIkon.Tip.KILIT, 40, Tema.koyu(Tema.LAVANTA, 0.3)), Tema.LAVANTA);
    private final IstatistikKarti kartYedek =
            new IstatistikKarti("Son yedek", new MiniIkon(MiniIkon.Tip.RAPOR, 40, Tema.koyu(Tema.LIMON, 0.4)), Tema.LIMON);

    private final KorumaListesi koruma = new KorumaListesi();
    private final CubukGrafik kisiGrafigi = new CubukGrafik("Bugün kim kaç kez kayıt açtı?", Tema.GOK, d -> String.valueOf(d.intValue()));
    private final JLabel lblUyari = new JLabel(" ");

    private final JComboBox<Object> cmbFiltre = new JComboBox<>();
    private final DefaultTableModel model = UiYardimci.model("Zaman", "Kullanıcı", "Rol", "İşlem", "Kayıt", "No", "Açıklama");
    private final JTable tablo = UiYardimci.tablo(model);

    GuvenlikSekmesi() {
        super(new BorderLayout(0, 16));
        setOpaque(false);

        JPanel kartlar = new JPanel(new GridLayout(1, 4, 14, 0));
        kartlar.setOpaque(false);
        for (IstatistikKarti k : new IstatistikKarti[]{kartErisim, kartHatali, kartKilitli, kartYedek}) kartlar.add(k);

        YuvarlakPanel korumaKart = new YuvarlakPanel(new BorderLayout(0, 6));
        korumaKart.add(UiYardimci.altBaslik("Hasta kayıtlarını koruyan önlemler"), BorderLayout.NORTH);
        korumaKart.add(koruma, BorderLayout.CENTER);

        lblUyari.setFont(Tema.KALIN);
        YuvarlakPanel grafikKart = new YuvarlakPanel(new BorderLayout(0, 6));
        grafikKart.add(kisiGrafigi, BorderLayout.CENTER);
        grafikKart.add(lblUyari, BorderLayout.SOUTH);

        JPanel orta = new JPanel(new GridLayout(1, 2, 16, 0));
        orta.setOpaque(false);
        orta.add(korumaKart);
        orta.add(grafikKart);
        orta.setPreferredSize(new Dimension(0, 250));

        cmbFiltre.addItem("Tüm işlemler");
        for (ErisimIslemi i : ErisimIslemi.values()) cmbFiltre.addItem(i);
        cmbFiltre.addActionListener(e -> tabloyuDoldur());
        UiYardimci.genislikler(tablo, 140, 140, 90, 110, 110, 50, 260);
        tablo.getColumnModel().getColumn(3).setCellRenderer(new Hucreler.RozetHucre());
        YumusakButon btnYedek = new YumusakButon("Veritabanını yedekle", Tema.NANE_KOYU);
        YumusakButon btnKilit = new YumusakButon("Kilitli hesapları aç", Tema.LAVANTA);
        btnYedek.addActionListener(e -> yedekAl());
        btnKilit.addActionListener(e -> kilitleriAc());
        JPanel ust = new JPanel(new BorderLayout());
        ust.setOpaque(false);
        JPanel solUst = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        solUst.setOpaque(false);
        solUst.add(UiYardimci.altBaslik("Hasta kaydı erişim günlüğü"));
        solUst.add(cmbFiltre);
        JPanel sagUst = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sagUst.setOpaque(false);
        sagUst.add(btnKilit);
        sagUst.add(btnYedek);
        ust.add(solUst, BorderLayout.WEST);
        ust.add(sagUst, BorderLayout.EAST);
        JLabel not = new JLabel("Bu günlük ekrandan silinemez veya değiştirilemez; kayıt silinse bile kimin sildiği burada kalır.");
        not.setFont(Tema.KUCUK);
        not.setForeground(Tema.SOLUK);
        YuvarlakPanel tabloKart = new YuvarlakPanel(new BorderLayout(0, 8));
        tabloKart.add(ust, BorderLayout.NORTH);
        tabloKart.add(UiYardimci.kaydir(tablo), BorderLayout.CENTER);
        tabloKart.add(not, BorderLayout.SOUTH);

        JPanel govde = new JPanel(new BorderLayout(0, 16));
        govde.setOpaque(false);
        govde.add(orta, BorderLayout.NORTH);
        govde.add(tabloKart, BorderLayout.CENTER);
        add(kartlar, BorderLayout.NORTH);
        add(govde, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            kartErisim.setDeger(String.valueOf(erisimDao.bugunSayisi()));
            kartHatali.setDeger(String.valueOf(gunlukDao.hataliGirisSayisi24s()));
            int kilitli = kullaniciDao.kilitliSayisi();
            kartKilitli.setDeger(String.valueOf(kilitli));
            List<Path> yedekler = Veritabani.getInstance().yedekler();
            kartYedek.setDeger(yedekler.isEmpty() ? "Hiç yok" : yedekTarihi(yedekler.get(0)));

            int toplamKul = kullaniciDao.toplam(), eski = kullaniciDao.eskiSifreSayisi();
            int sahip = sahipDao.tumu().size(), kvkk = sahipDao.kvkkOnayliSayisi();
            List<KorumaListesi.Madde> m = new ArrayList<>();
            m.add(new KorumaListesi.Madde(eski == 0, "Şifreler tuzlu PBKDF2 ile saklanıyor",
                    eski == 0 ? "Tüm hesaplar yeni biçimde" : eski + " hesap ilk girişte yükseltilecek"));
            m.add(new KorumaListesi.Madde(true, KullaniciDao.MAKS_HATA + " hatalı girişte hesap kilidi",
                    KullaniciDao.KILIT_DAKIKA + " dk · şu an " + kilitli + " kilitli hesap"));
            m.add(new KorumaListesi.Madde(true, "Hareketsizlikte ekran kilidi",
                    OturumKilidi.ZAMAN_ASIMI_DK + " dk işlem yapılmazsa şifre sorulur"));
            m.add(new KorumaListesi.Madde(true, "Sekreter teşhis ve tedaviyi göremez", "Tıbbi ayrıntılar sadece hekim ve yöneticide"));
            m.add(new KorumaListesi.Madde(true, "Her kayıt erişimi günlüğe yazılıyor", "Görüntüleme, düzenleme, silme, dışa aktarma"));
            m.add(new KorumaListesi.Madde(kvkk == sahip, "KVKK aydınlatma onayı",
                    kvkk + " / " + sahip + " sahip onay verdi" + (kvkk < sahip ? " · eksikleri resepsiyonda tamamlayın" : "")));
            m.add(new KorumaListesi.Madde(true, "Kart numarası ve CVV saklanmıyor", "Sadece son 4 hane saklanır"));
            m.add(new KorumaListesi.Madde(!yedekler.isEmpty(), "Veritabanı yedeği",
                    yedekler.isEmpty() ? "Henüz yedek alınmadı" : yedekler.size() + " yedek · yedekler/ klasöründe"));
            koruma.setMaddeler(m);

            kisiGrafigi.setVeri(erisimDao.bugunKisiBasina());
            Map<String, Integer> olagandisi = erisimDao.olagandisiErisimler();
            if (olagandisi.isEmpty()) {
                lblUyari.setForeground(Tema.NANE_KOYU);
                lblUyari.setText("Olağandışı erişim yok (1 saatte " + ErisimDao.OLAGANDISI_ESIK + "'ten fazla farklı kayıt açan kimse yok).");
            } else {
                lblUyari.setForeground(Tema.KIRMIZI);
                StringBuilder sb = new StringBuilder("Dikkat: ");
                olagandisi.forEach((k, v) -> sb.append(k).append(" son 1 saatte ").append(v).append(" farklı kayıt açtı  "));
                lblUyari.setText(sb.toString().trim());
            }
            tabloyuDoldur();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        } catch (IOException e) {
            UiYardimci.hata(this, "Yedek klasörü okunamadı: " + e.getMessage());
        }
    }

    private void tabloyuDoldur() {
        try {
            Object f = cmbFiltre.getSelectedItem();
            model.setRowCount(0);
            for (ErisimKaydi k : erisimDao.son(f instanceof ErisimIslemi ? (ErisimIslemi) f : null, 300)) {
                model.addRow(new Object[]{k.zaman(), k.kullanici(), rolAdi(k.rol()), k.islem(), k.tur(),
                        k.kayitId() == 0 ? "" : "#" + k.kayitId(), k.aciklama() == null ? "" : k.aciklama()});
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private static String rolAdi(String rol) {
        if (rol == null) return "Portal";
        try {
            return com.vetklinik.model.Enumlar.Rol.valueOf(rol).toString();
        } catch (IllegalArgumentException e) {
            return rol;
        }
    }

    private static String yedekTarihi(Path p) {
        // pativet-2026-12-15_14-30-01.db → 15.12 14:30
        String ad = p.getFileName().toString();
        try {
            return ad.substring(16, 18) + "." + ad.substring(13, 15) + " " + ad.substring(19, 21) + ":" + ad.substring(22, 24);
        } catch (IndexOutOfBoundsException e) {
            return ad;
        }
    }

    private void yedekAl() {
        try {
            Path p = Veritabani.getInstance().yedekAl();
            GunlukDao.yaz("Veritabanı yedeği alındı: " + p.getFileName());
            UiYardimci.bilgi(this, "Yedek alındı:\n" + p + "\n(" + Files.size(p) / 1024 + " KB)\n\n"
                    + "Geri yüklemek için program kapalıyken bu dosyayı pativet.db adıyla kopyalayın.");
            yenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        } catch (IOException e) {
            UiYardimci.hata(this, "Yedek dosyası yazılamadı: " + e.getMessage());
        }
    }

    private void kilitleriAc() {
        try {
            int n = 0;
            for (Kullanici k : kullaniciDao.tumu()) {
                if (k.isKilitli()) {
                    kullaniciDao.kilidiKaldir(k.getId());
                    GunlukDao.yaz("@" + k.getKullaniciAdi() + " hesabının kilidini kaldırdı");
                    n++;
                }
            }
            UiYardimci.bilgi(this, n == 0 ? "Kilitli hesap yok." : n + " hesabın kilidi kaldırıldı.");
            yenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** Yeşil tik / turuncu ünlemle güvenlik önlemleri listesi (elle çizilir) */
    static class KorumaListesi extends JComponent {
        record Madde(boolean tamam, String baslik, String detay) { }   // İÇ RECORD

        private List<Madde> maddeler = List.of();

        void setMaddeler(List<Madde> m) {
            maddeler = m;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int satir = Math.max(22, Math.min(26, getHeight() / Math.max(1, maddeler.size())));
            for (int i = 0; i < maddeler.size(); i++) {
                Madde m = maddeler.get(i);
                int y = i * satir, cy = y + satir / 2;
                Color c = m.tamam() ? Tema.NANE_KOYU : Tema.TURUNCU;
                g2.setColor(Tema.acik(c, 0.7));
                g2.fillOval(2, cy - 9, 18, 18);
                g2.setColor(c);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (m.tamam()) {
                    g2.drawPolyline(new int[]{7, 10, 15}, new int[]{cy, cy + 3, cy - 3}, 3);
                } else {
                    g2.drawLine(11, cy - 4, 11, cy + 1);
                    g2.fillOval(10, cy + 3, 3, 3);
                }
                g2.setFont(Tema.KALIN.deriveFont(12.5f));
                g2.setColor(Tema.METIN);
                g2.drawString(m.baslik(), 28, cy + 5);
                int bw = g2.getFontMetrics().stringWidth(m.baslik());
                g2.setFont(Tema.KUCUK);
                g2.setColor(Tema.SOLUK);
                g2.drawString("· " + m.detay(), 34 + bw, cy + 5);
            }
            g2.dispose();
        }
    }
}
