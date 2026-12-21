package com.vetklinik.ui;

import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.KullaniciDao;
import com.vetklinik.dao.MusaitlikDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.CalismaSaati;
import com.vetklinik.model.Enumlar;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.IslemKaydi;
import com.vetklinik.model.Izin;
import com.vetklinik.model.Kullanici;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.grafik.HaftalikPlanGrafik;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * KLİNİK YÖNETİMİ (sadece yönetici): personel hesapları, hekimler ve çalışma saatleri,
 * izinler ve işlem günlüğü. Dört bölüm sekmeli (CardLayout) olarak gösterilir.
 */
public class YonetimPanel extends Sayfa {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private final Kullanici ben;
    private final KullaniciDao kullaniciDao = new KullaniciDao();
    private final VeterinerDao veterinerDao = new VeterinerDao();
    private final MusaitlikDao musaitlikDao = new MusaitlikDao();
    private final GunlukDao gunlukDao = new GunlukDao();

    private final CardLayout sekmeler = new CardLayout();
    private final JPanel sekmeKap = new JPanel(sekmeler);
    private final Map<String, Runnable> yenileyiciler = new LinkedHashMap<>();   // sekme → yenileme işi (Runnable lambda)
    private String aktifSekme;

    public YonetimPanel(Kullanici ben) {
        super("Klinik Yönetimi", "Personel, hekimler ve özgeçmişleri, izinler, kayıt güvenliği ve işlem günlüğü");
        this.ben = ben;
        sekmeKap.setOpaque(false);

        JPanel sekmeCubugu = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        sekmeCubugu.setOpaque(false);
        List<SekmeButonu> butonlar = new ArrayList<>();
        String[][] tanim = {{"Personel", "PATI"}, {"Hekimler ve Çalışma Saatleri", "KOPEK"}, {"Hekim Profilleri", "HAMSTER"},
                {"İzinler", "KEDI"}, {"Güvenlik", "KAPLUMBAGA"}, {"İşlem Günlüğü", "TAVSAN"}};
        HekimProfilSekmesi profil = new HekimProfilSekmesi();
        GuvenlikSekmesi guvenlik = new GuvenlikSekmesi();
        yenileyiciler.put("Hekim Profilleri", profil::yenile);   // ayrı sınıflar da aynı Runnable haritasına girer
        yenileyiciler.put("Güvenlik", guvenlik::yenile);
        JComponent[] icerikler = {personelSekmesi(), hekimSekmesi(), profil, izinSekmesi(), guvenlik, gunlukSekmesi()};
        for (int i = 0; i < tanim.length; i++) {
            String ad = tanim[i][0];
            sekmeKap.add(icerikler[i], ad);
            SekmeButonu b = new SekmeButonu(ad, IkonFabrikasi.ikon(tanim[i][1], null, 22));
            b.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    butonlar.forEach(x -> x.setSecili(x == b));
                    sekmeGoster(ad);
                }
            });
            butonlar.add(b);
            sekmeCubugu.add(b);
        }
        butonlar.get(0).setSecili(true);
        aktifSekme = tanim[0][0];

        icerik.add(sekmeCubugu, BorderLayout.NORTH);
        icerik.add(sekmeKap, BorderLayout.CENTER);
    }

    private void sekmeGoster(String ad) {
        aktifSekme = ad;
        sekmeler.show(sekmeKap, ad);
        yenileyiciler.get(ad).run();
    }

    @Override
    public void yenile() {
        yenileyiciler.get(aktifSekme).run();
    }

    // =====================================================================
    //  1) PERSONEL
    // =====================================================================
    private final DefaultListModel<Kullanici> personelModel = new DefaultListModel<>();
    private final JList<Kullanici> personelListe = new JList<>(personelModel);
    private final JTextField txtGorunen = new JTextField();
    private final JTextField txtKadi = new JTextField();
    private final JComboBox<Rol> cmbRol = new JComboBox<>(Rol.values());
    private final JComboBox<Veteriner> cmbBagliHekim = new JComboBox<>();
    private final JPasswordField txtSifre = new JPasswordField();
    private final JLabel lblRolOzet = new JLabel();
    private Map<Integer, Veteriner> hekimHaritasi = new HashMap<>();

    private JComponent personelSekmesi() {
        personelListe.setCellRenderer(new PersonelHucresi());
        personelListe.setFixedCellHeight(62);
        personelListe.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) personelSecildi(personelListe.getSelectedValue());
        });
        cmbRol.addActionListener(e -> {
            boolean hekim = cmbRol.getSelectedItem() == Rol.VETERINER;
            cmbBagliHekim.setEnabled(hekim);
            if (!hekim) cmbBagliHekim.setSelectedItem(null);
            else if (cmbBagliHekim.getSelectedItem() == null && cmbBagliHekim.getItemCount() > 0) cmbBagliHekim.setSelectedIndex(0);
        });
        DefaultListCellRenderer v = new DefaultListCellRenderer();
        cmbBagliHekim.setRenderer((list, h, i, sec, odak) -> {
            JLabel l = (JLabel) v.getListCellRendererComponent(list, h, i, sec, odak);
            if (h != null) {
                l.setIcon(HekimAvatari.ikon(h.getId(), h.getRenk(), 22));
                l.setText(h.getKisaAd());
            }
            return l;
        });

        YuvarlakPanel listeKart = new YuvarlakPanel(new BorderLayout(0, 8));
        lblRolOzet.setForeground(Tema.SOLUK);
        JPanel listeUst = new JPanel(new BorderLayout());
        listeUst.setOpaque(false);
        listeUst.add(UiYardimci.altBaslik("Personel listesi"), BorderLayout.WEST);
        listeUst.add(lblRolOzet, BorderLayout.EAST);
        listeKart.add(listeUst, BorderLayout.NORTH);
        listeKart.add(UiYardimci.kaydir(personelListe), BorderLayout.CENTER);

        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout(0, 10));
        formKart.add(UiYardimci.altBaslik("Personel hesabı"), BorderLayout.NORTH);
        formKart.add(UiYardimci.form(new String[]{"Ad Soyad", "Kullanıcı adı", "Rol", "Bağlı hekim", "Şifre"},
                new JComponent[]{txtGorunen, txtKadi, cmbRol, cmbBagliHekim, txtSifre}), BorderLayout.CENTER);
        YumusakButon btnYeni = YumusakButon.ikincil("Yeni");
        YumusakButon btnKaydet = new YumusakButon("Kaydet", Tema.NANE_KOYU);
        YumusakButon btnAktif = new YumusakButon("Pasif / Aktif yap", Tema.TURUNCU);
        YumusakButon btnSifre = new YumusakButon("Şifreyi sıfırla", Tema.LAVANTA);
        btnYeni.addActionListener(e -> personelTemizle());
        btnKaydet.addActionListener(e -> personelKaydet());
        btnAktif.addActionListener(e -> personelAktifDegistir());
        btnSifre.addActionListener(e -> sifreSifirla());
        JPanel b = new JPanel(new GridLayout(2, 2, 8, 8));
        b.setOpaque(false);
        b.add(btnYeni);
        b.add(btnKaydet);
        b.add(btnAktif);
        b.add(btnSifre);
        formKart.add(b, BorderLayout.SOUTH);
        formKart.setPreferredSize(new Dimension(0, 330));

        YuvarlakPanel yetkiKart = new YuvarlakPanel(new BorderLayout(0, 6));
        yetkiKart.add(UiYardimci.altBaslik("İş bölümü (rol yetkileri)"), BorderLayout.NORTH);
        yetkiKart.add(new YetkiMatrisi(), BorderLayout.CENTER);

        JPanel sag = new JPanel(new BorderLayout(0, 16));
        sag.setOpaque(false);
        sag.add(formKart, BorderLayout.NORTH);
        sag.add(yetkiKart, BorderLayout.CENTER);
        sag.setPreferredSize(new Dimension(430, 0));

        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.add(listeKart, BorderLayout.CENTER);
        p.add(sag, BorderLayout.EAST);

        yenileyiciler.put("Personel", this::personelYenile);   // METOT REFERANSI
        return p;
    }

    private void personelYenile() {
        try {
            List<Veteriner> hekimler = veterinerDao.tumu();
            hekimHaritasi = new HashMap<>();
            hekimler.forEach(h -> hekimHaritasi.put(h.getId(), h));
            cmbBagliHekim.removeAllItems();
            hekimler.forEach(cmbBagliHekim::addItem);
            Kullanici secili = personelListe.getSelectedValue();
            personelModel.clear();
            List<Kullanici> tum = kullaniciDao.tumu();
            tum.forEach(personelModel::addElement);
            // rol dağılımı: STREAM + groupingBy
            Map<Rol, Long> say = tum.stream().filter(Kullanici::isAktif)
                    .collect(java.util.stream.Collectors.groupingBy(Kullanici::getRol, java.util.stream.Collectors.counting()));
            lblRolOzet.setText(say.getOrDefault(Rol.ADMIN, 0L) + " yönetici · " + say.getOrDefault(Rol.SEKRETER, 0L)
                    + " sekreter · " + say.getOrDefault(Rol.VETERINER, 0L) + " hekim (aktif)");
            if (secili != null) {
                for (int i = 0; i < personelModel.size(); i++) {
                    if (personelModel.get(i).getId() == secili.getId()) personelListe.setSelectedIndex(i);
                }
            } else {
                personelTemizle();
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void personelSecildi(Kullanici k) {
        if (k == null) return;
        txtGorunen.setText(k.getGorunenAd());
        txtKadi.setText(k.getKullaniciAdi());
        txtKadi.setEditable(false);
        cmbRol.setSelectedItem(k.getRol());
        cmbBagliHekim.setEnabled(k.getRol() == Rol.VETERINER);
        cmbBagliHekim.setSelectedItem(k.getVeterinerId() == null ? null : hekimHaritasi.get(k.getVeterinerId()));
        txtSifre.setText("");
    }

    private void personelTemizle() {
        personelListe.clearSelection();
        txtGorunen.setText("");
        txtKadi.setText("");
        txtKadi.setEditable(true);
        cmbRol.setSelectedItem(Rol.SEKRETER);
        txtSifre.setText("");
    }

    private void personelKaydet() {
        try {
            String ad = Dogrulayici.zorunlu("Ad Soyad", txtGorunen.getText());
            Rol rol = (Rol) cmbRol.getSelectedItem();
            Veteriner h = (Veteriner) cmbBagliHekim.getSelectedItem();
            Integer hekim = rol == Rol.VETERINER ? (h == null ? null : h.getId()) : null;
            if (rol == Rol.VETERINER && hekim == null) {
                throw new GecersizVeriException("Bağlı hekim", "Hekim hesabı bir hekim kaydına bağlanmalı.");
            }
            Kullanici secili = personelListe.getSelectedValue();
            if (secili == null) {
                String kadi = Dogrulayici.zorunlu("Kullanıcı adı", txtKadi.getText()).toLowerCase(TR);
                if (!kadi.matches("[a-z0-9._]{3,20}")) {
                    throw new GecersizVeriException("Kullanıcı adı", "Kullanıcı adı 3-20 karakter; harf, rakam, nokta olabilir.");
                }
                String sifre = new String(txtSifre.getPassword());
                if (sifre.length() < 4) throw new GecersizVeriException("Şifre", "Şifre en az 4 karakter olmalı.");
                kullaniciDao.ekle(kadi, sifre, ad, rol, hekim);
                GunlukDao.yaz("Yeni personel hesabı açtı: " + ad + " (" + rol + ")");
            } else {
                if (secili.getId() == ben.getId() && rol != Rol.ADMIN) {
                    throw new GecersizVeriException("Rol", "Kendi yönetici yetkinizi kaldıramazsınız.");
                }
                kullaniciDao.guncelle(secili.getId(), ad, rol, hekim);
                GunlukDao.yaz("Personel bilgisi güncellendi: " + ad);
            }
            personelTemizle();
            personelYenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            if (String.valueOf(e.getMessage()).contains("UNIQUE")) UiYardimci.hata(this, "Bu kullanıcı adı zaten alınmış.");
            else UiYardimci.sqlHatasi(this, e);
        }
    }

    private void personelAktifDegistir() {
        Kullanici k = personelListe.getSelectedValue();
        if (k == null) {
            UiYardimci.hata(this, "Önce listeden bir personel seçin.");
            return;
        }
        try {
            if (k.getId() == ben.getId()) throw new GecersizVeriException("Hesap", "Kendi hesabınızı pasif yapamazsınız.");
            if (k.isAktif() && k.getRol() == Rol.ADMIN && kullaniciDao.aktifYoneticiSayisi() <= 1) {
                throw new GecersizVeriException("Hesap", "Sistemde en az bir aktif yönetici kalmalı.");
            }
            String ne = k.isAktif() ? "pasif yapılsın (giriş yapamaz)" : "yeniden aktif edilsin";
            if (!UiYardimci.onay(this, k.getGorunenAd() + " hesabı " + ne + " mi?")) return;
            kullaniciDao.aktifYap(k.getId(), !k.isAktif());
            GunlukDao.yaz(k.getGorunenAd() + " hesabını " + (k.isAktif() ? "pasif" : "aktif") + " yaptı");
            personelYenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sifreSifirla() {
        Kullanici k = personelListe.getSelectedValue();
        String sifre = new String(txtSifre.getPassword());
        if (k == null) {
            UiYardimci.hata(this, "Önce listeden bir personel seçin.");
            return;
        }
        if (sifre.length() < 4) {
            UiYardimci.hata(this, "Şifre alanına en az 4 karakterlik yeni şifreyi yazın.");
            return;
        }
        try {
            kullaniciDao.sifreSifirla(k.getId(), sifre);
            GunlukDao.yaz(k.getGorunenAd() + " için şifre sıfırladı");
            txtSifre.setText("");
            UiYardimci.bilgi(this, k.getGorunenAd() + " kullanıcısının şifresi değiştirildi."
                    + (k.isKilitli() ? "\nHesabın hatalı giriş kilidi de kaldırıldı." : ""));
            personelYenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** Personel listesi satırı: avatar + ad + kullanıcı adı + rol ve durum rozetleri */
    private class PersonelHucresi extends JPanel implements ListCellRenderer<Kullanici> {
        private final JLabel resim = new JLabel();
        private final JLabel ad = new JLabel();
        private final JLabel alt = new JLabel();
        private final Rozet rol = new Rozet("", Tema.NANE);
        private final Rozet durum = new Rozet("", Tema.YESIL);

        PersonelHucresi() {
            super(new BorderLayout(12, 0));
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.CIZGI),
                    BorderFactory.createEmptyBorder(6, 10, 6, 10)));
            ad.setFont(Tema.KALIN);
            alt.setFont(Tema.KUCUK);
            alt.setForeground(Tema.SOLUK);
            JPanel orta = new JPanel(new GridLayout(2, 1));
            orta.setOpaque(false);
            orta.add(ad);
            orta.add(alt);
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 12));
            sag.setOpaque(false);
            sag.add(rol);
            sag.add(durum);
            add(resim, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(sag, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Kullanici> l, Kullanici k, int i, boolean sec, boolean odak) {
            Veteriner h = k.getVeterinerId() == null ? null : hekimHaritasi.get(k.getVeterinerId());
            resim.setIcon(h != null ? HekimAvatari.ikon(h.getId(), h.getRenk(), 44)
                    : IkonFabrikasi.ikon("PATI", String.format("#%06X", k.getRol().getRenk()), 44));
            ad.setText(k.getGorunenAd() + (k.getId() == ben.getId() ? "  (siz)" : ""));
            ad.setForeground(k.isAktif() ? Tema.METIN : Tema.SOLUK);
            alt.setText("@" + k.getKullaniciAdi() + (h != null ? "  ·  " + h.getUzmanlik() : "")
                    + "  ·  son giriş: " + (k.getSonGiris() == null ? "hiç" : k.getSonGiris().substring(0, 16)));
            rol.guncelle(k.getRol().toString(), new Color(k.getRol().getRenk()));
            if (k.isKilitli()) durum.guncelle("Kilitli", Tema.KIRMIZI);
            else durum.guncelle(k.isAktif() ? "Aktif" : "Pasif", k.isAktif() ? Tema.YESIL : Tema.SOLUK);
            setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : Tema.KART);
            return this;
        }
    }

    /**
     * Rol yetkilerini tablo gibi çizer. Her satır bir Predicate<Rol> (Rol enum'unun metot referansı):
     * yetkiler kodda tek yerde tanımlı, ekran doğrudan oradan okur.
     */
    private static class YetkiMatrisi extends JComponent {
        private final Map<String, Predicate<Rol>> yetkiler = new LinkedHashMap<>();

        YetkiMatrisi() {
            yetkiler.put("Sahip / hasta kaydı", Rol::sahipYonetebilir);
            yetkiler.put("Randevu verme, iptal", Rol::randevuVerebilir);
            yetkiler.put("Muayene, teşhis, tedavi", Rol::muayeneEdebilir);
            yetkiler.put("Teşhis/tedaviyi görme", Rol::tibbiKayitGorebilir);
            yetkiler.put("Aşı uygulama", Rol::asiUygulayabilir);
            yetkiler.put("Ödemeler, tahsilat", Rol::odemeGorebilir);
            yetkiler.put("Ödeme iadesi", Rol::iadeYapabilir);
            yetkiler.put("Genel durum raporları", Rol::raporGorebilir);
            yetkiler.put("Personel ve işleyiş yönetimi", Rol::yonetimGorebilir);
            yetkiler.put("Güvenlik ve erişim günlüğü", Rol::guvenlikGorebilir);
            yetkiler.put("Kayıt silme", Rol::silebilir);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            Rol[] roller = {Rol.ADMIN, Rol.SEKRETER, Rol.VETERINER};
            int solW = getWidth() - roller.length * 76;
            int satirH = Math.min(30, (getHeight() - 30) / yetkiler.size());
            g2.setFont(Tema.KALIN.deriveFont(11.5f));
            for (int r = 0; r < roller.length; r++) {
                String ad = roller[r] == Rol.VETERINER ? "Hekim" : roller[r].toString();
                int cx = solW + r * 76 + 38;
                g2.setColor(Tema.acik(new Color(roller[r].getRenk()), 0.55));
                g2.fillRoundRect(cx - 34, 2, 68, 22, 22, 22);
                g2.setColor(Tema.METIN);
                g2.drawString(ad, cx - g2.getFontMetrics().stringWidth(ad) / 2, 17);
            }
            int y = 30;
            int i = 0;
            for (Map.Entry<String, Predicate<Rol>> e : yetkiler.entrySet()) {
                if (i++ % 2 == 0) {
                    g2.setColor(new Color(0xFFF8F1));
                    g2.fillRoundRect(0, y, getWidth(), satirH, 10, 10);
                }
                g2.setFont(Tema.NORMAL);
                g2.setColor(Tema.METIN);
                g2.drawString(e.getKey(), 8, y + satirH / 2 + 5);
                for (int r = 0; r < roller.length; r++) {
                    int cx = solW + r * 76 + 38, cy = y + satirH / 2;
                    if (e.getValue().test(roller[r])) {
                        g2.setColor(Tema.acik(Tema.NANE, 0.45));
                        g2.fillOval(cx - 10, cy - 10, 20, 20);
                        g2.setColor(Tema.NANE_KOYU);
                        g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                        g2.drawPolyline(new int[]{cx - 5, cx - 1, cx + 5}, new int[]{cy, cy + 4, cy - 4}, 3);
                    } else {
                        g2.setColor(new Color(0xE8DCD0));
                        g2.fillRoundRect(cx - 5, cy - 1, 10, 3, 3, 3);
                    }
                }
                y += satirH;
            }
            g2.dispose();
        }
    }

    // =====================================================================
    //  2) HEKİMLER VE ÇALIŞMA SAATLERİ
    // =====================================================================
    private static final String[] RENKLER = {"#7FCDBB", "#9CC9F0", "#F6A6C1", "#FFD97D", "#B9A7E8", "#FFB39E", "#A8D58A"};
    private static final List<LocalTime> SAAT_SECENEK = new ArrayList<>();
    static {
        for (LocalTime t = LocalTime.of(7, 0); !t.isAfter(LocalTime.of(21, 0)); t = t.plusMinutes(30)) SAAT_SECENEK.add(t);
    }

    private final DefaultListModel<Veteriner> hekimModel = new DefaultListModel<>();
    private final JList<Veteriner> hekimListe = new JList<>(hekimModel);
    private final JTextField txtHAd = new JTextField();
    private final JTextField txtHSoyad = new JTextField();
    private final JTextField txtHTel = new JTextField();
    private final JTextField txtHUcret = new JTextField();
    private final JComboBox<String> cmbUzmanlik = new JComboBox<>(Enumlar.UZMANLIKLAR);
    private String seciliRenk = RENKLER[0];
    private final JPanel renkSecici = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JCheckBox[] gunCalisiyor = new JCheckBox[7];
    private final JComboBox<LocalTime>[] gunBas = yeniComboDizisi();
    private final JComboBox<LocalTime>[] gunBit = yeniComboDizisi();
    private final HaftalikPlanGrafik planGrafigi = new HaftalikPlanGrafik("Kliniğin haftalık çalışma çizelgesi");

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static JComboBox<LocalTime>[] yeniComboDizisi() {
        JComboBox<LocalTime>[] d = new JComboBox[7];   // generic dizi oluşturma (unchecked)
        for (int i = 0; i < 7; i++) d[i] = new JComboBox<>(SAAT_SECENEK.toArray(new LocalTime[0]));
        return d;
    }

    private JComponent hekimSekmesi() {
        cmbUzmanlik.setEditable(true);
        hekimListe.setFixedCellHeight(58);
        DefaultListCellRenderer v = new DefaultListCellRenderer();
        hekimListe.setCellRenderer((list, h, i, sec, odak) -> {
            JLabel l = (JLabel) v.getListCellRendererComponent(list, h, i, sec, odak);
            l.setIcon(HekimAvatari.ikon(h.getId(), h.getRenk(), 44));
            l.setText("<html><b>" + h.getKisaAd() + "</b><br><font color='#9A8C80'>" + h.getUzmanlik() + "</font></html>");
            l.setIconTextGap(10);
            l.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            l.setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : Tema.KART);
            return l;
        });
        hekimListe.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) hekimSecildi(hekimListe.getSelectedValue());
        });

        YuvarlakPanel listeKart = new YuvarlakPanel(new BorderLayout(0, 8));
        listeKart.add(UiYardimci.altBaslik("Hekimlerimiz"), BorderLayout.NORTH);
        listeKart.add(UiYardimci.kaydir(hekimListe), BorderLayout.CENTER);
        YumusakButon btnYeni = new YumusakButon("+ Yeni hekim", Tema.SEFTALI);
        btnYeni.addActionListener(e -> hekimTemizle());
        listeKart.add(btnYeni, BorderLayout.SOUTH);
        listeKart.setPreferredSize(new Dimension(270, 0));

        // renk seçici: pastel daireler
        renkSecici.setOpaque(false);
        for (String r : RENKLER) {
            JComponent daire = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Tema.antialias(g2);
                    g2.setColor(Color.decode(r));
                    g2.fillOval(3, 3, 20, 20);
                    if (r.equals(seciliRenk)) {
                        g2.setColor(Tema.METIN);
                        g2.setStroke(new BasicStroke(2f));
                        g2.drawOval(1, 1, 24, 24);
                    }
                    g2.dispose();
                }
            };
            daire.setPreferredSize(new Dimension(26, 26));
            daire.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            daire.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) {
                    seciliRenk = r;
                    renkSecici.repaint();
                }
            });
            renkSecici.add(daire);
        }

        YuvarlakPanel bilgiKart = new YuvarlakPanel(new BorderLayout(0, 8));
        bilgiKart.add(UiYardimci.altBaslik("Hekim bilgileri"), BorderLayout.NORTH);
        bilgiKart.add(UiYardimci.form(new String[]{"Ad", "Soyad", "Uzmanlık", "Telefon", "Muayene ücreti (TL)", "Avatar rengi"},
                new JComponent[]{txtHAd, txtHSoyad, cmbUzmanlik, txtHTel, txtHUcret, renkSecici}), BorderLayout.CENTER);

        // haftalık çalışma saatleri düzenleyici
        JPanel gunler = new JPanel(new GridLayout(7, 1, 0, 4));
        gunler.setOpaque(false);
        for (int i = 0; i < 7; i++) {
            final int g = i;
            gunCalisiyor[i] = new JCheckBox(DayOfWeek.of(i + 1).getDisplayName(TextStyle.FULL, TR));
            gunCalisiyor[i].setOpaque(false);
            gunCalisiyor[i].setFont(Tema.KALIN);
            gunCalisiyor[i].addActionListener(e -> {
                gunBas[g].setEnabled(gunCalisiyor[g].isSelected());
                gunBit[g].setEnabled(gunCalisiyor[g].isSelected());
            });
            JPanel satir = new JPanel(new BorderLayout(8, 0));
            satir.setOpaque(false);
            gunCalisiyor[i].setPreferredSize(new Dimension(110, 26));
            JPanel saatler = new JPanel(new GridLayout(1, 3, 4, 0));
            saatler.setOpaque(false);
            saatler.add(gunBas[i]);
            JLabel tire = new JLabel("–", SwingConstants.CENTER);
            saatler.add(tire);
            saatler.add(gunBit[i]);
            satir.add(gunCalisiyor[i], BorderLayout.WEST);
            satir.add(saatler, BorderLayout.CENTER);
            gunler.add(satir);
        }
        YuvarlakPanel planKart = new YuvarlakPanel(new BorderLayout(0, 8));
        planKart.add(UiYardimci.altBaslik("Haftalık çalışma saatleri"), BorderLayout.NORTH);
        planKart.add(gunler, BorderLayout.CENTER);
        JLabel not = new JLabel("<html><font color='#9A8C80'>12:00–13:00 öğle arası; online randevu bu saatlere göre açılır.</font></html>");
        not.setFont(Tema.KUCUK);
        planKart.add(not, BorderLayout.SOUTH);

        YumusakButon btnKaydet = new YumusakButon("Hekimi ve saatlerini kaydet", Tema.NANE_KOYU);
        YumusakButon btnSil = new YumusakButon("Hekimi sil", Tema.KIRMIZI);
        btnKaydet.addActionListener(e -> hekimKaydet());
        btnSil.addActionListener(e -> hekimSil());
        JPanel butonlar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        butonlar.setOpaque(false);
        butonlar.add(btnSil);
        butonlar.add(btnKaydet);

        JPanel formlar = new JPanel(new GridLayout(1, 2, 16, 0));
        formlar.setOpaque(false);
        formlar.add(bilgiKart);
        formlar.add(planKart);
        JPanel orta = new JPanel(new BorderLayout(0, 10));
        orta.setOpaque(false);
        orta.add(formlar, BorderLayout.CENTER);
        orta.add(butonlar, BorderLayout.SOUTH);

        JPanel ust = new JPanel(new BorderLayout(16, 0));
        ust.setOpaque(false);
        ust.add(listeKart, BorderLayout.WEST);
        ust.add(orta, BorderLayout.CENTER);

        YuvarlakPanel grafikKart = new YuvarlakPanel(new BorderLayout());
        grafikKart.add(planGrafigi);
        planGrafigi.aciklamaEkle("Üzerine gelince saatler görünür. Kesikli kapsül = bu hafta izinli.");

        JPanel p = new JPanel(new GridLayout(2, 1, 0, 16));
        p.setOpaque(false);
        p.add(ust);
        p.add(grafikKart);
        yenileyiciler.put("Hekimler ve Çalışma Saatleri", this::hekimYenile);
        return p;
    }

    private void hekimYenile() {
        try {
            Veteriner secili = hekimListe.getSelectedValue();
            List<Veteriner> hekimler = veterinerDao.tumu();
            hekimModel.clear();
            hekimler.forEach(hekimModel::addElement);
            if (secili != null) hekimListe.setSelectedValue(secili, true);
            else if (!hekimler.isEmpty()) hekimListe.setSelectedIndex(0);

            Map<Integer, Map<DayOfWeek, CalismaSaati>> planlar = new HashMap<>();
            for (Veteriner v : hekimler) planlar.put(v.getId(), musaitlikDao.haftalikPlan(v.getId()));
            planGrafigi.setVeri(hekimler, planlar, buHaftakiIzinler());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private Set<String> buHaftakiIzinler() throws SQLException {
        Set<String> s = new HashSet<>();
        LocalDate pzt = LocalDate.now().with(DayOfWeek.MONDAY);
        for (Izin i : musaitlikDao.izinler()) {
            if (!i.tarih().isBefore(pzt) && i.tarih().isBefore(pzt.plusDays(7))) {
                s.add(i.veterinerId() + "|" + i.tarih().getDayOfWeek());
            }
        }
        return s;
    }

    private void hekimSecildi(Veteriner v) {
        if (v == null) return;
        txtHAd.setText(v.getAd());
        txtHSoyad.setText(v.getSoyad());
        txtHTel.setText(v.getTelefon());
        txtHUcret.setText(String.valueOf((long) v.getMuayeneUcreti()));
        cmbUzmanlik.setSelectedItem(v.getUzmanlik());
        seciliRenk = v.getRenk();
        renkSecici.repaint();
        try {
            planiForma(musaitlikDao.haftalikPlan(v.getId()));
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void planiForma(Map<DayOfWeek, CalismaSaati> plan) {
        for (int i = 0; i < 7; i++) {
            CalismaSaati c = plan.get(DayOfWeek.of(i + 1));
            gunCalisiyor[i].setSelected(c != null);
            gunBas[i].setSelectedItem(c != null ? c.baslangic() : LocalTime.of(9, 0));
            gunBit[i].setSelectedItem(c != null ? c.bitis() : LocalTime.of(17, 0));
            gunBas[i].setEnabled(c != null);
            gunBit[i].setEnabled(c != null);
        }
    }

    private void hekimTemizle() {
        hekimListe.clearSelection();
        txtHAd.setText("");
        txtHSoyad.setText("");
        txtHTel.setText("");
        txtHUcret.setText("600");
        seciliRenk = RENKLER[hekimModel.size() % RENKLER.length];
        renkSecici.repaint();
        Map<DayOfWeek, CalismaSaati> varsayilan = new HashMap<>();
        for (int g = 1; g <= 5; g++) {
            varsayilan.put(DayOfWeek.of(g), new CalismaSaati(0, DayOfWeek.of(g), LocalTime.of(9, 0), LocalTime.of(17, 0)));
        }
        planiForma(varsayilan);
        txtHAd.requestFocus();
    }

    private void hekimKaydet() {
        try {
            Veteriner secili = hekimListe.getSelectedValue();
            Veteriner v = new Veteriner(secili == null ? 0 : secili.getId(),
                    Dogrulayici.zorunlu("Ad", txtHAd.getText()), Dogrulayici.zorunlu("Soyad", txtHSoyad.getText()),
                    Dogrulayici.telefon(txtHTel.getText()), String.valueOf(cmbUzmanlik.getSelectedItem()), seciliRenk);
            Double ucret = Dogrulayici.ondalik("Muayene ücreti", txtHUcret.getText(), 0, 100_000);
            v.setMuayeneUcreti(ucret == null ? 0 : ucret);
            List<CalismaSaati> plan = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                if (!gunCalisiyor[i].isSelected()) continue;
                LocalTime b = (LocalTime) gunBas[i].getSelectedItem(), s = (LocalTime) gunBit[i].getSelectedItem();
                if (!b.isBefore(s)) {
                    throw new GecersizVeriException("Saat", gunCalisiyor[i].getText() + ": başlangıç bitişten önce olmalı.");
                }
                plan.add(new CalismaSaati(v.getId(), DayOfWeek.of(i + 1), b, s));
            }
            if (secili == null) veterinerDao.ekle(v);
            else veterinerDao.guncelle(v);
            musaitlikDao.planKaydet(v.getId(), plan);
            GunlukDao.yaz((secili == null ? "Yeni hekim ekledi: " : "Hekim ve çalışma saatleri güncellendi: ") + v.getKisaAd());
            UiYardimci.bilgi(this, v.getKisaAd() + " kaydedildi. Haftada " + plan.size() + " gün çalışıyor.");
            hekimListe.clearSelection();
            hekimYenile();
            hekimListe.setSelectedValue(v, true);
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void hekimSil() {
        Veteriner v = hekimListe.getSelectedValue();
        if (v == null) {
            UiYardimci.hata(this, "Önce bir hekim seçin.");
            return;
        }
        if (!UiYardimci.onay(this, v.getKisaAd() + " silinsin mi?\n(Muayene kaydı olan hekim silinemez.)")) return;
        try {
            veterinerDao.sil(v.getId());
            GunlukDao.yaz("Hekimi sildi: " + v.getKisaAd());
            hekimListe.clearSelection();
            hekimYenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);   // FOREIGN KEY → anlaşılır mesaj
        }
    }

    // =====================================================================
    //  3) İZİNLER
    // =====================================================================
    private final JComboBox<Veteriner> cmbIzinHekim = new JComboBox<>();
    private final JTextField txtIzinTarih = new JTextField();
    private final JTextField txtIzinAciklama = new JTextField("Yıllık izin");
    private final DefaultTableModel izinModel = UiYardimci.model("ID", "Tarih", "Gün", "Hekim", "Açıklama", "Bekleyen randevu");
    private final JTable izinTablo = UiYardimci.tablo(izinModel);
    private List<Izin> izinler = new ArrayList<>();

    private JComponent izinSekmesi() {
        DefaultListCellRenderer v = new DefaultListCellRenderer();
        cmbIzinHekim.setRenderer((list, h, i, sec, odak) -> {
            JLabel l = (JLabel) v.getListCellRendererComponent(list, h, i, sec, odak);
            if (h != null) {
                l.setIcon(HekimAvatari.ikon(h.getId(), h.getRenk(), 24));
                l.setText(h.getKisaAd());
            }
            return l;
        });
        txtIzinTarih.setText(LocalDate.now().plusDays(1).toString());
        JPanel hizli = new JPanel(new GridLayout(1, 3, 6, 0));
        hizli.setOpaque(false);
        for (int gun : new int[]{1, 7, 30}) {
            YumusakButon b = YumusakButon.ikincil(gun == 1 ? "Yarın" : gun == 7 ? "+1 hafta" : "+1 ay");
            b.setBorder(BorderFactory.createEmptyBorder(7, 4, 7, 4));
            b.addActionListener(e -> txtIzinTarih.setText(LocalDate.now().plusDays(gun).toString()));
            hizli.add(b);
        }
        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout(0, 10));
        formKart.add(UiYardimci.altBaslik("İzin ekle"), BorderLayout.NORTH);
        formKart.add(UiYardimci.form(new String[]{"Hekim", "Tarih", "", "Açıklama"},
                new JComponent[]{cmbIzinHekim, txtIzinTarih, hizli, txtIzinAciklama}), BorderLayout.CENTER);
        YumusakButon btnEkle = new YumusakButon("İzni kaydet", Tema.NANE_KOYU);
        btnEkle.addActionListener(e -> izinEkle());
        JComponent kedi = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Illustrasyon.uyuyanKedi((Graphics2D) g, getWidth() / 2.0 - 60, 0, 120);
            }
        };
        kedi.setPreferredSize(new Dimension(200, 110));
        JPanel alt = new JPanel(new BorderLayout(0, 10));
        alt.setOpaque(false);
        alt.add(kedi, BorderLayout.CENTER);
        alt.add(btnEkle, BorderLayout.SOUTH);
        formKart.add(alt, BorderLayout.SOUTH);
        formKart.setPreferredSize(new Dimension(340, 0));

        UiYardimci.idGizle(izinTablo);
        izinTablo.getColumnModel().getColumn(3).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sec, boolean odak, int r, int c) {
                super.getTableCellRendererComponent(t, val, sec, odak, r, c);
                Izin iz = izinler.get(t.convertRowIndexToModel(r));
                String renk = hekimRengi(iz.veterinerId());
                setIcon(HekimAvatari.ikon(iz.veterinerId(), renk, 28));
                setIconTextGap(8);
                setFont(Tema.KALIN);
                return this;
            }
        });
        izinTablo.setRowHeight(38);
        UiYardimci.genislikler(izinTablo, 0, 90, 90, 180, 200, 120);
        YumusakButon btnSil = new YumusakButon("İzni kaldır", Tema.KIRMIZI);
        btnSil.addActionListener(e -> izinSil());
        JPanel islem = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        islem.setOpaque(false);
        JLabel ipucu = new JLabel("İzinli günde online portalda o hekimden randevu alınamaz.   ");
        ipucu.setForeground(Tema.SOLUK);
        islem.add(ipucu);
        islem.add(btnSil);
        YuvarlakPanel tabloKart = new YuvarlakPanel(new BorderLayout(0, 10));
        tabloKart.add(UiYardimci.altBaslik("Planlanan izinler"), BorderLayout.NORTH);
        tabloKart.add(UiYardimci.kaydir(izinTablo), BorderLayout.CENTER);
        tabloKart.add(islem, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.add(formKart, BorderLayout.WEST);
        p.add(tabloKart, BorderLayout.CENTER);
        yenileyiciler.put("İzinler", this::izinYenile);
        return p;
    }

    private final Map<Integer, String> renkOnbellegi = new HashMap<>();

    private String hekimRengi(int id) {
        return renkOnbellegi.getOrDefault(id, "#7FCDBB");
    }

    private void izinYenile() {
        try {
            Object s = cmbIzinHekim.getSelectedItem();
            cmbIzinHekim.removeAllItems();
            for (Veteriner v : veterinerDao.tumu()) {
                cmbIzinHekim.addItem(v);
                renkOnbellegi.put(v.getId(), v.getRenk());
            }
            if (s != null) cmbIzinHekim.setSelectedItem(s);
            izinler = musaitlikDao.izinler();
            izinModel.setRowCount(0);
            for (Izin i : izinler) {
                int bekleyen = musaitlikDao.izinGunuRandevuSayisi(i.veterinerId(), i.tarih());
                izinModel.addRow(new Object[]{i.id(), i.tarih(), i.tarih().getDayOfWeek().getDisplayName(TextStyle.FULL, TR),
                        "Dr. " + i.veterinerAdi(), i.aciklama(), bekleyen == 0 ? "—" : bekleyen + " randevu (aranmalı)"});
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void izinEkle() {
        try {
            Veteriner v = (Veteriner) cmbIzinHekim.getSelectedItem();
            if (v == null) throw new GecersizVeriException("Hekim", "Hekim seçiniz.");
            LocalDate t = Dogrulayici.tarih("Tarih", txtIzinTarih.getText());
            if (t.isBefore(LocalDate.now())) throw new GecersizVeriException("Tarih", "Geçmiş bir güne izin eklenemez.");
            int bekleyen = musaitlikDao.izinGunuRandevuSayisi(v.getId(), t);
            if (bekleyen > 0 && !UiYardimci.onay(this, v.getKisaAd() + " için o gün " + bekleyen
                    + " bekleyen randevu var.\nİzin yine de eklensin mi? (Sekreter sahipleri arayıp randevuyu taşımalı.)")) {
                return;
            }
            musaitlikDao.izinEkle(v.getId(), t, txtIzinAciklama.getText().trim());
            GunlukDao.yaz(v.getKisaAd() + " için izin eklendi (" + t + ")");
            izinYenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            if (String.valueOf(e.getMessage()).contains("UNIQUE")) UiYardimci.hata(this, "Bu hekim o gün zaten izinli.");
            else UiYardimci.sqlHatasi(this, e);
        }
    }

    private void izinSil() {
        int id = UiYardimci.seciliId(izinTablo);
        if (id < 0) {
            UiYardimci.hata(this, "Önce tablodan bir izin seçin.");
            return;
        }
        try {
            musaitlikDao.izinSil(id);
            GunlukDao.yaz("Bir hekim iznini kaldırdı (#" + id + ")");
            izinYenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    // =====================================================================
    //  4) İŞLEM GÜNLÜĞÜ
    // =====================================================================
    private final DefaultListModel<IslemKaydi> gunlukModel = new DefaultListModel<>();
    private final JTextField txtGunlukAra = new JTextField(18);
    private List<IslemKaydi> gunlukTum = new ArrayList<>();

    private JComponent gunlukSekmesi() {
        JList<IslemKaydi> liste = new JList<>(gunlukModel);
        liste.setCellRenderer(new YoneticiPanosu.GunlukHucresi());
        txtGunlukAra.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { gunlukFiltrele(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { gunlukFiltrele(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { gunlukFiltrele(); }
        });
        JPanel ust = new JPanel(new BorderLayout(10, 0));
        ust.setOpaque(false);
        ust.add(UiYardimci.altBaslik("Kim, ne zaman, ne yaptı?"), BorderLayout.WEST);
        JPanel ara = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        ara.setOpaque(false);
        ara.add(new JLabel("Ara:"));
        ara.add(txtGunlukAra);
        ust.add(ara, BorderLayout.EAST);
        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 10));
        kart.add(ust, BorderLayout.NORTH);
        kart.add(UiYardimci.kaydir(liste), BorderLayout.CENTER);
        yenileyiciler.put("İşlem Günlüğü", () -> {   // LAMBDA
            try {
                gunlukTum = gunlukDao.son(300);
                gunlukFiltrele();
            } catch (SQLException e) {
                UiYardimci.sqlHatasi(this, e);
            }
        });
        return kart;
    }

    private void gunlukFiltrele() {
        String k = txtGunlukAra.getText().trim().toLowerCase(TR);
        gunlukModel.clear();
        gunlukTum.stream()
                .filter(g -> k.isEmpty() || (g.kullanici() + " " + g.islem()).toLowerCase(TR).contains(k))
                .forEach(gunlukModel::addElement);
    }

    // =====================================================================
    /** Hap şeklinde sekme butonu */
    private static class SekmeButonu extends JLabel {
        private boolean secili;

        SekmeButonu(String yazi, Icon ikon) {
            super(yazi, ikon, SwingConstants.LEFT);
            setFont(Tema.KALIN);
            setForeground(Tema.METIN);
            setIconTextGap(8);
            setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setSecili(boolean s) {
            secili = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            g2.setColor(secili ? Color.WHITE : new Color(255, 255, 255, 0));
            if (secili) {
                g2.setColor(new Color(150, 110, 80, 22));
                g2.fillRoundRect(0, 2, getWidth(), getHeight() - 1, getHeight(), getHeight());
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 2, getHeight(), getHeight());
            } else {
                g2.setColor(Tema.acik(Tema.YAN_MENU, 0.2));
                g2.fillRoundRect(0, 0, getWidth(), getHeight() - 2, getHeight(), getHeight());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
