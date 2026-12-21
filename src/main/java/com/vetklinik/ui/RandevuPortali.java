package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.MusaitlikDao;
import com.vetklinik.dao.PortalDao;
import com.vetklinik.dao.PortalDao.KimlikSonucu;
import com.vetklinik.dao.TurIrkDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.CalismaSaati;
import com.vetklinik.model.Enumlar.Cinsiyet;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Irk;
import com.vetklinik.model.Izin;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.model.Sahip;
import com.vetklinik.model.Tur;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.bilesen.BosDurum;
import com.vetklinik.ui.bilesen.PatiPuan;
import com.vetklinik.ui.bilesen.SaatIzgarasi;
import com.vetklinik.ui.bilesen.TarihSeridi;
import com.vetklinik.ui.grafik.HaftalikPlanGrafik;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;
import com.vetklinik.util.FotoUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * HERKESE AÇIK, ŞİFRESİZ ONLINE RANDEVU PORTALI (web sitesi görünümünde).
 * Hayvan sahibi; TC Kimlik No + telefonla tanınır, hayvanını seçer (veya ekler),
 * hekimin BOŞ saatlerinden birini seçer ve randevusunu onaylar.
 * "Randevularım" bölümünden randevusunu görüp iptal edebilir.
 */
public class RandevuPortali extends JFrame {

    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final Color PEMBE_KOYU = new Color(0xE987A8);

    private final PortalDao portalDao = new PortalDao();
    private final MusaitlikDao musaitlikDao = new MusaitlikDao();
    private final VeterinerDao veterinerDao = new VeterinerDao();
    private final HayvanDao hayvanDao = new HayvanDao();
    private final TurIrkDao turIrkDao = new TurIrkDao();
    private final AnketDao anketDao = new AnketDao();

    // ---- Sihirbaz durumu ----
    private Sahip sahip;
    private Hayvan hayvan;
    private Veteriner hekim;
    private int adim;   // 0..4
    private final JComponent manzara = new Manzara();   // üstteki sevimli manzara resmi

    private final CardLayout sayfalar = new CardLayout();
    private final JPanel sayfaKap = new JPanel(sayfalar);
    private final List<NavLink> navLinkler = new ArrayList<>();
    /** Sahiplerin hekimleri değerlendirdiği sekme ("Randevu al" düğmesi sihirbaza döner) */
    private final DegerlendirmePaneli degerlendirme = new DegerlendirmePaneli(() -> sayfaGoster("Randevu Al"));

    public RandevuPortali() {
        super("PatiVet Online Randevu");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 820);
        setMinimumSize(new Dimension(1100, 760));
        setLocationRelativeTo(null);
        getContentPane().setBackground(Tema.ARKA_PLAN);
        setLayout(new BorderLayout());

        sayfaKap.setOpaque(false);
        sayfaKap.add(randevuSayfasi(), "Randevu Al");
        sayfaKap.add(randevularimSayfasi(), "Randevularım");
        sayfaKap.add(hekimlerSayfasi(), "Hekimlerimiz");
        sayfaKap.add(degerlendirme, "Memnuniyet Anketi");

        JPanel govde = new JPanel(new BorderLayout());
        govde.setOpaque(false);
        govde.add(manzara, BorderLayout.NORTH);
        govde.add(sayfaKap, BorderLayout.CENTER);

        add(ustCubuk(), BorderLayout.NORTH);
        add(govde, BorderLayout.CENTER);
        sayfaGoster("Randevu Al");
    }

    // ===================================================================
    //  ÜST ÇUBUK (web sitesi menüsü)
    // ===================================================================
    private JComponent ustCubuk() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.CIZGI),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)));
        JLabel logo = new JLabel("PatiVet", IkonFabrikasi.ikon("PATI", "#FFA08A", 34), SwingConstants.LEFT);
        logo.setFont(Tema.BASLIK);
        logo.setIconTextGap(8);
        JLabel rozet = new JLabel("  Online Randevu  ");
        rozet.setOpaque(true);
        rozet.setBackground(Tema.acik(Tema.PEMBE, 0.6));
        rozet.setForeground(Tema.koyu(PEMBE_KOYU, 0.3));
        rozet.setFont(Tema.KALIN.deriveFont(11f));
        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        sol.setOpaque(false);
        sol.add(logo);
        sol.add(rozet);

        JPanel orta = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 4));
        orta.setOpaque(false);
        for (String s : new String[]{"Randevu Al", "Randevularım", "Hekimlerimiz", "Memnuniyet Anketi"}) {
            NavLink l = new NavLink(s);
            l.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { sayfaGoster(s); }
            });
            navLinkler.add(l);
            orta.add(l);
        }
        YumusakButon personel = YumusakButon.ikincil("Personel Girişi");
        personel.addActionListener(e -> {
            dispose();
            new GirisEkrani().setVisible(true);
        });
        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        sag.setOpaque(false);
        sag.add(personel);
        p.add(sol, BorderLayout.WEST);
        p.add(orta, BorderLayout.CENTER);
        p.add(sag, BorderLayout.EAST);
        return p;
    }

    private void sayfaGoster(String ad) {
        sayfalar.show(sayfaKap, ad);
        navLinkler.forEach(l -> l.setSecili(l.getText().equals(ad)));
        if (ad.equals("Hekimlerimiz")) hekimleriYukle();
        if (ad.equals("Memnuniyet Anketi")) degerlendirme.yenile();
        // Manzara resmi ödeme adımında ve memnuniyet sekmesinde yer açmak için gizlenir
        manzara.setVisible(ad.equals("Randevu Al") ? adim != 4 : !ad.equals("Memnuniyet Anketi"));
    }

    /** Menü bağlantısı: altı çizgili seçili görünüm */
    private static class NavLink extends JLabel {
        private boolean secili, uzerinde;

        NavLink(String s) {
            super(s);
            setFont(Tema.KALIN.deriveFont(14f));
            setForeground(Tema.METIN);
            setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { uzerinde = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { uzerinde = false; repaint(); }
            });
        }

        void setSecili(boolean s) { secili = s; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            if (secili || uzerinde) {
                g2.setColor(secili ? Tema.acik(Tema.NANE, 0.7) : Tema.acik(Tema.NANE, 0.88));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Sayfanın üstündeki manzara ve slogan */
    private static class Manzara extends JComponent {
        Manzara() { setPreferredSize(new Dimension(0, 178)); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            Illustrasyon.portalManzarasi(g2, getWidth(), getHeight());
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.DEV.deriveFont(28f));
            g2.drawString("Patili dostunuza online randevu", 40, 66);
            g2.setFont(Tema.ALT_BASLIK.deriveFont(15f));
            g2.setColor(Tema.koyu(Tema.NANE_KOYU, 0.2));
            g2.drawString("Şifre yok, üyelik yok · TC ve telefonla 1 dakikada", 42, 96);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.SOLUK);
            g2.drawString("Hekimlerimizin sadece müsait saatleri gösterilir.", 42, 120);
            g2.dispose();
        }
    }

    // ===================================================================
    //  RANDEVU AL (4 adımlı sihirbaz)
    // ===================================================================
    private final AdimGostergesi adimGostergesi = new AdimGostergesi(
            "Bilgileriniz", "Patili dostunuz", "Hekim ve saat", "Onay", "Ödeme");
    private final CardLayout adimlar = new CardLayout();
    private final JPanel adimKap = new JPanel(adimlar);
    private final YumusakButon btnGeri = YumusakButon.ikincil("← Geri");
    private final YumusakButon btnDevam = new YumusakButon("Devam  →", Tema.NANE_KOYU);
    private JPanel altCubuk;

    private JComponent randevuSayfasi() {
        adimKap.setOpaque(false);
        adimKap.add(adim1(), "0");
        adimKap.add(adim2(), "1");
        adimKap.add(adim3(), "2");
        adimKap.add(adim4(), "3");
        adimKap.add(odemeAdimi(), "4");
        adimKap.add(adim5(), "5");

        btnGeri.addActionListener(e -> adimaGit(adim - 1));
        btnDevam.addActionListener(e -> devam());
        altCubuk = new JPanel(new BorderLayout());
        altCubuk.setOpaque(false);
        altCubuk.add(btnGeri, BorderLayout.WEST);
        altCubuk.add(btnDevam, BorderLayout.EAST);

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 40, 18, 40));
        p.add(adimGostergesi, BorderLayout.NORTH);
        p.add(adimKap, BorderLayout.CENTER);
        p.add(altCubuk, BorderLayout.SOUTH);
        adimaGit(0);
        return p;
    }

    private void adimaGit(int i) {
        if (i < 0) return;
        adim = i;
        adimlar.show(adimKap, String.valueOf(i));
        adimGostergesi.setAdim(i);
        btnGeri.setVisible(i > 0 && i < 4);
        btnDevam.setVisible(i < 4);
        btnDevam.setText(i == 3 ? "Randevuyu onayla ve ödemeye geç" : "Devam  →");
        manzara.setVisible(i != 4);   // ödeme adımında yer açmak için manzara gizlenir
        altCubuk.setVisible(i < 4);   // ödeme ve tamam adımlarının kendi butonları var
        if (i == 1) hayvanlariGoster();
        if (i == 2) hekimleriGoster();
        if (i == 3) bilet.repaint();
    }

    private void devam() {
        try {
            switch (adim) {
                case 0 -> kimlikDogrula();
                case 1 -> hayvanOnayla();
                case 2 -> saatOnayla();
                case 3 -> randevuyuKaydet();
                default -> { }
            }
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    // ---------------- ADIM 1: Bilgiler ----------------
    private final JTextField txtTc = new JTextField();
    private final JTextField txtTel = new JTextField();
    private final JTextField txtAd = new JTextField();
    private final JTextField txtSoyad = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JPanel yeniSahipAlanlari = new JPanel(new GridLayout(1, 3, 10, 0)) {
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
    };
    private final JLabel lblKarsilama = new JLabel(" ");
    private final JCheckBox chkKvkk = new JCheckBox("KVKK Aydınlatma Metni'ni okudum; kişisel verilerimin randevu için işlenmesini onaylıyorum.");

    private JComponent adim1() {
        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 12));
        kart.setBorder(BorderFactory.createEmptyBorder(20, 26, 20, 26));
        JLabel b = UiYardimci.baslik("Sizi tanıyalım");
        JLabel a = new JLabel("Şifre gerekmez. Kayıtlıysanız TC Kimlik No ve telefonunuz eşleştiğinde bilgileriniz gelir.");
        a.setForeground(Tema.SOLUK);
        JPanel ust = new JPanel(new GridLayout(2, 1, 0, 4));
        ust.setOpaque(false);
        ust.add(b);
        ust.add(a);

        JPanel temel = new JPanel(new GridLayout(1, 2, 12, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        temel.setOpaque(false);
        temel.add(alan("TC Kimlik No", txtTc));
        temel.add(alan("Cep telefonu (05XX...)", txtTel));
        yeniSahipAlanlari.setOpaque(false);
        yeniSahipAlanlari.add(alan("Adınız", txtAd));
        yeniSahipAlanlari.add(alan("Soyadınız", txtSoyad));
        yeniSahipAlanlari.add(alan("E-posta (isteğe bağlı)", txtEmail));
        yeniSahipAlanlari.setVisible(false);
        lblKarsilama.setFont(Tema.ALT_BASLIK);
        lblKarsilama.setForeground(Tema.NANE_KOYU);

        JPanel alanlar = new JPanel();
        alanlar.setLayout(new BoxLayout(alanlar, BoxLayout.Y_AXIS));
        alanlar.setOpaque(false);
        for (JComponent c : new JComponent[]{temel, lblKarsilama, yeniSahipAlanlari}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            alanlar.add(c);
            alanlar.add(Box.createVerticalStrut(14));
        }
        JPanel alanKap = new JPanel(new BorderLayout());
        alanKap.setOpaque(false);
        alanKap.add(alanlar, BorderLayout.NORTH);

        JLabel gizlilik = new JLabel("<html>Bilgileriniz yalnızca randevunuz için kullanılır. Başkası sizin adınıza randevu alamaz: "
                + "TC ve telefon <b>birlikte</b> eşleşmelidir.</html>");
        gizlilik.setFont(Tema.KUCUK);
        gizlilik.setForeground(Tema.SOLUK);

        chkKvkk.setOpaque(false);
        chkKvkk.setFont(Tema.KUCUK.deriveFont(12f));
        JLabel metinLink = new JLabel("<html><u>Aydınlatma metnini oku</u></html>");
        metinLink.setFont(Tema.KUCUK.deriveFont(12f));
        metinLink.setForeground(Tema.NANE_KOYU);
        metinLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        metinLink.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { kvkkMetni(); }
        });
        JPanel kvkkSatiri = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        kvkkSatiri.setOpaque(false);
        kvkkSatiri.add(chkKvkk);
        kvkkSatiri.add(metinLink);
        JPanel altYazi = new JPanel(new BorderLayout(0, 6));
        altYazi.setOpaque(false);
        altYazi.add(kvkkSatiri, BorderLayout.NORTH);
        altYazi.add(gizlilik, BorderLayout.CENTER);

        kart.add(ust, BorderLayout.NORTH);
        kart.add(alanKap, BorderLayout.CENTER);
        kart.add(altYazi, BorderLayout.SOUTH);
        for (JTextField t : new JTextField[]{txtTc, txtTel, txtAd, txtSoyad, txtEmail}) {
            t.setFont(Tema.NORMAL.deriveFont(15f));
            t.setPreferredSize(new Dimension(160, 38));
        }

        JComponent resim = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.antialias(g2);
                g2.drawImage(IkonFabrikasi.resim("KOPEK", "#E8B54D", 150), 40, 10, null);
                g2.drawImage(IkonFabrikasi.resim("KEDI", "#FFFFFF", 110), 150, 120, null);
                Illustrasyon.kalp(g2, 30, 150, 26, new Color(246, 166, 193, 200));
                Illustrasyon.kalp(g2, 200, 40, 18, new Color(246, 166, 193, 150));
                g2.dispose();
            }
        };
        resim.setPreferredSize(new Dimension(280, 240));
        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.setOpaque(false);
        p.add(kart, BorderLayout.CENTER);
        p.add(resim, BorderLayout.EAST);
        return p;
    }

    private static JComponent alan(String etiket, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(etiket);
        l.setFont(Tema.KALIN.deriveFont(12f));
        l.setForeground(Tema.SOLUK);
        p.add(l, BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    /** KVKK aydınlatma metni (özet) */
    private void kvkkMetni() {
        JTextArea t = new JTextArea(
                "PatiVet Veteriner Kliniği olarak kişisel verilerinizi 6698 sayılı KVKK kapsamında koruyoruz.\n\n"
              + "• Hangi veriler: Ad, soyad, TC Kimlik No, telefon, e-posta ve hayvanınızın sağlık bilgileri.\n"
              + "• Neden: Randevu oluşturmak, sizi tanımak, hatırlatma yapmak ve muayene kaydı tutmak.\n"
              + "• Kim görür: Sadece klinik personeli, yetkisi kadar. Teşhis ve tedavi bilgilerini yalnızca hekim görür.\n"
              + "• Güvenlik: Kayıtlara her erişim günlüğe yazılır; kart numaranız ve CVV saklanmaz.\n"
              + "• Haklarınız: Verilerinizi öğrenme, düzeltme ve silinmesini isteme hakkınız vardır;\n"
              + "  bunun için kliniğimize başvurabilirsiniz.\n\n"
              + "(Bu metin ders projesi için hazırlanmış örnek bir özettir.)", 12, 60);
        t.setEditable(false);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setFont(Tema.NORMAL);
        JOptionPane.showMessageDialog(this, new JScrollPane(t), "KVKK Aydınlatma Metni", JOptionPane.INFORMATION_MESSAGE);
    }

    private void kimlikDogrula() throws GecersizVeriException, SQLException {
        String tc = Dogrulayici.tcNo(txtTc.getText());
        String tel = Dogrulayici.telefon(txtTel.getText());
        if (!chkKvkk.isSelected()) {
            throw new GecersizVeriException("KVKK", "Devam etmek için KVKK aydınlatma metnini onaylamanız gerekiyor.");
        }
        if (yeniSahipAlanlari.isVisible()) {   // ilk kez gelen sahip bilgilerini tamamladı
            sahip = new Sahip(0, tc, Dogrulayici.zorunlu("Ad", txtAd.getText()), Dogrulayici.zorunlu("Soyad", txtSoyad.getText()),
                    tel, Dogrulayici.email(txtEmail.getText()), null);
            sahip.setKvkkOnay(java.time.LocalDateTime.now().withNano(0).toString().replace('T', ' '));
            adimaGit(1);
            return;
        }
        KimlikSonucu sonuc = portalDao.kimlikKontrol(tc, tel);
        switch (sonuc) {
            case KAYITLI -> {
                sahip = portalDao.sahipGetir(tc, tel).orElseThrow();
                portalDao.kvkkOnayla(sahip.getId());
                degerlendirme.oturumAc(sahip);   // kayıtlı sahip Memnuniyet Anketi sekmesinde de girişli olur
                lblKarsilama.setText("Tekrar hoş geldiniz, " + sahip.getAd() + "!");
                adimaGit(1);
            }
            case YENI -> {
                lblKarsilama.setText("Kliniğimize ilk kez geliyorsunuz, hoş geldiniz! Birkaç bilgi daha:");
                yeniSahipAlanlari.setVisible(true);
                txtAd.requestFocus();
            }
            case ESLESMEDI -> throw new GecersizVeriException("Telefon",
                    "Bu TC Kimlik No ile kayıtlı telefon numarası farklı.\nLütfen kayıtlı numaranızı girin veya kliniği arayın.");
        }
    }

    // ---------------- ADIM 2: Hayvan ----------------
    private final JPanel hayvanIzgara = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 14));
    private final List<SecimKarti> hayvanKartlari = new ArrayList<>();
    private final JTextField txtHAd = new JTextField();
    private final JComboBox<Tur> cmbTur = new JComboBox<>();
    private final JComboBox<Irk> cmbIrk = new JComboBox<>();
    private final JComboBox<Cinsiyet> cmbCinsiyet = new JComboBox<>(Cinsiyet.values());
    private final JTextField txtDogum = new JTextField();
    private final YuvarlakPanel yeniHayvanFormu = new YuvarlakPanel(new BorderLayout(0, 8));
    private Hayvan seciliHayvan;   // null → yeni dost

    private JComponent adim2() {
        hayvanIzgara.setOpaque(false);
        DefaultListCellRenderer v = new DefaultListCellRenderer();
        cmbTur.setRenderer((list, t, i, sec, odak) -> {
            JLabel l = (JLabel) v.getListCellRendererComponent(list, t, i, sec, odak);
            if (t != null) l.setIcon(IkonFabrikasi.ikon(t.getIkonKodu(), null, 22));
            return l;
        });
        DefaultListCellRenderer v2 = new DefaultListCellRenderer();
        cmbIrk.setRenderer((list, r, i, sec, odak) -> {
            JLabel l = (JLabel) v2.getListCellRendererComponent(list, r, i, sec, odak);
            if (r != null) l.setIcon(IkonFabrikasi.ikon(r.getTurIkon(), r.getRenk(), 22));
            return l;
        });
        cmbTur.addActionListener(e -> irklariYukle());
        try {
            turIrkDao.turler().forEach(cmbTur::addItem);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        yeniHayvanFormu.add(UiYardimci.altBaslik("Yeni dostumuzu tanıyalım"), BorderLayout.NORTH);
        JPanel f = new JPanel(new GridLayout(1, 5, 10, 0));
        f.setOpaque(false);
        f.add(alan("Adı", txtHAd));
        f.add(alan("Türü", cmbTur));
        f.add(alan("Irkı", cmbIrk));
        f.add(alan("Cinsiyeti", cmbCinsiyet));
        f.add(alan("Doğum tarihi (isteğe bağlı)", txtDogum));
        txtDogum.setToolTipText("YYYY-AA-GG, ör. 2024-05-01");
        yeniHayvanFormu.add(f, BorderLayout.CENTER);
        yeniHayvanFormu.setVisible(false);

        JLabel b = UiYardimci.baslik("Randevu kimin için?");
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(b, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(hayvanIzgara);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        p.add(sp, BorderLayout.CENTER);
        p.add(yeniHayvanFormu, BorderLayout.SOUTH);
        return p;
    }

    private void irklariYukle() {
        Tur t = (Tur) cmbTur.getSelectedItem();
        cmbIrk.removeAllItems();
        if (t == null) return;
        try {
            turIrkDao.irklar(t.getId()).forEach(cmbIrk::addItem);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void hayvanlariGoster() {
        hayvanIzgara.removeAll();
        hayvanKartlari.clear();
        try {
            List<Hayvan> hayvanlar = sahip.getId() == 0 ? List.of() : hayvanDao.sahibinHayvanlari(sahip.getId());
            for (Hayvan h : hayvanlar) {
                SecimKarti k = new HayvanKarti(h);
                k.tiklaninca(() -> hayvanSec(k, h));
                hayvanKartlari.add(k);
                hayvanIzgara.add(k);
            }
            SecimKarti yeni = new YeniDostKarti();
            yeni.tiklaninca(() -> hayvanSec(yeni, null));
            hayvanKartlari.add(yeni);
            hayvanIzgara.add(yeni);
            // önceki seçimi koru, yoksa ilk kartı seç
            SecimKarti ilk = hayvanKartlari.get(0);
            if (seciliHayvan != null) {
                for (SecimKarti k : hayvanKartlari) {
                    if (k instanceof HayvanKarti hk && hk.hayvan.getId() == seciliHayvan.getId()) ilk = k;   // PATTERN MATCHING instanceof
                }
            }
            ilk.tikla();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        hayvanIzgara.revalidate();
        hayvanIzgara.repaint();
    }

    private void hayvanSec(SecimKarti kart, Hayvan h) {
        hayvanKartlari.forEach(k -> k.setSecili(k == kart));
        seciliHayvan = h;
        yeniHayvanFormu.setVisible(h == null);
        if (h == null) txtHAd.requestFocus();
    }

    private void hayvanOnayla() throws GecersizVeriException {
        if (seciliHayvan != null) {
            hayvan = seciliHayvan;
        } else {
            Hayvan h = new Hayvan();
            h.setAd(Dogrulayici.zorunlu("Dostunuzun adı", txtHAd.getText()));
            Irk irk = (Irk) cmbIrk.getSelectedItem();
            if (irk == null) throw new GecersizVeriException("Irk", "Irk seçiniz.");
            h.setIrkId(irk.getId());
            h.setIrkAdi(irk.getAd());
            h.setIrkRenk(irk.getRenk());
            h.setTurIkon(irk.getTurIkon());
            h.setTurAdi(irk.getTurAdi());
            h.setCinsiyet((Cinsiyet) cmbCinsiyet.getSelectedItem());
            if (!txtDogum.getText().isBlank()) {
                LocalDate d = Dogrulayici.tarih("Doğum tarihi", txtDogum.getText());
                if (d.isAfter(LocalDate.now())) throw new GecersizVeriException("Doğum tarihi", "Doğum tarihi ileri bir tarih olamaz.");
                h.setDogumTarihi(d);
            }
            hayvan = h;
        }
        adimaGit(2);
    }

    // ---------------- ADIM 3: Hekim + gün + saat ----------------
    private final JPanel hekimListesi = new JPanel();
    private final List<SecimKarti> hekimKartlari = new ArrayList<>();
    private final TarihSeridi tarihSeridi = new TarihSeridi(14, 7, 66);
    private final SaatIzgarasi saatIzgarasi = new SaatIzgarasi();
    private final JTextField txtSikayet = new JTextField();
    private final YumusakButon btnSonrakiGun = YumusakButon.ikincil("İlk müsait güne git →");
    private final JLabel lblSecim = new JLabel(" ");

    private JComponent adim3() {
        hekimListesi.setLayout(new BoxLayout(hekimListesi, BoxLayout.Y_AXIS));
        hekimListesi.setOpaque(false);
        JScrollPane hsp = new JScrollPane(hekimListesi, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        hsp.setBorder(null);
        hsp.setOpaque(false);
        hsp.getViewport().setOpaque(false);
        JPanel sol = new JPanel(new BorderLayout(0, 8));
        sol.setOpaque(false);
        sol.add(UiYardimci.altBaslik("1. Hekiminizi seçin"), BorderLayout.NORTH);
        sol.add(hsp, BorderLayout.CENTER);
        sol.setPreferredSize(new Dimension(330, 0));

        tarihSeridi.setBosSayisi(t -> {
            try {
                return hekim == null ? 0 : musaitlikDao.bosSaatSayisi(hekim.getId(), t);
            } catch (SQLException e) {
                return 0;
            }
        });
        tarihSeridi.setDinleyici(t -> saatleriYukle());
        saatIzgarasi.setDinleyici(t -> secimYazisi());
        btnSonrakiGun.addActionListener(e -> {
            LocalDate d = tarihSeridi.sonrakiMusaitGun();
            if (d != null) tarihSeridi.sec(d);
        });
        lblSecim.setFont(Tema.ALT_BASLIK);
        lblSecim.setForeground(Tema.NANE_KOYU);

        JPanel saatUst = new JPanel(new BorderLayout());
        saatUst.setOpaque(false);
        saatUst.add(UiYardimci.altBaslik("3. Boş saatlerden birini seçin"), BorderLayout.WEST);
        saatUst.add(btnSonrakiGun, BorderLayout.EAST);
        JPanel saatKap = new JPanel(new BorderLayout(0, 8));
        saatKap.setOpaque(false);
        saatKap.add(saatUst, BorderLayout.NORTH);
        JScrollPane ssp = new JScrollPane(saatIzgarasi, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        ssp.setBorder(null);
        ssp.getViewport().setBackground(Tema.KART);
        saatKap.add(ssp, BorderLayout.CENTER);

        JPanel altSatir = new JPanel(new BorderLayout(12, 0));
        altSatir.setOpaque(false);
        altSatir.add(alan("Şikayetiniz / notunuz (isteğe bağlı)", txtSikayet), BorderLayout.CENTER);
        altSatir.add(lblSecim, BorderLayout.EAST);

        YuvarlakPanel sag = new YuvarlakPanel(new BorderLayout(0, 12));
        JPanel tarihKap = new JPanel(new BorderLayout(0, 8));
        tarihKap.setOpaque(false);
        tarihKap.add(UiYardimci.altBaslik("2. Gün seçin  (noktalar boş saat yoğunluğunu gösterir)"), BorderLayout.NORTH);
        tarihKap.add(tarihSeridi, BorderLayout.CENTER);
        sag.add(tarihKap, BorderLayout.NORTH);
        sag.add(saatKap, BorderLayout.CENTER);
        sag.add(altSatir, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(18, 0));
        p.setOpaque(false);
        p.add(sol, BorderLayout.WEST);
        p.add(sag, BorderLayout.CENTER);
        return p;
    }

    private void hekimleriGoster() {
        hekimListesi.removeAll();
        hekimKartlari.clear();
        try {
            List<Veteriner> hekimler = veterinerDao.tumu();
            // Egzotik hayvanlarda (kuş, kaplumbağa, hamster, tavşan) egzotik uzmanını öne al: Comparator + lambda
            boolean egzotik = hayvan != null && List.of("KUS", "KAPLUMBAGA", "HAMSTER", "TAVSAN").contains(hayvan.getTurIkon());
            if (egzotik) {
                hekimler = new ArrayList<>(hekimler);
                hekimler.sort((a, b) -> Boolean.compare(!String.valueOf(a.getUzmanlik()).contains("Egzotik"),
                        !String.valueOf(b.getUzmanlik()).contains("Egzotik")));
            }
            LocalDate bugun = LocalDate.now();
            for (Veteriner v : hekimler) {
                int bos = 0;
                for (int i = 0; i < 7; i++) bos += musaitlikDao.bosSaatSayisi(v.getId(), bugun.plusDays(i));
                boolean oneri = egzotik && String.valueOf(v.getUzmanlik()).contains("Egzotik");
                HekimKarti k = new HekimKarti(v, bos, oneri);
                k.tiklaninca(() -> hekimSec(k, v));
                hekimKartlari.add(k);
                hekimListesi.add(k);
                hekimListesi.add(Box.createVerticalStrut(10));
            }
            SecimKarti sec = hekimKartlari.isEmpty() ? null : hekimKartlari.get(0);
            for (SecimKarti k : hekimKartlari) {
                if (hekim != null && ((HekimKarti) k).hekim.getId() == hekim.getId()) sec = k;
            }
            if (sec != null) sec.tikla();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        hekimListesi.revalidate();
        hekimListesi.repaint();
    }

    private void hekimSec(SecimKarti kart, Veteriner v) {
        hekimKartlari.forEach(k -> k.setSecili(k == kart));
        hekim = v;
        tarihSeridi.yenile();
    }

    private void saatleriYukle() {
        LocalDate t = tarihSeridi.getSecili();
        if (hekim == null || t == null) return;
        try {
            String neden = musaitlikDao.uygunsuzlukNedeni(hekim.getId(), t);
            if (neden != null) neden = neden.replace("Hekim", "Dr. " + hekim.getAd());
            saatIzgarasi.setSlotlar(musaitlikDao.slotlar(hekim.getId(), t), neden == null ? "" : neden);
            btnSonrakiGun.setVisible(neden != null && tarihSeridi.sonrakiMusaitGun() != null);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        secimYazisi();
    }

    private void secimYazisi() {
        LocalTime s = saatIzgarasi.getSecili();
        lblSecim.setText(s == null ? " " : tarihSeridi.getSecili().format(DateTimeFormatter.ofPattern("d MMMM EEEE", TR))
                + ", " + s);
    }

    private void saatOnayla() throws GecersizVeriException {
        if (hekim == null) throw new GecersizVeriException("Hekim", "Lütfen bir hekim seçin.");
        if (saatIzgarasi.getSecili() == null) throw new GecersizVeriException("Saat", "Lütfen boş saatlerden birini seçin.");
        adimaGit(3);
    }

    // ---------------- ADIM 4: Onay (randevu bileti) ----------------
    private final RandevuBileti bilet = new RandevuBileti();

    private JComponent adim4() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(UiYardimci.baslik("Her şey doğru mu?"), BorderLayout.NORTH);
        JPanel orta = new JPanel(new GridBagLayout());
        orta.setOpaque(false);
        orta.add(bilet);
        p.add(orta, BorderLayout.CENTER);
        return p;
    }

    private void randevuyuKaydet() throws GecersizVeriException, SQLException {
        Muayene m = portalDao.randevuAl(sahip, hayvan, hekim.getId(), tarihSeridi.getSecili(), saatIzgarasi.getSecili(),
                txtSikayet.getText().trim());
        sonRandevu = muayeneDao.bul(m.getId()).orElse(m);   // VIEW'den: hayvan/hekim adları ve ödenen tutar
        if (sonRandevu.getKalan() > 0) {
            odemeFormu.hazirla(sonRandevu, sahip.getId(), sahip.getAdSoyad());
            adimaGit(4);
        } else {
            tamam.goster(m.getId(), hayvan, hekim, m.getTarih(), m.getSaat(), null, 0);
            adimaGit(5);
        }
    }

    // ---------------- ADIM 5: Ödeme ----------------
    private final com.vetklinik.dao.MuayeneDao muayeneDao = new com.vetklinik.dao.MuayeneDao();
    private final KartOdemeFormu odemeFormu = new KartOdemeFormu();
    private Muayene sonRandevu;

    private JComponent odemeAdimi() {
        odemeFormu.setOdendi(o -> {   // LAMBDA: ödeme başarılı olunca başarı ekranına geç
            tamam.goster(sonRandevu.getId(), hayvan, hekim, sonRandevu.getTarih(), sonRandevu.getSaat(), o, 0);
            adimaGit(5);
        });
        odemeFormu.setSonra(() -> {
            tamam.goster(sonRandevu.getId(), hayvan, hekim, sonRandevu.getTarih(), sonRandevu.getSaat(), null,
                    sonRandevu.getKalan());
            adimaGit(5);
        }, "Klinikte öderim");
        JLabel b = UiYardimci.baslik("Randevunuz ayrıldı, ödemeyi şimdi yapabilirsiniz");
        JLabel a = new JLabel("İsterseniz ödemeyi muayene günü klinikte nakit veya kartla da yapabilirsiniz.");
        a.setForeground(Tema.SOLUK);
        JPanel ust = new JPanel(new GridLayout(2, 1, 0, 2));
        ust.setOpaque(false);
        ust.add(b);
        ust.add(a);
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(ust, BorderLayout.NORTH);
        p.add(odemeFormu, BorderLayout.CENTER);
        return p;
    }

    // ---------------- ADIM 6: Başarılı ----------------
    private final Tamam tamam = new Tamam();

    private JComponent adim5() {
        YumusakButon yeni = new YumusakButon("Yeni randevu al", Tema.NANE_KOYU);
        YumusakButon benim = new YumusakButon("Randevularımı gör", PEMBE_KOYU);
        yeni.addActionListener(e -> sifirla());
        benim.addActionListener(e -> {
            txtRTc.setText(sahip.getTcNo());
            txtRTel.setText(sahip.getTelefon());
            sayfaGoster("Randevularım");
            randevularimiGetir();
            sifirla();
        });
        JPanel b = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        b.setOpaque(false);
        b.add(benim);
        b.add(yeni);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(tamam, BorderLayout.CENTER);
        p.add(b, BorderLayout.SOUTH);
        return p;
    }

    /** Sihirbazı baştan başlatır */
    private void sifirla() {
        for (JTextField t : new JTextField[]{txtTc, txtTel, txtAd, txtSoyad, txtEmail, txtHAd, txtDogum, txtSikayet}) t.setText("");
        yeniSahipAlanlari.setVisible(false);
        lblKarsilama.setText(" ");
        chkKvkk.setSelected(false);
        sahip = null;
        hayvan = null;
        seciliHayvan = null;
        hekim = null;
        saatIzgarasi.temizle();
        adimaGit(0);
    }

    // ===================================================================
    //  RANDEVULARIM
    // ===================================================================
    private final JTextField txtRTc = new JTextField(12);
    private final JTextField txtRTel = new JTextField(12);
    private final JPanel randevuListesi = new JPanel();
    private final CardLayout rKart = new CardLayout();
    private final JPanel rKap = new JPanel(rKart);
    private final BosDurum rBos = new BosDurum("Bilgilerinizi girin", "Yaklaşan randevularınız burada görünecek.");

    private JComponent randevularimSayfasi() {
        YumusakButon btn = new YumusakButon("Randevularımı göster", Tema.NANE_KOYU);
        btn.addActionListener(e -> randevularimiGetir());
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        form.setOpaque(false);
        form.add(new JLabel("TC Kimlik No"));
        form.add(txtRTc);
        form.add(new JLabel("Telefon"));
        form.add(txtRTel);
        form.add(btn);

        randevuListesi.setLayout(new BoxLayout(randevuListesi, BoxLayout.Y_AXIS));
        randevuListesi.setOpaque(false);
        JScrollPane sp = new JScrollPane(randevuListesi);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        rKap.setOpaque(false);
        rKap.add(rBos, "bos");
        rKap.add(sp, "liste");

        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 14));
        kart.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        JPanel ust = new JPanel(new BorderLayout(0, 10));
        ust.setOpaque(false);
        ust.add(UiYardimci.baslik("Randevularım"), BorderLayout.NORTH);
        ust.add(form, BorderLayout.CENTER);
        kart.add(ust, BorderLayout.NORTH);
        kart.add(rKap, BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(18, 40, 22, 40));
        p.add(kart);
        return p;
    }

    private void randevularimiGetir() {
        try {
            String tc = Dogrulayici.tcNo(txtRTc.getText());
            String tel = Dogrulayici.telefon(txtRTel.getText());
            Optional<Sahip> s = portalDao.sahipGetir(tc, tel);
            randevuListesi.removeAll();
            if (s.isEmpty()) {
                rBos.setMesaj("Kayıt bulunamadı", "TC ve telefon birlikte eşleşmeli.");
                rKart.show(rKap, "bos");
                return;
            }
            degerlendirme.oturumAc(s.get());   // aynı kimlikle Memnuniyet Anketi sekmesi de açılır
            List<Muayene> l = portalDao.yaklasanRandevular(s.get().getId());
            List<Muayene> anket = anketDao.bekleyenler(s.get().getId());
            if (l.isEmpty() && anket.isEmpty()) {
                rBos.setMesaj("Yaklaşan randevunuz yok", "\"Randevu Al\" menüsünden hemen alabilirsiniz.");
                rKart.show(rKap, "bos");
                return;
            }
            if (!l.isEmpty()) randevuListesi.add(bolumBasligi("Yaklaşan randevularınız"));
            for (Muayene m : l) {
                randevuListesi.add(new RandevuSatiri(m, s.get().getId()));
                randevuListesi.add(Box.createVerticalStrut(10));
            }
            if (!anket.isEmpty()) {
                randevuListesi.add(Box.createVerticalStrut(8));
                randevuListesi.add(bolumBasligi("Değerlendirmenizi bekleyen muayeneler"));
            }
            for (Muayene m : anket) {
                randevuListesi.add(new AnketSatiri(m, s.get().getId()));
                randevuListesi.add(Box.createVerticalStrut(10));
            }
            randevuListesi.revalidate();
            randevuListesi.repaint();
            rKart.show(rKap, "liste");
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private static JComponent bolumBasligi(String yazi) {
        JLabel l = UiYardimci.altBaslik(yazi);
        l.setBorder(BorderFactory.createEmptyBorder(0, 4, 8, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    /** Tamamlanmış muayene: "Değerlendir" butonuyla anket penceresi açılır */
    private class AnketSatiri extends YuvarlakPanel {
        AnketSatiri(Muayene m, int sahipId) {
            super(new BorderLayout(14, 0), new Color(0xFFF6FA), 20);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
            setAlignmentX(LEFT_ALIGNMENT);
            JLabel hay = new JLabel(m.getHayvanAdi() + "  ·  " + (m.getSikayet() == null ? "Muayene" : m.getSikayet()),
                    IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 36), SwingConstants.LEFT);
            hay.setFont(Tema.ALT_BASLIK);
            hay.setIconTextGap(10);
            JLabel hek = new JLabel("Dr. " + m.getVeterinerAdi() + "  ·  " + m.getTarih().format(
                    DateTimeFormatter.ofPattern("d MMMM yyyy", TR)) + " tarihinde muayene edildi",
                    HekimAvatari.ikon(m.getVeterinerId(), m.getVeterinerRenk(), 24), SwingConstants.LEFT);
            hek.setForeground(Tema.SOLUK);
            hek.setIconTextGap(8);
            JPanel orta = new JPanel(new GridLayout(2, 1, 0, 2));
            orta.setOpaque(false);
            orta.add(hay);
            orta.add(hek);
            YumusakButon degerlendir = new YumusakButon("Değerlendir", PEMBE_KOYU);
            degerlendir.addActionListener(e -> {
                if (AnketDialog.ac(RandevuPortali.this, m, sahipId)) randevularimiGetir();
            });
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 18));
            sag.setOpaque(false);
            sag.add(degerlendir);
            add(orta, BorderLayout.CENTER);
            add(sag, BorderLayout.EAST);
        }
    }

    /** Randevularım listesindeki bir satır: tarih kutusu + hayvan + hekim + iptal butonu */
    private class RandevuSatiri extends YuvarlakPanel {
        RandevuSatiri(Muayene m, int sahipId) {
            super(new BorderLayout(16, 0), new Color(0xFFFBF7), 20);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
            setAlignmentX(LEFT_ALIGNMENT);
            JComponent tarih = new JComponent() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    Tema.antialias(g2);
                    g2.setColor(Tema.acik(Tema.PEMBE, 0.55));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                    g2.setColor(Tema.koyu(PEMBE_KOYU, 0.35));
                    g2.setFont(Tema.KUCUK);
                    String ay = m.getTarih().getMonth().getDisplayName(TextStyle.SHORT, TR).toUpperCase(TR);
                    g2.drawString(ay, getWidth() / 2 - g2.getFontMetrics().stringWidth(ay) / 2, 16);
                    g2.setFont(Tema.DEV.deriveFont(24f));
                    String gun = String.valueOf(m.getTarih().getDayOfMonth());
                    g2.drawString(gun, getWidth() / 2 - g2.getFontMetrics().stringWidth(gun) / 2, 42);
                    g2.setFont(Tema.KALIN.deriveFont(11f));
                    String s = m.getSaat().toString();
                    g2.drawString(s, getWidth() / 2 - g2.getFontMetrics().stringWidth(s) / 2, 58);
                    g2.dispose();
                }
            };
            tarih.setPreferredSize(new Dimension(64, 64));
            JLabel hay = new JLabel(m.getHayvanAdi() + "  ·  " + (m.getSikayet() == null || m.getSikayet().isEmpty()
                    ? "Muayene" : m.getSikayet()), IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 36), SwingConstants.LEFT);
            hay.setFont(Tema.ALT_BASLIK);
            hay.setIconTextGap(10);
            JLabel hek = new JLabel("Dr. " + m.getVeterinerAdi() + "  ·  " + m.getTarih().format(
                    DateTimeFormatter.ofPattern("d MMMM EEEE", TR)) + " " + m.getSaat(),
                    HekimAvatari.ikon(m.getVeterinerId(), m.getVeterinerRenk(), 24), SwingConstants.LEFT);
            hek.setForeground(Tema.SOLUK);
            hek.setIconTextGap(8);
            JPanel orta = new JPanel(new GridLayout(2, 1, 0, 2));
            orta.setOpaque(false);
            orta.add(hay);
            orta.add(hek);
            YumusakButon iptal = new YumusakButon("İptal et", Tema.TURUNCU);
            iptal.addActionListener(e -> {
                String iadeNotu = m.getOdenen() > 0 ? "\nÖdediğiniz " + UiYardimci.para(m.getOdenen()) + " kartınıza iade edilecek." : "";
                if (!UiYardimci.onay(RandevuPortali.this, m.getHayvanAdi() + " için " + m.getTarih() + " " + m.getSaat()
                        + " randevusunu iptal etmek istiyor musunuz?" + iadeNotu)) return;
                try {
                    double iade = portalDao.iptalEt(m.getId(), sahipId);
                    if (iade >= 0) {
                        UiYardimci.bilgi(RandevuPortali.this, "Randevunuz iptal edildi. Saat başka dostlarımıza açıldı."
                                + (iade > 0 ? "\n" + UiYardimci.para(iade) + " iade edildi." : ""));
                    }
                    randevularimiGetir();
                } catch (SQLException ex) {
                    UiYardimci.sqlHatasi(RandevuPortali.this, ex);
                }
            });
            com.vetklinik.ui.tema.Rozet odeme = new com.vetklinik.ui.tema.Rozet(
                    m.getOdemeDurumu() == com.vetklinik.model.Enumlar.OdemeDurumu.ODENDI ? "Ödendi " + UiYardimci.para(m.getOdenen())
                            : m.getOdemeDurumu().toString() + " · " + UiYardimci.para(m.getKalan()),
                    new Color(m.getOdemeDurumu().getRenk()));
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 22));
            sag.setOpaque(false);
            sag.add(odeme);
            if (m.getKalan() > 0) {
                YumusakButon ode = new YumusakButon(UiYardimci.para(m.getKalan()) + " öde", Tema.NANE_KOYU);
                ode.addActionListener(e -> odemePenceresi(m, sahipId));
                sag.add(ode);
            }
            sag.add(iptal);
            add(tarih, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(sag, BorderLayout.EAST);
        }
    }

    /** Randevularım'dan sonradan ödeme: aynı kart formu bir pencerede açılır */
    private void odemePenceresi(Muayene m, int sahipId) {
        JDialog d = new JDialog(this, "Online ödeme", true);
        KartOdemeFormu f = new KartOdemeFormu();
        f.hazirla(m, sahipId, m.getSahipAdi());
        f.setOdendi(o -> {
            UiYardimci.bilgi(d, "Ödemeniz alındı: " + UiYardimci.para(o.getTutar()) + " · " + o.getKartMaskeli());
            d.dispose();
            randevularimiGetir();
        });
        f.setSonra(d::dispose, "Vazgeç");   // METOT REFERANSI → Runnable
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.ARKA_PLAN);
        p.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        p.add(f);
        d.setContentPane(p);
        d.setSize(1100, 500);
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    // ===================================================================
    //  HEKİMLERİMİZ
    // ===================================================================
    private final JPanel hekimKartlariPanel = new JPanel(new GridLayout(1, 0, 16, 0));
    private final HaftalikPlanGrafik planGrafigi = new HaftalikPlanGrafik("Haftalık çalışma saatleri");

    private JComponent hekimlerSayfasi() {
        hekimKartlariPanel.setOpaque(false);
        YuvarlakPanel grafikKart = new YuvarlakPanel(new BorderLayout());
        grafikKart.add(planGrafigi);
        planGrafigi.aciklamaEkle("Kesikli kapsül: hekim o gün izinli");
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(18, 40, 22, 40));
        hekimKartlariPanel.setPreferredSize(new Dimension(0, 262));
        p.add(hekimKartlariPanel, BorderLayout.NORTH);
        p.add(grafikKart, BorderLayout.CENTER);
        return p;
    }

    private void hekimleriYukle() {
        try {
            List<Veteriner> hekimler = veterinerDao.tumu();
            Map<Integer, Map<DayOfWeek, CalismaSaati>> planlar = new HashMap<>();
            for (Veteriner v : hekimler) planlar.put(v.getId(), musaitlikDao.haftalikPlan(v.getId()));
            Set<String> izin = new HashSet<>();
            LocalDate pzt = LocalDate.now().with(DayOfWeek.MONDAY);
            for (Izin i : musaitlikDao.izinler()) {
                if (!i.tarih().isBefore(pzt) && i.tarih().isBefore(pzt.plusDays(7))) izin.add(i.veterinerId() + "|" + i.tarih().getDayOfWeek());
            }
            planGrafigi.setVeri(hekimler, planlar, izin);
            Map<Integer, PuanOzeti> puanlar = anketDao.hekimOzetleri();
            Map<Integer, Integer> basarilar = veterinerDao.basariSayilari();
            hekimKartlariPanel.removeAll();
            for (Veteriner v : hekimler) {
                hekimKartlariPanel.add(new HekimTanitim(v, planlar.get(v.getId()),
                        puanlar.getOrDefault(v.getId(), PuanOzeti.bos()), basarilar.getOrDefault(v.getId(), 0)));
            }
            hekimKartlariPanel.revalidate();
            hekimKartlariPanel.repaint();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** Hekimlerimiz sayfasındaki tanıtım kartı: avatar, uzmanlık, günler, pati puanı, deneyim ve profil butonu */
    private class HekimTanitim extends YuvarlakPanel {
        HekimTanitim(Veteriner v, Map<DayOfWeek, CalismaSaati> plan, PuanOzeti puan, int basariSayisi) {
            super(new BorderLayout(0, 4));
            setBorder(BorderFactory.createEmptyBorder(10, 10, 12, 10));
            JLabel resim = new JLabel(HekimAvatari.ikon(v.getId(), v.getRenk(), 70), SwingConstants.CENTER);
            JLabel ad = new JLabel(v.getKisaAd(), SwingConstants.CENTER);
            ad.setFont(Tema.ALT_BASLIK);
            JLabel uz = new JLabel(v.getUzmanlik(), SwingConstants.CENTER);
            uz.setForeground(Tema.SOLUK);
            StringBuilder gunler = new StringBuilder();
            for (DayOfWeek d : DayOfWeek.values()) {
                if (plan.containsKey(d)) gunler.append(d.getDisplayName(TextStyle.SHORT, TR)).append(' ');
            }
            JLabel g = new JLabel(gunler.toString().trim(), SwingConstants.CENTER);
            g.setFont(Tema.KALIN.deriveFont(11.5f));
            g.setForeground(Tema.koyu(Tema.renk(v.getRenk(), Tema.NANE), 0.4));

            PatiPuan pati = new PatiPuan(14);
            pati.setPuan(puan.genel());
            JLabel puanYazi = new JLabel(puan.varMi() ? puan.genelMetin() + " (" + puan.sayi() + ")" : "Yeni");
            puanYazi.setFont(Tema.KALIN.deriveFont(11.5f));
            puanYazi.setForeground(Tema.METIN);
            JPanel puanSatiri = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
            puanSatiri.setOpaque(false);
            puanSatiri.add(pati);
            puanSatiri.add(puanYazi);
            JLabel deneyim = new JLabel((v.getBaslamaYili() == null ? "" : v.getDeneyimYili() + " yıl deneyim · ")
                    + basariSayisi + " başarı", SwingConstants.CENTER);
            deneyim.setFont(Tema.KUCUK);
            deneyim.setForeground(Tema.SOLUK);

            YumusakButon profil = YumusakButon.ikincil("Profili gör");
            profil.addActionListener(e -> HekimProfilDialog.goster(RandevuPortali.this, v.getId()));
            JPanel buton = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            buton.setOpaque(false);
            buton.add(profil);

            JPanel yazi = new JPanel();
            yazi.setLayout(new BoxLayout(yazi, BoxLayout.Y_AXIS));   // satırlar kendi yüksekliğinde
            yazi.setOpaque(false);
            for (JComponent c : new JComponent[]{ad, uz, g, puanSatiri, deneyim, buton}) {
                c.setAlignmentX(CENTER_ALIGNMENT);
                if (c instanceof JLabel) c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
                yazi.add(c);
                yazi.add(Box.createVerticalStrut(c == g || c == deneyim ? 8 : 3));
            }
            add(resim, BorderLayout.NORTH);
            add(yazi, BorderLayout.CENTER);
        }
    }

    // ===================================================================
    //  ÇİZİLEN ÖZEL BİLEŞENLER
    // ===================================================================

    /** Pati adımlı ilerleme göstergesi: 1 Bilgileriniz — 2 Dostunuz — 3 Hekim ve saat — 4 Onay */
    private static class AdimGostergesi extends JComponent {
        private final String[] adlar;
        private int adim;

        AdimGostergesi(String... adlar) {   // VARARGS
            this.adlar = adlar;
            setPreferredSize(new Dimension(0, 56));
        }

        void setAdim(int a) { adim = a; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int n = adlar.length, w = getWidth();
            int aralik = w / n, cy = 18;
            for (int i = 0; i < n; i++) {
                int cx = aralik * i + aralik / 2;
                if (i < n - 1) {   // bağlantı: pati izleri
                    int x1 = cx + 24, x2 = cx + aralik - 24;
                    for (int x = x1 + 6; x < x2 - 4; x += 22) {
                        Illustrasyon.patiIzi(g2, x, cy + ((x / 22) % 2 == 0 ? -3 : 3), 9, 90,
                                i < adim ? Tema.NANE : new Color(0xE9DDD2));
                    }
                }
                boolean bitti = i < adim || adim >= n, simdi = i == adim;
                Color c = bitti ? Tema.NANE_KOYU : simdi ? PEMBE_KOYU : new Color(0xE9DDD2);
                if (simdi) {
                    g2.setColor(Tema.acik(PEMBE_KOYU, 0.7));
                    g2.fill(new Ellipse2D.Double(cx - 19, cy - 19, 38, 38));
                }
                g2.setColor(c);
                g2.fill(new Ellipse2D.Double(cx - 14, cy - 14, 28, 28));
                g2.setColor(Color.WHITE);
                if (bitti) {
                    g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawPolyline(new int[]{cx - 6, cx - 1, cx + 7}, new int[]{cy, cy + 5, cy - 5}, 3);
                } else {
                    g2.setFont(Tema.KALIN);
                    String s = String.valueOf(i + 1);
                    g2.drawString(s, cx - g2.getFontMetrics().stringWidth(s) / 2, cy + 5);
                }
                g2.setFont(simdi ? Tema.KALIN : Tema.NORMAL);
                g2.setColor(simdi || bitti ? Tema.METIN : Tema.SOLUK);
                g2.drawString(adlar[i], cx - g2.getFontMetrics().stringWidth(adlar[i]) / 2, cy + 34);
            }
            g2.dispose();
        }
    }

    /** SOYUT SINIF: tıklanınca seçilen, seçiliyken nane çerçeve + onay rozeti çizen kart */
    private abstract static class SecimKarti extends JPanel {
        private boolean secili, uzerinde;
        private Runnable tiklama = () -> { };

        SecimKarti(LayoutManager l) {
            super(l);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { tikla(); }
                @Override public void mouseEntered(MouseEvent e) { uzerinde = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { uzerinde = false; repaint(); }
            });
        }

        void tiklaninca(Runnable r) { tiklama = r; }   // Runnable: fonksiyonel arayüz
        void tikla() { tiklama.run(); }
        void setSecili(boolean s) { secili = s; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(150, 110, 80, secili ? 40 : 20));
            g2.fillRoundRect(1, 3, w - 2, h - 3, 22, 22);
            g2.setColor(secili ? Tema.acik(Tema.NANE, 0.82) : uzerinde ? new Color(0xFFFBF7) : Color.WHITE);
            g2.fillRoundRect(0, 0, w - 2, h - 4, 22, 22);
            if (secili) {
                g2.setColor(Tema.NANE_KOYU);
                g2.setStroke(new BasicStroke(2.5f));
                g2.draw(new RoundRectangle2D.Double(1.25, 1.25, w - 4.5, h - 6.5, 22, 22));
                g2.fill(new Ellipse2D.Double(w - 30, 8, 20, 20));
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawPolyline(new int[]{w - 25, w - 21, w - 15}, new int[]{18, 22, 14}, 3);
            }
            g2.dispose();
        }
    }

    /** Sahibin kayıtlı hayvanı */
    private static class HayvanKarti extends SecimKarti {
        final Hayvan hayvan;

        HayvanKarti(Hayvan h) {
            super(new BorderLayout(0, 4));
            this.hayvan = h;
            setPreferredSize(new Dimension(176, 172));
            setBorder(BorderFactory.createEmptyBorder(12, 10, 14, 10));
            BufferedImage foto = FotoUtil.yuvarlakResim(h.getFotoYolu(), 84);
            JLabel r = new JLabel(new ImageIcon(foto != null ? foto : IkonFabrikasi.resim(h.getTurIkon(), h.getIrkRenk(), 84)),
                    SwingConstants.CENTER);
            JLabel ad = new JLabel(h.getAd(), SwingConstants.CENTER);
            ad.setFont(Tema.ALT_BASLIK);
            JLabel d = new JLabel("<html><center>" + h.getIrkAdi() + "<br>" + h.getYasMetni() + "</center></html>",
                    SwingConstants.CENTER);
            d.setFont(Tema.KUCUK);
            d.setForeground(Tema.SOLUK);
            JPanel y = new JPanel(new BorderLayout());
            y.setOpaque(false);
            y.add(ad, BorderLayout.NORTH);
            y.add(d, BorderLayout.CENTER);
            add(r, BorderLayout.CENTER);
            add(y, BorderLayout.SOUTH);
        }
    }

    /** "+ Yeni dost ekle" kartı (kesikli çerçeve ve artı) */
    private static class YeniDostKarti extends SecimKarti {
        YeniDostKarti() {
            super(new BorderLayout());
            setPreferredSize(new Dimension(176, 172));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(Tema.SEFTALI);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 6f}, 0));
            g2.drawRoundRect(10, 10, w - 22, h - 24, 18, 18);
            g2.setColor(Tema.acik(Tema.SEFTALI, 0.5));
            g2.fillOval(w / 2 - 30, 26, 60, 60);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(w / 2 - 12, 56, w / 2 + 12, 56);
            g2.drawLine(w / 2, 44, w / 2, 68);
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.ALT_BASLIK);
            String s = "Yeni dost ekle";
            g2.drawString(s, w / 2 - g2.getFontMetrics().stringWidth(s) / 2, 116);
            g2.setFont(Tema.KUCUK);
            g2.setColor(Tema.SOLUK);
            s = "İlk kez mi geliyor?";
            g2.drawString(s, w / 2 - g2.getFontMetrics().stringWidth(s) / 2, 134);
            g2.dispose();
        }
    }

    /** Hekim seçim kartı: avatar + ad + uzmanlık + "bu hafta N boş saat" */
    private static class HekimKarti extends SecimKarti {
        final Veteriner hekim;

        HekimKarti(Veteriner v, int haftalikBos, boolean oneri) {
            super(new BorderLayout(12, 0));
            this.hekim = v;
            setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 34));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
            setPreferredSize(new Dimension(300, 82));
            setAlignmentX(LEFT_ALIGNMENT);
            JLabel r = new JLabel(HekimAvatari.ikon(v.getId(), v.getRenk(), 58));
            JLabel ad = new JLabel(v.getKisaAd());
            ad.setFont(Tema.ALT_BASLIK);
            JLabel uz = new JLabel(v.getUzmanlik() + (oneri ? "  ·  önerilen" : ""));
            uz.setFont(Tema.KUCUK);
            uz.setForeground(oneri ? Tema.koyu(PEMBE_KOYU, 0.2) : Tema.SOLUK);
            JLabel bos = new JLabel(haftalikBos > 0 ? "7 günde " + haftalikBos + " boş saat" : "Bu hafta dolu");
            bos.setFont(Tema.KALIN.deriveFont(11.5f));
            bos.setForeground(haftalikBos > 0 ? Tema.NANE_KOYU : Tema.KIRMIZI);
            JPanel y = new JPanel(new GridLayout(3, 1));
            y.setOpaque(false);
            y.add(ad);
            y.add(uz);
            y.add(bos);
            add(r, BorderLayout.WEST);
            add(y, BorderLayout.CENTER);
        }
    }

    /** Onay adımındaki randevu bileti: solda hayvan koçanı, sağda bilgiler, arada delikli çizgi */
    private class RandevuBileti extends JComponent {
        RandevuBileti() { setPreferredSize(new Dimension(760, 290)); }

        @Override
        protected void paintComponent(Graphics g) {
            if (hayvan == null || hekim == null || sahip == null || saatIzgarasi.getSecili() == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int w = getWidth() - 10, h = getHeight() - 12, kocan = 230;
            g2.setColor(new Color(150, 110, 80, 30));
            g2.fillRoundRect(4, 8, w, h, 30, 30);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, w, h, 30, 30);
            g2.setColor(Tema.acik(Tema.NANE, 0.72));
            g2.fillRoundRect(0, 0, kocan, h, 30, 30);
            g2.fillRect(kocan - 30, 0, 30, h);
            // delikler + kesikli çizgi
            g2.setColor(Tema.ARKA_PLAN);
            g2.fillOval(kocan - 14, -14, 28, 28);
            g2.fillOval(kocan - 14, h - 14, 28, 28);
            g2.setColor(Tema.NANE);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 8f}, 0));
            g2.drawLine(kocan, 20, kocan, h - 20);
            // koçan: hayvan
            g2.drawImage(IkonFabrikasi.resim(hayvan.getTurIkon(), hayvan.getIrkRenk(), 120), kocan / 2 - 60, 34, null);
            g2.setFont(Tema.BASLIK);
            g2.setColor(Tema.METIN);
            ortala(g2, hayvan.getAd(), kocan / 2, 190);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.koyu(Tema.NANE_KOYU, 0.25));
            ortala(g2, hayvan.getIrkAdi() == null ? "" : hayvan.getIrkAdi(), kocan / 2, 212);
            ortala(g2, sahip.getAdSoyad(), kocan / 2, 234);
            // sağ taraf
            int x = kocan + 34;
            g2.setFont(Tema.KALIN.deriveFont(11f));
            g2.setColor(PEMBE_KOYU);
            g2.drawString("RANDEVU KARTI", x, 40);
            LocalDate t = tarihSeridi.getSecili();
            g2.setFont(Tema.DEV.deriveFont(46f));
            g2.setColor(Tema.METIN);
            g2.drawString(String.valueOf(t.getDayOfMonth()), x, 98);
            int gx = x + g2.getFontMetrics().stringWidth(String.valueOf(t.getDayOfMonth())) + 12;
            g2.setFont(Tema.ALT_BASLIK.deriveFont(18f));
            g2.drawString(t.getMonth().getDisplayName(TextStyle.FULL, TR) + " " + t.getYear(), gx, 74);
            g2.setFont(Tema.NORMAL.deriveFont(14f));
            g2.setColor(Tema.SOLUK);
            g2.drawString(t.getDayOfWeek().getDisplayName(TextStyle.FULL, TR), gx, 96);
            // saat rozeti
            String saat = saatIzgarasi.getSecili().toString();
            g2.setFont(Tema.BASLIK);
            int sw = g2.getFontMetrics().stringWidth(saat) + 30;
            g2.setColor(Tema.NANE_KOYU);
            g2.fillRoundRect(w - sw - 30, 54, sw, 42, 42, 42);
            g2.setColor(Color.WHITE);
            g2.drawString(saat, w - sw - 15, 83);
            // hekim
            g2.drawImage(HekimAvatari.resim(hekim.getId(), hekim.getRenk(), 64), x, 124, null);
            g2.setFont(Tema.ALT_BASLIK);
            g2.setColor(Tema.METIN);
            g2.drawString(hekim.getKisaAd(), x + 78, 150);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.SOLUK);
            g2.drawString(hekim.getUzmanlik(), x + 78, 172);
            // şikayet + not
            String sik = txtSikayet.getText().isBlank() ? "Genel muayene" : txtSikayet.getText().trim();
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.KALIN);
            g2.drawString("Not: " + (sik.length() > 48 ? sik.substring(0, 47) + "…" : sik), x, 220);
            g2.setFont(Tema.KUCUK);
            g2.setColor(Tema.SOLUK);
            g2.drawString("Lütfen randevudan 10 dakika önce klinikte olun. Aşı karnenizi getirmeyi unutmayın.", x, 244);
            Illustrasyon.patiIzi(g2, w - 40, h - 36, 26, -15, Tema.acik(Tema.SEFTALI, 0.3));
            g2.dispose();
        }
    }

    private static void ortala(Graphics2D g, String s, int cx, int y) {
        g.drawString(s, cx - g.getFontMetrics().stringWidth(s) / 2, y);
    }

    /** Başarı ekranı: konfeti, onay işareti, mutlu hayvanlar */
    private static class Tamam extends JComponent {
        private int no;
        private Hayvan hayvan;
        private Veteriner hekim;
        private LocalDate tarih;
        private LocalTime saat;
        private com.vetklinik.model.Odeme odeme;
        private double kalan;

        void goster(int no, Hayvan h, Veteriner v, LocalDate t, LocalTime s, com.vetklinik.model.Odeme odeme, double kalan) {
            this.odeme = odeme;
            this.kalan = kalan;
            this.no = no;
            this.hayvan = h;
            this.hekim = v;
            this.tarih = t;
            this.saat = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (hayvan == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int w = getWidth(), h = getHeight();
            Illustrasyon.konfeti(g2, w, h, 90, no);
            Illustrasyon.onayIsareti(g2, w / 2.0, 70, 38);
            g2.drawImage(IkonFabrikasi.resim(hayvan.getTurIkon(), hayvan.getIrkRenk(), 96), w / 2 - 230, 26, null);
            g2.drawImage(HekimAvatari.resim(hekim.getId(), hekim.getRenk(), 96), w / 2 + 134, 26, null);
            Illustrasyon.kalp(g2, w / 2.0 - 120, 40, 20, new Color(246, 166, 193));
            Illustrasyon.kalp(g2, w / 2.0 + 100, 40, 20, new Color(246, 166, 193));
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.DEV.deriveFont(28f));
            ortala(g2, "Randevunuz alındı!", w / 2, 160);
            g2.setFont(Tema.ALT_BASLIK.deriveFont(17f));
            g2.setColor(Tema.NANE_KOYU);
            ortala(g2, hayvan.getAd() + " · " + hekim.getKisaAd() + " · "
                    + tarih.format(DateTimeFormatter.ofPattern("d MMMM EEEE", TR)) + " " + saat, w / 2, 194);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.SOLUK);
            ortala(g2, "Randevu numaranız #" + no + " · \"Randevularım\" bölümünden görüp iptal edebilirsiniz.", w / 2, 222);
            // ödeme durumu hapı
            String od = odeme != null ? "Ödeme alındı: " + UiYardimci.para(odeme.getTutar()) + "  ·  " + odeme.getKartMaskeli()
                    : kalan > 0 ? "Ödeme muayene günü klinikte: " + UiYardimci.para(kalan) : null;
            if (od != null) {
                g2.setFont(Tema.KALIN.deriveFont(14f));
                int pw = g2.getFontMetrics().stringWidth(od) + 40;
                Color c = odeme != null ? Tema.NANE_KOYU : Tema.TURUNCU;
                g2.setColor(Tema.acik(c, 0.75));
                g2.fillRoundRect(w / 2 - pw / 2, 242, pw, 36, 36, 36);
                g2.setColor(Tema.koyu(c, 0.25));
                ortala(g2, od, w / 2, 266);
            }
            g2.dispose();
        }
    }
}
