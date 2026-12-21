package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.dao.AnketDao.PuanFiltresi;
import com.vetklinik.dao.AnketDao.Siralama;
import com.vetklinik.dao.PortalDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Anket;
import com.vetklinik.model.AnketYorumu;
import com.vetklinik.model.Enumlar.NpsGrubu;
import com.vetklinik.model.HekimDurumu;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.model.Sahip;
import com.vetklinik.model.SahipDegerlendirmesi;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.bilesen.BosDurum;
import com.vetklinik.ui.bilesen.GenislikTakipPaneli;
import com.vetklinik.ui.bilesen.PatiPuan;
import com.vetklinik.ui.bilesen.YorumKarti;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * ONLINE PORTAL → "Memnuniyet Anketi" sekmesi (hayvan sahipleri için).
 *
 * Üç alt sekme:
 *  1) Hekimleri değerlendir : sahip TC + telefonla giriş yapar; muayene olduğu her hekim için durumunu görür
 *                             ve bekleyen muayeneyi pati puanı + yorumla değerlendirir.
 *  2) Değerlendirmelerim    : gönderdiği değerlendirmeler; 7 gün içinde düzenleyebilir.
 *  3) Sahiplerimizin yorumları : herkese açık (giriş gerekmez). Hekime, puana göre süzülür ve sıralanır;
 *                             yanında seçilen hekimin puan özeti ve pati dağılımı görünür.
 *
 * Kurallar (AnketDao): yalnızca kendi hayvanının TAMAMLANMIŞ muayenesi, 90 gün içinde, bir kez değerlendirilir.
 * Yorumlarda telefon/TC/e-posta reddedilir; sahibin adı maskelenir; yönetici uygunsuz yorumu gizleyebilir.
 */
public class DegerlendirmePaneli extends JPanel {

    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final DateTimeFormatter GUN = DateTimeFormatter.ofPattern("d MMMM yyyy", TR);
    private static final Color PEMBE_KOYU = new Color(0xE987A8);
    private static final String[] SEKMELER = {"Hekimleri değerlendir", "Değerlendirmelerim", "Sahiplerimizin yorumları"};

    private final AnketDao anketDao = new AnketDao();
    private final PortalDao portalDao = new PortalDao();
    private final VeterinerDao veterinerDao = new VeterinerDao();
    private final Runnable randevuAl;   // "Randevu al" düğmesi portalın randevu sihirbazını açar

    private Sahip sahip;                 // giriş yapan hayvan sahibi (null = misafir)

    // ---- üst bölüm ----
    private final JLabel lblKlinikPuan = new JLabel("—");
    private final PatiPuan patiKlinik = new PatiPuan(18);
    private final JLabel lblKlinikAlt = new JLabel();
    private final JTextField txtTc = new JTextField(11);
    private final JTextField txtTel = new JTextField(11);
    private final CardLayout girisKart = new CardLayout();
    private final JPanel girisKap = new JPanel(girisKart);
    private final JLabel lblMerhaba = new JLabel();
    private final JLabel lblOzetSahip = new JLabel();

    // ---- sekmeler ----
    private final CardLayout sekmeKart = new CardLayout();
    private final JPanel sekmeKap = new JPanel(sekmeKart);
    private final List<HapSekme> hapSekmeler = new ArrayList<>();
    private int seciliSekme;

    // 1) hekimler
    private final CardLayout hKart = new CardLayout();
    private final JPanel hKap = new JPanel(hKart);
    private final GenislikTakipPaneli hekimIzgara = new GenislikTakipPaneli(new GridLayout(0, 2, 14, 14));
    private final JScrollPane hekimKaydir = kaydir(hekimIzgara);

    // 2) değerlendirmelerim
    private final CardLayout dKart = new CardLayout();
    private final JPanel dKap = new JPanel(dKart);
    private final BosDurum dBos = new BosDurum("Önce giriş yapın", "TC Kimlik No ve telefonunuzla giriş yapınca değerlendirmeleriniz burada görünür.");
    private final GenislikTakipPaneli dListe = new GenislikTakipPaneli(null);
    private final JScrollPane dKaydir = kaydir(dListe);

    // 3) herkese açık yorumlar
    private final JComboBox<HekimSecenek> cmbHekim = new JComboBox<>();
    private final JComboBox<PuanFiltresi> cmbPuan = new JComboBox<>(PuanFiltresi.values());
    private final JComboBox<Siralama> cmbSirala = new JComboBox<>(Siralama.values());
    private final GenislikTakipPaneli yorumListe = new GenislikTakipPaneli(null);
    private final JScrollPane yorumKaydir = kaydir(yorumListe);
    private final OzetKarti ozetKarti = new OzetKarti();
    private boolean comboYukleniyor;

    public DegerlendirmePaneli(Runnable randevuAl) {
        super(new BorderLayout(0, 12));
        this.randevuAl = randevuAl;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 40, 18, 40));

        JPanel ust = new JPanel(new BorderLayout(0, 12));
        ust.setOpaque(false);
        ust.add(baslikKarti(), BorderLayout.NORTH);
        ust.add(sekmeCubugu(), BorderLayout.SOUTH);
        add(ust, BorderLayout.NORTH);

        sekmeKap.setOpaque(false);
        sekmeKap.add(hekimSekmesi(), "0");
        sekmeKap.add(degerlendirmelerimSekmesi(), "1");
        sekmeKap.add(yorumlarSekmesi(), "2");
        add(sekmeKap, BorderLayout.CENTER);
        sekmeSec(0);
    }

    // ===================================================================
    //  DIŞARIYA AÇIK METOTLAR (RandevuPortali kullanır)
    // ===================================================================

    /** Sekme her açıldığında verileri tazeler */
    public void yenile() {
        klinikOzetiniYukle();
        hekimSecenekleriniYukle();
        yorumlariYukle();
        sahipVerileriniYukle();
    }

    /** Portalın başka bir yerinde (randevu sihirbazı, Randevularım) kimliği doğrulanan sahip burada da girişli sayılır */
    public void oturumAc(Sahip s) {
        this.sahip = s;
        txtTc.setText(s.getTcNo());
        txtTel.setText(s.getTelefon());
        sahipVerileriniYukle();
    }

    /** Hekim kartındaki "Yorumları oku": 3. sekmeye geçip o hekimi seçer */
    public void hekimYorumlari(int veterinerId) {
        for (int i = 0; i < cmbHekim.getItemCount(); i++) {
            HekimSecenek h = cmbHekim.getItemAt(i);
            if (h.id() != null && h.id() == veterinerId) cmbHekim.setSelectedIndex(i);
        }
        sekmeSec(2);
    }

    // ===================================================================
    //  ÜST KART: başlık, klinik puanı, giriş
    // ===================================================================
    private JComponent baslikKarti() {
        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(18, 10));
        kart.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));

        JLabel b = UiYardimci.baslik("Memnuniyet Anketi");
        b.setIcon(IkonFabrikasi.ikon("PATI", "#F6A6C1", 30));
        b.setIconTextGap(10);
        JLabel a = new JLabel("Muayene olduğunuz hekimlerimizi değerlendirin, yorumlarınızla diğer patili ailelere yol gösterin.");
        a.setForeground(Tema.SOLUK);
        JPanel sol = new JPanel(new GridLayout(2, 1, 0, 2));
        sol.setOpaque(false);
        sol.add(b);
        sol.add(a);

        lblKlinikPuan.setFont(Tema.DEV);
        lblKlinikPuan.setForeground(Tema.METIN);
        lblKlinikAlt.setFont(Tema.KUCUK);
        lblKlinikAlt.setForeground(Tema.SOLUK);
        JPanel puanSag = new JPanel(new GridLayout(2, 1, 0, 2));
        puanSag.setOpaque(false);
        JPanel pp = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        pp.setOpaque(false);
        pp.add(patiKlinik);
        puanSag.add(pp);
        puanSag.add(lblKlinikAlt);
        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        sag.setOpaque(false);
        sag.add(lblKlinikPuan);
        sag.add(puanSag);

        kart.add(sol, BorderLayout.CENTER);
        kart.add(sag, BorderLayout.EAST);
        kart.add(girisSatiri(), BorderLayout.SOUTH);
        return kart;
    }

    private JComponent girisSatiri() {
        YumusakButon giris = new YumusakButon("Giriş yap", Tema.NANE_KOYU);
        giris.addActionListener(e -> girisYap());
        txtTel.addActionListener(e -> girisYap());
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        form.setOpaque(false);
        form.add(new JLabel("TC Kimlik No"));
        form.add(txtTc);
        form.add(new JLabel("Telefon"));
        form.add(txtTel);
        form.add(giris);
        JLabel not = new JLabel("Şifre gerekmez · Değerlendirme için randevudaki bilgilerinizi kullanın");
        not.setFont(Tema.KUCUK);
        not.setForeground(Tema.SOLUK);
        form.add(not);

        lblMerhaba.setFont(Tema.ALT_BASLIK);
        lblOzetSahip.setForeground(Tema.SOLUK);
        YumusakButon cikis = YumusakButon.ikincil("Çıkış");
        cikis.addActionListener(e -> cikisYap());
        JPanel hos = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        hos.setOpaque(false);
        hos.add(lblMerhaba);
        hos.add(lblOzetSahip);
        hos.add(cikis);

        girisKap.setOpaque(false);
        girisKap.add(form, "form");
        girisKap.add(hos, "hos");
        girisKap.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.CIZGI),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        return girisKap;
    }

    private void girisYap() {
        try {
            String tc = Dogrulayici.tcNo(txtTc.getText());
            String tel = Dogrulayici.telefon(txtTel.getText());
            Optional<Sahip> s = portalDao.sahipGetir(tc, tel);
            if (s.isEmpty()) {
                UiYardimci.hata(this, "Kayıt bulunamadı. TC Kimlik No ve telefon, randevu alırken verdiğiniz bilgilerle eşleşmeli.");
                return;
            }
            oturumAc(s.get());
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void cikisYap() {
        sahip = null;
        txtTc.setText("");
        txtTel.setText("");
        sahipVerileriniYukle();
    }

    private void klinikOzetiniYukle() {
        try {
            PuanOzeti o = anketDao.klinikOzeti();
            lblKlinikPuan.setText(o.genelMetin());
            patiKlinik.setPuan(o.varMi() ? o.genel() : 0);
            lblKlinikAlt.setText(o.varMi()
                    ? o.sayi() + " değerlendirme · sahiplerin %" + Math.round(o.destekci() * 100.0 / o.sayi()) + "'i tavsiye ediyor"
                    : "Henüz değerlendirme yok");
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    // ===================================================================
    //  SEKME ÇUBUĞU (hap şeklinde sekmeler)
    // ===================================================================
    private JComponent sekmeCubugu() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        for (int i = 0; i < SEKMELER.length; i++) {
            final int k = i;
            HapSekme h = new HapSekme(SEKMELER[i]);
            h.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { sekmeSec(k); }
            });
            hapSekmeler.add(h);
            p.add(h);
        }
        return p;
    }

    private void sekmeSec(int i) {
        seciliSekme = i;
        sekmeKart.show(sekmeKap, String.valueOf(i));
        for (int k = 0; k < hapSekmeler.size(); k++) hapSekmeler.get(k).setSecili(k == i);
        SwingUtilities.invokeLater(() -> {
            for (JScrollPane sp : new JScrollPane[]{hekimKaydir, dKaydir, yorumKaydir}) sp.getVerticalScrollBar().setValue(0);
        });
    }

    /** Seçilince nane renginde dolan hap sekme; sağında isteğe bağlı sayaç ("2") */
    private static class HapSekme extends JLabel {
        private boolean secili;
        private int sayac;

        HapSekme(String yazi) {
            super(yazi, SwingConstants.CENTER);
            setFont(Tema.KALIN);
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setSecili(boolean s) {
            secili = s;
            setForeground(s ? Color.WHITE : Tema.METIN);
            repaint();
        }

        void setSayac(int n) {
            sayac = n;
            // sayaç rozeti için sağda yer aç (yazının üstüne binmesin)
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, n > 0 ? 18 + 24 : 18));
            revalidate();
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int w = getWidth(), h = getHeight();
            g2.setColor(secili ? Tema.NANE_KOYU : Color.WHITE);
            g2.fillRoundRect(0, 0, w, h, h, h);
            if (!secili) {
                g2.setColor(Tema.CIZGI);
                g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            }
            g2.dispose();
            super.paintComponent(g);
            if (sayac > 0) {
                Graphics2D g3 = (Graphics2D) g.create();
                Tema.antialias(g3);
                int d = 18, x = w - d - 14, y = (h - d) / 2;
                g3.setColor(PEMBE_KOYU);
                g3.fillOval(x, y, d, d);
                g3.setColor(Color.WHITE);
                g3.setFont(Tema.KALIN.deriveFont(11f));
                String s = String.valueOf(sayac);
                FontMetrics fm = g3.getFontMetrics();
                g3.drawString(s, x + d / 2 - fm.stringWidth(s) / 2, y + d / 2 + fm.getAscent() / 2 - 2);
                g3.dispose();
            }
        }
    }

    // ===================================================================
    //  GİRİŞLİ SAHİBİN VERİLERİ (sekme 1 ve 2)
    // ===================================================================
    private void sahipVerileriniYukle() {
        if (sahip == null) {
            girisKart.show(girisKap, "form");
            hKart.show(hKap, "bos");
            dBos.setMesaj("Önce giriş yapın", "TC Kimlik No ve telefonunuzla giriş yapınca değerlendirmeleriniz burada görünür.");
            dKart.show(dKap, "bos");
            hapSekmeler.get(0).setSayac(0);
            return;
        }
        try {
            List<HekimDurumu> durumlar = anketDao.hekimDurumlari(sahip.getId());
            List<SahipDegerlendirmesi> benim = anketDao.sahibinDegerlendirmeleri(sahip.getId());
            List<Muayene> bekleyen = anketDao.bekleyenler(sahip.getId());

            lblMerhaba.setText("Merhaba " + Dogrulayici.isimMaskele(sahip.getAdSoyad()));
            lblOzetSahip.setText(bekleyen.isEmpty()
                    ? benim.size() + " değerlendirme yaptınız · bekleyen muayeneniz yok"
                    : bekleyen.size() + " muayeneniz değerlendirmenizi bekliyor · " + benim.size() + " değerlendirme yaptınız");
            girisKart.show(girisKap, "hos");
            hapSekmeler.get(0).setSayac(bekleyen.size());

            hekimIzgara.removeAll();
            for (HekimDurumu d : durumlar) hekimIzgara.add(new HekimKarti(d));
            hekimIzgara.revalidate();
            hekimIzgara.repaint();
            hKart.show(hKap, "liste");

            degerlendirmelerimiDoldur(benim, bekleyen);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** Değerlendirme gönderildi ya da düzenlendi: her şeyi tazele (klinik puanı da değişti) */
    private void degisti() {
        klinikOzetiniYukle();
        yorumlariYukle();
        sahipVerileriniYukle();
    }

    // ===================================================================
    //  SEKME 1: HEKİMLERİ DEĞERLENDİR
    // ===================================================================
    private JComponent hekimSekmesi() {
        BosDurum bos = new BosDurum("Değerlendirmek için giriş yapın",
                "Yukarıya TC Kimlik No ve telefonunuzu yazın. Muayene olduğunuz hekimler burada listelenir.");
        hekimIzgara.setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        hKap.setOpaque(false);
        hKap.add(bos, "bos");
        hKap.add(hekimKaydir, "liste");
        return hKap;
    }

    /** Bir hekimin kartı: avatar, klinik puanı, sahibin durumu ve duruma göre değişen düğme */
    private class HekimKarti extends YuvarlakPanel {
        HekimKarti(HekimDurumu d) {
            super(new BorderLayout(14, 10));
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            Veteriner v = d.hekim();
            PuanOzeti o = d.klinikOzeti();

            JLabel avatar = new JLabel(HekimAvatari.ikon(v.getId(), v.getRenk(), 64));
            avatar.setVerticalAlignment(SwingConstants.TOP);

            JLabel ad = new JLabel(v.getKisaAd());
            ad.setFont(Tema.ALT_BASLIK);
            JLabel uzm = new JLabel(v.getUzmanlik() == null ? "Veteriner hekim" : v.getUzmanlik());
            uzm.setFont(Tema.KUCUK);
            uzm.setForeground(Tema.SOLUK);

            PatiPuan p = new PatiPuan(16);
            p.setPuan(o.varMi() ? o.genel() : 0);
            JLabel puanYazi = new JLabel(o.varMi() ? o.genelMetin() + "  ·  " + o.sayi() + " değerlendirme"
                    : "Henüz değerlendirme yok");
            puanYazi.setFont(Tema.KUCUK);
            puanYazi.setForeground(Tema.SOLUK);
            JPanel puanSatiri = satir(p, puanYazi);

            HekimDurumu.Durum durum = d.durum();
            Color renk = switch (durum) {   // SWITCH İFADESİ: duruma göre rozet rengi
                case BEKLIYOR -> Tema.PEMBE;
                case DEGERLENDIRDI -> Tema.NANE;
                case SURESI_DOLDU -> Tema.LIMON;
                case MUAYENE_YOK -> Tema.SOLUK;
            };
            String ayrinti = switch (durum) {
                case BEKLIYOR -> d.bekleyenler().size() == 1 ? "1 muayene" : d.bekleyenler().size() + " muayene";
                case DEGERLENDIRDI -> "Sizin puanınız " + String.format(TR, "%.1f", d.benimOrtalamam()) + " pati";
                case SURESI_DOLDU -> "Değerlendirme muayeneden sonraki " + AnketDao.ANKET_SURESI_GUN + " gün içinde yapılır";
                case MUAYENE_YOK -> "Muayeneden sonra değerlendirebilirsiniz";
            };
            JLabel ayr = new JLabel(ayrinti);
            ayr.setFont(Tema.KUCUK);
            ayr.setForeground(Tema.SOLUK);
            JPanel durumSatiri = satir(new Rozet(durum.toString(), renk), ayr);

            JPanel orta = new JPanel(new GridLayout(4, 1, 0, 3));
            orta.setOpaque(false);
            orta.add(ad);
            orta.add(uzm);
            orta.add(puanSatiri);
            orta.add(durumSatiri);

            JPanel dugmeler = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            dugmeler.setOpaque(false);
            switch (durum) {
                case BEKLIYOR -> {
                    YumusakButon b = new YumusakButon("Değerlendir", PEMBE_KOYU);
                    b.addActionListener(e -> degerlendir(b, d.bekleyenler()));
                    dugmeler.add(b);
                }
                case DEGERLENDIRDI -> {
                    YumusakButon b = YumusakButon.ikincil("Değerlendirmelerim");
                    b.addActionListener(e -> sekmeSec(1));
                    dugmeler.add(b);
                }
                case MUAYENE_YOK -> {
                    YumusakButon b = YumusakButon.ikincil("Randevu al");
                    b.addActionListener(e -> randevuAl.run());
                    dugmeler.add(b);
                }
                default -> { }
            }
            YumusakButon yorumlar = YumusakButon.ikincil("Yorumları oku");
            yorumlar.addActionListener(e -> hekimYorumlari(v.getId()));
            YumusakButon profil = YumusakButon.ikincil("Profil");
            profil.addActionListener(e -> HekimProfilDialog.goster(DegerlendirmePaneli.this, v.getId()));
            dugmeler.add(yorumlar);
            dugmeler.add(profil);

            add(avatar, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(dugmeler, BorderLayout.SOUTH);
        }
    }

    /**
     * Tek bekleyen muayene varsa anket hemen açılır; birden çoksa hangi muayene olduğu küçük bir menüden seçilir.
     */
    private void degerlendir(Component kaynak, List<Muayene> bekleyenler) {
        if (bekleyenler.size() == 1) {
            anketAc(bekleyenler.get(0));
            return;
        }
        JPopupMenu menu = new JPopupMenu();
        for (Muayene m : bekleyenler) {
            JMenuItem mi = new JMenuItem(m.getHayvanAdi() + "  ·  " + m.getTarih().format(GUN)
                    + (m.getSikayet() == null ? "" : "  ·  " + m.getSikayet()),
                    IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 22));
            mi.addActionListener(e -> anketAc(m));
            menu.add(mi);
        }
        menu.show(kaynak, 0, kaynak.getHeight());
    }

    private void anketAc(Muayene m) {
        if (AnketDialog.ac(this, m, sahip.getId())) degisti();
    }

    // ===================================================================
    //  SEKME 2: DEĞERLENDİRMELERİM
    // ===================================================================
    private JComponent degerlendirmelerimSekmesi() {
        dListe.setLayout(new BoxLayout(dListe, BoxLayout.Y_AXIS));
        dListe.setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        dKap.setOpaque(false);
        dKap.add(dBos, "bos");
        dKap.add(dKaydir, "liste");
        return dKap;
    }

    private void degerlendirmelerimiDoldur(List<SahipDegerlendirmesi> benim, List<Muayene> bekleyen) {
        dListe.removeAll();
        if (benim.isEmpty() && bekleyen.isEmpty()) {
            dBos.setMesaj("Henüz değerlendirmeniz yok", "Muayeneniz tamamlandığında hekiminizi buradan değerlendirebilirsiniz.");
            dKart.show(dKap, "bos");
            return;
        }
        if (!bekleyen.isEmpty()) {
            dListe.add(bolumBasligi("Değerlendirmenizi bekleyen muayeneler"));
            for (Muayene m : bekleyen) {
                dListe.add(new BekleyenSatiri(m));
                dListe.add(Box.createVerticalStrut(8));
            }
            dListe.add(Box.createVerticalStrut(8));
        }
        if (!benim.isEmpty()) {
            double ort = benim.stream().mapToDouble(x -> x.anket().ortalama()).average().orElse(0);
            dListe.add(bolumBasligi("Gönderdiğiniz değerlendirmeler  ·  " + benim.size() + " adet, ortalamanız "
                    + String.format(TR, "%.1f", ort) + " pati"));
            for (SahipDegerlendirmesi d : benim) {
                dListe.add(new DegerlendirmeKarti(d));
                dListe.add(Box.createVerticalStrut(10));
            }
        }
        dListe.revalidate();
        dListe.repaint();
        dKart.show(dKap, "liste");
    }

    /** Değerlendirilmeyi bekleyen muayene: tek satır + "Değerlendir" */
    private class BekleyenSatiri extends YuvarlakPanel {
        BekleyenSatiri(Muayene m) {
            super(new BorderLayout(12, 0), new Color(0xFFF6FA), 18);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            JLabel hay = new JLabel(m.getHayvanAdi() + "  ·  Dr. " + m.getVeterinerAdi() + "  ·  "
                    + m.getTarih().format(GUN), IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 32), SwingConstants.LEFT);
            hay.setFont(Tema.KALIN);
            hay.setIconTextGap(10);
            long kalan = AnketDao.ANKET_SURESI_GUN - java.time.temporal.ChronoUnit.DAYS.between(m.getTarih(), LocalDate.now());
            JLabel sure = new JLabel("Son " + Math.max(0, kalan) + " gün");
            sure.setFont(Tema.KUCUK);
            sure.setForeground(Tema.SOLUK);
            YumusakButon b = new YumusakButon("Değerlendir", PEMBE_KOYU);
            b.addActionListener(e -> anketAc(m));
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            sag.setOpaque(false);
            sag.add(sure);
            sag.add(b);
            add(hay, BorderLayout.CENTER);
            add(sag, BorderLayout.EAST);
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        }
    }

    /** Sahibin gönderdiği bir değerlendirme: 4 kategori, tavsiye, yorum, yayın durumu, Düzenle */
    private class DegerlendirmeKarti extends YuvarlakPanel {
        DegerlendirmeKarti(SahipDegerlendirmesi d) {
            super(new BorderLayout(14, 6));
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
            Anket a = d.anket();

            JLabel hayvan = new JLabel(IkonFabrikasi.ikon(d.turIkon(), d.irkRenk(), 44));
            hayvan.setVerticalAlignment(SwingConstants.TOP);

            JLabel baslik = new JLabel(d.hayvanAdi() + "  ·  Dr. " + d.veterinerAdi(),
                    HekimAvatari.ikon(d.veterinerId(), d.veterinerRenk(), 22), SwingConstants.LEFT);
            baslik.setHorizontalTextPosition(SwingConstants.LEFT);
            baslik.setIconTextGap(8);
            baslik.setFont(Tema.ALT_BASLIK);
            JLabel tarihler = new JLabel("Muayene: " + gun(d.muayeneTarihi()) + "   ·   Gönderildi: " + gun(d.tarih())
                    + (d.duzenlendiMi() ? "   ·   Düzenlendi: " + gun(d.duzenleme()) : ""));
            tarihler.setFont(Tema.KUCUK);
            tarihler.setForeground(Tema.SOLUK);
            JPanel bas = new JPanel(new GridLayout(2, 1, 0, 2));
            bas.setOpaque(false);
            bas.add(baslik);
            bas.add(tarihler);

            JPanel kategoriler = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            kategoriler.setOpaque(false);
            String[] adlar = {"Genel", "Hekim", "Temizlik", "Bekleme"};
            int[] puanlar = {a.puanGenel(), a.puanHekim(), a.puanTemizlik(), a.puanBekleme()};
            for (int i = 0; i < adlar.length; i++) {
                JLabel l = new JLabel(adlar[i] + " ");
                l.setFont(Tema.KUCUK);
                l.setForeground(Tema.SOLUK);
                PatiPuan p = new PatiPuan(12);
                p.setPuan(puanlar[i]);
                kategoriler.add(l);
                kategoriler.add(p);
                kategoriler.add(Box.createHorizontalStrut(16));
            }
            NpsGrubu g = a.npsGrubu();
            kategoriler.add(new Rozet("Tavsiye " + a.tavsiye() + "/10 · " + g.toString().replaceAll(" \\(.*\\)", ""),
                    new Color(g.getRenk())));

            JTextArea yorum = new JTextArea();
            yorum.setLineWrap(true);
            yorum.setWrapStyleWord(true);
            yorum.setEditable(false);
            yorum.setFocusable(false);
            yorum.setOpaque(false);
            ((javax.swing.text.DefaultCaret) yorum.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
            if (a.yorum() == null) {
                yorum.setText("Yorum yazmadınız.");
                yorum.setFont(Tema.KUCUK);
                yorum.setForeground(Tema.SOLUK);
            } else {
                yorum.setText("“" + a.yorum() + "”");
                yorum.setFont(Tema.NORMAL.deriveFont(Font.ITALIC, 13f));
                yorum.setForeground(Tema.METIN);
            }

            JPanel orta = new JPanel(new BorderLayout(0, 6));
            orta.setOpaque(false);
            orta.add(bas, BorderLayout.NORTH);
            orta.add(kategoriler, BorderLayout.CENTER);
            orta.add(yorum, BorderLayout.SOUTH);

            // Sağ: yayın durumu + düzenle
            Rozet yayin;
            if (d.gizli()) yayin = new Rozet("Klinik tarafından gizlendi", Tema.KIRMIZI);
            else if (a.yorum() == null) yayin = new Rozet("Yalnızca puan", Tema.GOK);
            else if (a.yayinIzni()) yayin = new Rozet("Profilde yayında", Tema.NANE);
            else yayin = new Rozet("Yalnızca klinik görür", Tema.LAVANTA);
            YumusakButon duzenle = YumusakButon.ikincil("Düzenle");
            duzenle.setEnabled(d.duzenlenebilir());
            duzenle.addActionListener(e -> {
                if (AnketDialog.duzenle(DegerlendirmePaneli.this, d, sahip.getId())) degisti();
            });
            JLabel kalan = new JLabel(d.gizli() ? "Düzenlenemez"
                    : d.duzenlenebilir() ? d.kalanDuzenlemeGunu() + " gün içinde düzenleyebilirsiniz" : "Düzenleme süresi doldu");
            kalan.setFont(Tema.KUCUK);
            kalan.setForeground(Tema.SOLUK);
            JPanel sag = new JPanel();
            sag.setOpaque(false);
            sag.setLayout(new BoxLayout(sag, BoxLayout.Y_AXIS));
            for (JComponent c : new JComponent[]{yayin, duzenle, kalan}) {
                c.setAlignmentX(RIGHT_ALIGNMENT);
                sag.add(c);
                sag.add(Box.createVerticalStrut(8));
            }
            sag.setPreferredSize(new Dimension(210, 90));

            add(hayvan, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(sag, BorderLayout.EAST);
            setAlignmentX(LEFT_ALIGNMENT);
        }

        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    // ===================================================================
    //  SEKME 3: SAHİPLERİMİZİN YORUMLARI (herkese açık)
    // ===================================================================

    /** Hekim seçim kutusunun bir satırı: id null = tüm hekimler */
    private record HekimSecenek(Integer id, String ad, String renk) {
        @Override public String toString() { return ad; }
    }

    private JComponent yorumlarSekmesi() {
        for (JComboBox<?> c : new JComboBox<?>[]{cmbHekim, cmbPuan, cmbSirala}) {
            c.setFont(Tema.NORMAL);
            c.addActionListener(e -> { if (!comboYukleniyor) yorumlariYukle(); });
        }
        JPanel filtre = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filtre.setOpaque(false);
        filtre.add(etiket("Hekim"));
        filtre.add(cmbHekim);
        filtre.add(etiket("Puan"));
        filtre.add(cmbPuan);
        filtre.add(etiket("Sırala"));
        filtre.add(cmbSirala);
        JLabel gizlilik = new JLabel("Yalnızca sahibinin yayın izni verdiği yorumlar, adı kısaltılarak gösterilir.");
        gizlilik.setFont(Tema.KUCUK);
        gizlilik.setForeground(Tema.SOLUK);
        filtre.add(gizlilik);

        yorumListe.setLayout(new BoxLayout(yorumListe, BoxLayout.Y_AXIS));
        yorumListe.setBorder(BorderFactory.createEmptyBorder(0, 2, 8, 2));

        JPanel govde = new JPanel(new BorderLayout(14, 0));
        govde.setOpaque(false);
        govde.add(ozetKarti, BorderLayout.WEST);
        govde.add(yorumKaydir, BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(filtre, BorderLayout.NORTH);
        p.add(govde, BorderLayout.CENTER);
        return p;
    }

    private void hekimSecenekleriniYukle() {
        try {
            HekimSecenek onceki = (HekimSecenek) cmbHekim.getSelectedItem();
            comboYukleniyor = true;
            cmbHekim.removeAllItems();
            cmbHekim.addItem(new HekimSecenek(null, "Tüm hekimler", null));
            for (Veteriner v : veterinerDao.tumu()) cmbHekim.addItem(new HekimSecenek(v.getId(), v.getKisaAd(), v.getRenk()));
            if (onceki != null) {
                for (int i = 0; i < cmbHekim.getItemCount(); i++) {
                    if (java.util.Objects.equals(cmbHekim.getItemAt(i).id(), onceki.id())) cmbHekim.setSelectedIndex(i);
                }
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        } finally {
            comboYukleniyor = false;
        }
    }

    private void yorumlariYukle() {
        HekimSecenek h = (HekimSecenek) cmbHekim.getSelectedItem();
        Integer vetId = h == null ? null : h.id();
        try {
            PuanOzeti o = vetId == null ? anketDao.klinikOzeti() : anketDao.hekimOzeti(vetId);
            ozetKarti.guncelle(h == null ? "Tüm hekimler" : h.ad(), vetId, h == null ? null : h.renk(), o, anketDao.patiDagilimi(vetId));

            List<AnketYorumu> liste = anketDao.yayinlananYorumlar(vetId, (PuanFiltresi) cmbPuan.getSelectedItem(),
                    (Siralama) cmbSirala.getSelectedItem(), 50);
            yorumListe.removeAll();
            if (liste.isEmpty()) {
                BosDurum b = new BosDurum("Bu seçime uygun yorum yok", "Farklı bir hekim ya da puan seçmeyi deneyin.");
                b.setAlignmentX(LEFT_ALIGNMENT);
                yorumListe.add(b);
            }
            for (AnketYorumu y : liste) {
                yorumListe.add(new YorumKarti(y, vetId == null));
                yorumListe.add(Box.createVerticalStrut(8));
            }
            yorumListe.revalidate();
            yorumListe.repaint();
            SwingUtilities.invokeLater(() -> yorumKaydir.getVerticalScrollBar().setValue(0));
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** Sol özet kartı: büyük puan, pati, tavsiye oranı, 5→1 pati dağılımı ve kategori ortalamaları */
    private static class OzetKarti extends YuvarlakPanel {
        private String ad = "";
        private Integer vetId;
        private String vetRenk;
        private PuanOzeti o = PuanOzeti.bos();
        private Map<Integer, Integer> dagilim = Map.of();

        OzetKarti() {
            super(null);
            setPreferredSize(new Dimension(290, 400));
        }

        void guncelle(String ad, Integer vetId, String vetRenk, PuanOzeti o, Map<Integer, Integer> dagilim) {
            this.ad = ad;
            this.vetId = vetId;
            this.vetRenk = vetRenk;
            this.o = o;
            this.dagilim = dagilim;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int x = 20, w = getWidth() - 40, y = 18;

            if (vetId != null) g2.drawImage(HekimAvatari.resim(vetId, vetRenk, 36), x, y - 4, null);
            else g2.drawImage(IkonFabrikasi.resim("PATI", "#F6A6C1", 34), x, y - 4, null);
            g2.setFont(Tema.ALT_BASLIK);
            g2.setColor(Tema.METIN);
            g2.drawString(ad, x + 46, y + 20);
            y += 54;

            g2.setFont(Tema.DEV.deriveFont(38f));
            g2.drawString(o.genelMetin(), x, y + 30);
            int px = x + g2.getFontMetrics().stringWidth(o.genelMetin()) + 12;
            PatiPuan.ciz(g2, px, y + 4, 18, o.varMi() ? o.genel() : 0);
            g2.setFont(Tema.KUCUK);
            g2.setColor(Tema.SOLUK);
            g2.drawString(o.sayi() + " değerlendirme", px, y + 38);
            y += 56;
            if (o.varMi()) {
                int oran = (int) Math.round(o.destekci() * 100.0 / o.sayi());
                g2.setFont(Tema.KALIN);
                g2.setColor(Tema.NANE_KOYU);
                g2.drawString("Sahiplerin %" + oran + "'i tavsiye ediyor", x, y);
            }
            y += 22;

            // 5 → 1 pati dağılımı
            int toplam = dagilim.values().stream().mapToInt(Integer::intValue).sum();
            g2.setFont(Tema.KUCUK);
            for (int p = 5; p >= 1; p--) {
                int n = dagilim.getOrDefault(p, 0);
                g2.setColor(Tema.METIN);
                g2.drawString(p + " pati", x, y + 11);
                int bx = x + 48, bw = w - 48 - 30;
                g2.setColor(Tema.CIZGI);
                g2.fillRoundRect(bx, y + 2, bw, 10, 10, 10);
                if (toplam > 0 && n > 0) {
                    g2.setColor(p >= 4 ? Tema.NANE : p == 3 ? Tema.LIMON : Tema.SEFTALI);
                    g2.fillRoundRect(bx, y + 2, Math.max(10, bw * n / toplam), 10, 10, 10);
                }
                g2.setColor(Tema.SOLUK);
                g2.drawString(String.valueOf(n), bx + bw + 8, y + 11);
                y += 20;
            }
            y += 12;

            // Kategori ortalamaları
            g2.setColor(Tema.CIZGI);
            g2.drawLine(x, y, x + w, y);
            y += 20;
            String[] adlar = {"Genel memnuniyet", "Hekimin ilgisi", "Temizlik", "Bekleme süresi"};
            double[] d = {o.genel(), o.hekim(), o.temizlik(), o.bekleme()};
            for (int i = 0; i < adlar.length; i++) {
                g2.setFont(Tema.NORMAL);
                g2.setColor(Tema.METIN);
                g2.drawString(adlar[i], x, y);
                String v = o.varMi() ? String.format(TR, "%.1f", d[i]) : "—";
                g2.setFont(Tema.KALIN);
                g2.drawString(v, x + w - g2.getFontMetrics().stringWidth(v), y);
                y += 22;
            }
            g2.dispose();
        }
    }

    // ===================================================================
    //  yardımcılar
    // ===================================================================
    private static JScrollPane kaydir(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private static JPanel satir(JComponent a, JComponent b) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    private static JLabel etiket(String s) {
        JLabel l = new JLabel(s);
        l.setFont(Tema.KALIN);
        return l;
    }

    private static JComponent bolumBasligi(String yazi) {
        JLabel l = UiYardimci.altBaslik(yazi);
        l.setBorder(BorderFactory.createEmptyBorder(0, 4, 8, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static String gun(String zaman) {
        try {
            return LocalDate.parse(zaman.substring(0, 10)).format(GUN);
        } catch (RuntimeException e) {
            return zaman;
        }
    }
}
