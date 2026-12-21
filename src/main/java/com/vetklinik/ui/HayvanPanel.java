package com.vetklinik.ui;

import com.vetklinik.dao.AsiDao;
import com.vetklinik.dao.ErisimDao;
import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.dao.SahipDao;
import com.vetklinik.dao.TurIrkDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Asi;
import com.vetklinik.model.Enumlar.Cinsiyet;
import com.vetklinik.model.Enumlar.ErisimIslemi;
import com.vetklinik.model.Enumlar.KayitTuru;
import com.vetklinik.model.Enumlar.MuayeneDurum;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.Enumlar.SaglikDurumu;
import com.vetklinik.model.ErisimKaydi;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Irk;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Sahip;
import com.vetklinik.model.Tur;
import com.vetklinik.ui.grafik.CizgiGrafik;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;
import com.vetklinik.util.FotoUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hastalarımız: sol tarafta hayvan listesi, sağda profil kartı (fotoğraf + bilgiler)
 * ve altta hasta geçmişi (muayeneler, aşı kartı, kilo takibi).
 */
public class HayvanPanel extends Sayfa {

    private final HayvanDao dao = new HayvanDao();
    private final SahipDao sahipDao = new SahipDao();
    private final TurIrkDao turIrkDao = new TurIrkDao();
    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final AsiDao asiDao = new AsiDao();
    private final Rol rol;

    private Hayvan secili;
    private String fotoYolu;          // formda gösterilen (henüz kaydedilmemiş olabilir)
    private boolean dolduruluyor;     // combo olaylarını geçici olarak susturmak için

    // Sol liste
    private final DefaultListModel<Hayvan> listeModel = new DefaultListModel<>();
    private final JList<Hayvan> liste = new JList<>(listeModel);
    private final JTextField txtAra = new JTextField();
    private final JComboBox<Object> cmbTurFiltre = new JComboBox<>();

    // Profil formu
    private final HayvanResmi resim = new HayvanResmi(150);
    private final JLabel lblBaslik = new JLabel("Yeni hasta");
    private final JLabel lblAlt = new JLabel(" ");
    private final JTextField txtAd = new JTextField();
    private final JComboBox<Sahip> cmbSahip = new JComboBox<>();
    private final JComboBox<Tur> cmbTur = new JComboBox<>();
    private final JComboBox<Irk> cmbIrk = new JComboBox<>();
    private final JComboBox<Cinsiyet> cmbCinsiyet = new JComboBox<>(Cinsiyet.values());
    private final JTextField txtDogum = new JTextField();
    private final JTextField txtKilo = new JTextField();
    private final JTextField txtRenk = new JTextField();
    private final JTextField txtCip = new JTextField();
    private final JComboBox<SaglikDurumu> cmbSaglik = new JComboBox<>(SaglikDurumu.values());
    private final JCheckBox chkKisir = new JCheckBox("Kısırlaştırıldı");
    private final JTextArea txtNot = new JTextArea(2, 20);

    // Geçmiş
    private final DefaultTableModel muayeneModel = UiYardimci.model("ID", "Tarih", "Saat", "Veteriner",
            "Şikayet", "Teşhis", "Tedavi", "Ateş", "Kilo", "Ücret", "Durum");
    private final JTable muayeneTablo = UiYardimci.tablo(muayeneModel);
    private final DefaultTableModel asiModel = UiYardimci.model("ID", "Aşı", "Uygulama", "Sonraki", "Durum", "Not");
    private final JTable asiTablo = UiYardimci.tablo(asiModel);
    private final CizgiGrafik kiloGrafigi = new CizgiGrafik("Kilo takibi", "kg");
    // Güvenlik: bu hastanın kaydını kimler açtı? (sadece yönetici görür)
    private final DefaultTableModel erisimModel = UiYardimci.model("Zaman", "Kullanıcı", "Rol", "İşlem", "Açıklama");
    private final JTable erisimTablo = UiYardimci.tablo(erisimModel);
    private int sonGoruntulenen;      // aynı hastayı listeyi yeniledikçe tekrar tekrar günlüğe yazmamak için

    private static final DateTimeFormatter TR_TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public HayvanPanel(Rol rol) {
        super("Hastalarımız", "Her patinin kimlik kartı, fotoğrafı ve sağlık geçmişi");
        this.rol = rol;

        icerik.add(solListe(), BorderLayout.WEST);
        JPanel sag = new JPanel(new BorderLayout(0, 16));
        sag.setOpaque(false);
        sag.add(profilKarti(), BorderLayout.NORTH);
        sag.add(gecmisKarti(), BorderLayout.CENTER);
        icerik.add(sag, BorderLayout.CENTER);

        comboDoldur();
        temizle();
    }

    // ------------------------------------------------------------ arayüz kurulumu

    private JComponent solListe() {
        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 10));
        kart.setPreferredSize(new Dimension(320, 0));

        txtAra.setToolTipText("Ad, sahip, ırk veya çip no");
        txtAra.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { listeyiYenile(); }
            public void removeUpdate(DocumentEvent e) { listeyiYenile(); }
            public void changedUpdate(DocumentEvent e) { listeyiYenile(); }
        });
        cmbTurFiltre.addActionListener(e -> listeyiYenile());

        JPanel ust = new JPanel(new GridLayout(3, 1, 0, 6));
        ust.setOpaque(false);
        ust.add(UiYardimci.altBaslik("Hasta listesi"));
        ust.add(txtAra);
        ust.add(cmbTurFiltre);

        liste.setCellRenderer(new Hucreler.HayvanHucresi());
        liste.setFixedCellWidth(100);   // liste görünüm genişliğine uysun, yatay kaydırma çıkmasın
        liste.setFixedCellHeight(62);
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && liste.getSelectedValue() != null) sec(liste.getSelectedValue());
        });

        YumusakButon btnYeni = new YumusakButon("+ Yeni hasta kaydı", Tema.SEFTALI);
        btnYeni.addActionListener(e -> temizle());
        btnYeni.setVisible(rol.sahipYonetebilir());   // yeni hasta kaydını resepsiyon açar

        kart.add(ust, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(liste, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        kart.add(sp, BorderLayout.CENTER);
        kart.add(btnYeni, BorderLayout.SOUTH);
        return kart;
    }

    private JComponent profilKarti() {
        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(20, 0));

        // Sol: fotoğraf
        YumusakButon btnFoto = YumusakButon.ikincil("Fotoğraf seç");
        YumusakButon btnFotoSil = YumusakButon.ikincil("Kaldır");
        btnFoto.addActionListener(e -> fotografSec());
        btnFotoSil.addActionListener(e -> {
            fotoYolu = null;
            onizlemeGuncelle();
        });
        JPanel fotoButon = new JPanel(new GridLayout(1, 2, 6, 0));
        fotoButon.setOpaque(false);
        fotoButon.add(btnFoto);
        fotoButon.add(btnFotoSil);
        JPanel fotoKolon = new JPanel(new BorderLayout(0, 10));
        fotoKolon.setOpaque(false);
        fotoKolon.add(resim, BorderLayout.CENTER);
        fotoKolon.add(fotoButon, BorderLayout.SOUTH);

        // Başlık
        lblBaslik.setFont(Tema.BASLIK);
        lblBaslik.setForeground(Tema.METIN);
        lblAlt.setForeground(Tema.SOLUK);
        JPanel basliklar = new JPanel(new GridLayout(2, 1));
        basliklar.setOpaque(false);
        basliklar.add(lblBaslik);
        basliklar.add(lblAlt);

        // Form: iki sütun
        txtDogum.setToolTipText("YYYY-AA-GG (ör. 2023-04-15)");
        chkKisir.setOpaque(false);
        JPanel formlar = new JPanel(new GridLayout(1, 2, 18, 0));
        formlar.setOpaque(false);
        formlar.add(UiYardimci.form(new String[]{"Adı", "Sahibi", "Türü", "Irkı", "Cinsiyet"},
                new JComponent[]{txtAd, cmbSahip, cmbTur, cmbIrk, cmbCinsiyet}));
        formlar.add(UiYardimci.form(new String[]{"Doğum tarihi", "Kilo (kg)", "Renk / desen", "Mikroçip no", "Sağlık"},
                new JComponent[]{txtDogum, txtKilo, txtRenk, txtCip, cmbSaglik}));

        txtNot.setLineWrap(true);
        txtNot.setWrapStyleWord(true);
        txtNot.setBorder(BorderFactory.createLineBorder(Tema.CIZGI));

        YumusakButon btnKaydet = new YumusakButon("Kaydet", Tema.NANE_KOYU);
        YumusakButon btnSil = new YumusakButon("Sil", Tema.KIRMIZI);
        btnKaydet.addActionListener(e -> kaydet());
        btnSil.addActionListener(e -> sil());
        btnSil.setVisible(rol.silebilir());

        JPanel altSatir = new JPanel(new BorderLayout(10, 0));
        altSatir.setOpaque(false);
        JPanel notPaneli = new JPanel(new BorderLayout(6, 0));
        notPaneli.setOpaque(false);
        JLabel lNot = new JLabel("Notlar");
        lNot.setForeground(Tema.SOLUK);
        lNot.setFont(Tema.KALIN.deriveFont(12f));
        notPaneli.add(lNot, BorderLayout.WEST);
        notPaneli.add(new JScrollPane(txtNot), BorderLayout.CENTER);
        JPanel btnlar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnlar.setOpaque(false);
        btnlar.add(chkKisir);
        btnlar.add(btnSil);
        btnlar.add(btnKaydet);
        altSatir.add(notPaneli, BorderLayout.CENTER);
        altSatir.add(btnlar, BorderLayout.EAST);

        JPanel orta = new JPanel(new BorderLayout(0, 10));
        orta.setOpaque(false);
        orta.add(basliklar, BorderLayout.NORTH);
        orta.add(formlar, BorderLayout.CENTER);
        orta.add(altSatir, BorderLayout.SOUTH);

        kart.add(fotoKolon, BorderLayout.WEST);
        kart.add(orta, BorderLayout.CENTER);

        // Tür değişince ırklar süzülür; ırk değişince önizleme rengi değişir
        cmbTur.addActionListener(e -> {
            if (!dolduruluyor) irklariYukle(null);
        });
        cmbIrk.addActionListener(e -> {
            if (!dolduruluyor) onizlemeGuncelle();
        });
        return kart;
    }

    private JComponent gecmisKarti() {
        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 8));
        JTabbedPane sekmeler = new JTabbedPane();
        sekmeler.setFont(Tema.KALIN);

        UiYardimci.idGizle(muayeneTablo);
        UiYardimci.genislikler(muayeneTablo, 0, 85, 45, 90, 110, 120, 130, 60, 60, 70, 100);
        muayeneTablo.getColumnModel().getColumn(10).setCellRenderer(new Hucreler.RozetHucre());
        Hucreler.GizliHucre gizli = new Hucreler.GizliHucre();
        for (int c : new int[]{5, 6, 7}) muayeneTablo.getColumnModel().getColumn(c).setCellRenderer(gizli);
        UiYardimci.idGizle(asiTablo);

        sekmeler.addTab("Muayene geçmişi", UiYardimci.kaydir(muayeneTablo));
        sekmeler.addTab("Aşı kartı", UiYardimci.kaydir(asiTablo));
        JPanel grafikKap = new JPanel(new BorderLayout());
        grafikKap.setBackground(Tema.KART);
        grafikKap.setBorder(Tema.bosluk(10));
        grafikKap.add(kiloGrafigi);
        sekmeler.addTab("Kilo takibi", grafikKap);
        if (rol.guvenlikGorebilir()) {
            erisimTablo.getColumnModel().getColumn(3).setCellRenderer(new Hucreler.RozetHucre());
            UiYardimci.genislikler(erisimTablo, 140, 150, 100, 110, 260);
            sekmeler.addTab("Kimler baktı?", UiYardimci.kaydir(erisimTablo));
        }
        kart.add(sekmeler);
        return kart;
    }

    // ------------------------------------------------------------ veri işlemleri

    private void comboDoldur() {
        dolduruluyor = true;
        try {
            Object seciliSahip = cmbSahip.getSelectedItem();
            cmbSahip.removeAllItems();
            for (Sahip s : sahipDao.tumu()) cmbSahip.addItem(s);
            if (seciliSahip != null) cmbSahip.setSelectedItem(seciliSahip);

            if (cmbTur.getItemCount() == 0) {
                cmbTurFiltre.addItem("Tüm türler");
                for (Tur t : turIrkDao.turler()) {
                    cmbTur.addItem(t);
                    cmbTurFiltre.addItem(t);
                }
                irklariYukle(null);
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        } finally {
            dolduruluyor = false;
        }
    }

    private void irklariYukle(Integer seciliIrkId) {
        boolean onceki = dolduruluyor;
        dolduruluyor = true;
        cmbIrk.removeAllItems();
        Tur t = (Tur) cmbTur.getSelectedItem();
        if (t != null) {
            try {
                for (Irk i : turIrkDao.irklar(t.getId())) {
                    cmbIrk.addItem(i);
                    if (seciliIrkId != null && i.getId() == seciliIrkId) cmbIrk.setSelectedItem(i);
                }
            } catch (SQLException e) {
                UiYardimci.sqlHatasi(this, e);
            }
        }
        dolduruluyor = onceki;
        onizlemeGuncelle();
    }

    private void onizlemeGuncelle() {
        Tur t = (Tur) cmbTur.getSelectedItem();
        Irk i = (Irk) cmbIrk.getSelectedItem();
        resim.goster(fotoYolu, t == null ? null : t.getIkonKodu(), i == null ? null : i.getRenk());
    }

    @Override
    public void yenile() {
        comboDoldur();
        listeyiYenile();
    }

    private void listeyiYenile() {
        try {
            Object f = cmbTurFiltre.getSelectedItem();
            int turId = f instanceof Tur ? ((Tur) f).getId() : 0;
            Hayvan onceki = liste.getSelectedValue();
            listeModel.clear();
            for (Hayvan h : dao.ara(txtAra.getText().trim(), turId)) listeModel.addElement(h);
            if (onceki != null) liste.setSelectedValue(onceki, true);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sec(Hayvan h) {
        secili = h;
        fotoYolu = h.getFotoYolu();
        dolduruluyor = true;
        lblBaslik.setText(h.getAd());
        lblAlt.setText(h.getTurAdi() + " · " + h.getIrkAdi() + " · " + h.getYasMetni()
                + (h.isKisir() ? " · kısır" : "") + "   |   Sahibi: " + h.getSahipAdi() + " (" + h.getSahipTelefon() + ")");
        txtAd.setText(h.getAd());
        for (int i = 0; i < cmbSahip.getItemCount(); i++) {
            if (cmbSahip.getItemAt(i).getId() == h.getSahipId()) cmbSahip.setSelectedIndex(i);
        }
        for (int i = 0; i < cmbTur.getItemCount(); i++) {
            if (cmbTur.getItemAt(i).getIkonKodu().equals(h.getTurIkon())) cmbTur.setSelectedIndex(i);
        }
        irklariYukle(h.getIrkId());
        cmbCinsiyet.setSelectedItem(h.getCinsiyet());
        txtDogum.setText(h.getDogumTarihi() == null ? "" : h.getDogumTarihi().toString());
        txtKilo.setText(String.valueOf(h.getKilo()).replace('.', ','));
        txtRenk.setText(h.getRenk());
        txtCip.setText(h.getCipNo());
        cmbSaglik.setSelectedItem(h.getSaglik());
        chkKisir.setSelected(h.isKisir());
        txtNot.setText(h.getNotlar());
        dolduruluyor = false;
        onizlemeGuncelle();
        if (sonGoruntulenen != h.getId()) {   // DENETİM İZİ: hasta kartı açıldı
            sonGoruntulenen = h.getId();
            ErisimDao.kaydet(ErisimIslemi.GORUNTULEME, KayitTuru.HASTA, h.getId(), h.getAd() + " (" + h.getSahipAdi() + ")");
        }
        gecmisiYukle();
    }

    /** Hasta geçmişi: muayeneler, aşılar, kilo grafiği */
    private void gecmisiYukle() {
        muayeneModel.setRowCount(0);
        asiModel.setRowCount(0);
        kiloGrafigi.setVeri(new LinkedHashMap<>());
        if (secili == null) return;
        try {
            List<Muayene> gecmis = muayeneDao.hayvaninGecmisi(secili.getId());
            boolean tibbi = rol.tibbiKayitGorebilir();   // sekreter teşhis/tedavi/ateşi göremez
            for (Muayene m : gecmis) {
                muayeneModel.addRow(new Object[]{m.getId(), m.getTarih().format(TR_TARIH), m.getSaat(),
                        m.getVeterinerAdi(), bos(m.getSikayet()),
                        tibbi ? bos(m.getTeshis()) : gizle(m.getTeshis()),
                        tibbi ? bos(m.getTedavi()) : gizle(m.getTedavi()),
                        m.getAtes() == null ? "" : tibbi ? m.getAtes() + " °C" : Hucreler.GIZLI,
                        m.getKilo() == null ? "" : m.getKilo() + " kg",
                        m.getUcret() > 0 ? UiYardimci.para(m.getUcret()) : "", m.getDurum()});
            }
            for (Asi a : asiDao.hayvaninAsilari(secili.getId())) {
                Long k = a.getKalanGun();
                String durum = k == null ? "-" : k < 0 ? (-k) + " gün gecikti" : k + " gün kaldı";
                asiModel.addRow(new Object[]{a.getId(), a.getAsiAdi(), a.getUygulamaTarihi().format(TR_TARIH),
                        a.getSonrakiTarih() == null ? "-" : a.getSonrakiTarih().format(TR_TARIH), durum, bos(a.getNotlar())});
            }
            // Kilo grafiği: eskiden yeniye (Collections.reverse) tamamlanmış muayenelerin kiloları
            List<Muayene> kronolojik = new ArrayList<>(gecmis);
            Collections.reverse(kronolojik);
            Map<String, Double> kilolar = new LinkedHashMap<>();
            DateTimeFormatter kisa = DateTimeFormatter.ofPattern("dd.MM.yy");
            for (Muayene m : kronolojik) {
                if (m.getDurum() == MuayeneDurum.TAMAMLANDI && m.getKilo() != null) {
                    kilolar.put(m.getTarih().format(kisa), m.getKilo());
                }
            }
            if (!kilolar.isEmpty()) kilolar.put("Şimdi", secili.getKilo());
            kiloGrafigi.setVeri(kilolar);
            if (rol.guvenlikGorebilir()) {
                erisimModel.setRowCount(0);
                for (ErisimKaydi k : new ErisimDao().kaydinGecmisi(KayitTuru.HASTA, secili.getId(), 50)) {
                    erisimModel.addRow(new Object[]{k.zaman(), k.kullanici(), k.rol() == null ? "" : Rol.valueOf(k.rol()).toString(),
                            k.islem(), k.aciklama() == null ? "" : k.aciklama()});
                }
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private static String bos(String s) {
        return s == null ? "" : s;
    }

    /** Boş değilse "Hekime özel" yazar: kaydın var olduğu görünür ama içeriği gizlenir */
    private static String gizle(String s) {
        return s == null || s.isBlank() ? "" : Hucreler.GIZLI;
    }

    private void fotografSec() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Resimler (jpg, png)", "jpg", "jpeg", "png"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            fotoYolu = FotoUtil.kopyala(fc.getSelectedFile(), "hayvan");
            onizlemeGuncelle();
        } catch (IOException e) {
            UiYardimci.hata(this, "Fotoğraf kopyalanamadı: " + e.getMessage());
        }
    }

    private void kaydet() {
        try {
            Hayvan h = secili == null ? new Hayvan() : secili;
            h.setAd(Dogrulayici.zorunlu("Hayvanın adı", txtAd.getText()));
            Sahip s = (Sahip) cmbSahip.getSelectedItem();
            Irk irk = (Irk) cmbIrk.getSelectedItem();
            if (s == null) throw new GecersizVeriException("Sahip", "Önce 'Hayvan Sahipleri' ekranından sahip ekleyin.");
            if (irk == null) throw new GecersizVeriException("Irk", "Irk seçiniz.");
            h.setSahipId(s.getId());
            h.setIrkId(irk.getId());
            h.setCinsiyet((Cinsiyet) cmbCinsiyet.getSelectedItem());
            if (txtDogum.getText().trim().isEmpty()) {
                h.setDogumTarihi(null);
            } else {
                LocalDate d = Dogrulayici.tarih("Doğum tarihi", txtDogum.getText());
                if (d.isAfter(LocalDate.now())) throw new GecersizVeriException("Doğum tarihi", "Doğum tarihi gelecekte olamaz.");
                h.setDogumTarihi(d);
            }
            Double kilo = Dogrulayici.ondalik("Kilo", txtKilo.getText(), 0.005, 150);
            if (kilo == null) throw new GecersizVeriException("Kilo", "Kilo giriniz (ör. 4,5).");
            h.setKilo(kilo);
            h.setRenk(txtRenk.getText().trim());
            h.setCipNo(Dogrulayici.cipNo(txtCip.getText()));
            h.setSaglik((SaglikDurumu) cmbSaglik.getSelectedItem());
            h.setKisir(chkKisir.isSelected());
            h.setFotoYolu(fotoYolu);
            h.setNotlar(txtNot.getText().trim());

            boolean yeni = secili == null;
            if (yeni) dao.ekle(h);
            else dao.guncelle(h);
            com.vetklinik.dao.GunlukDao.yaz((yeni ? "Yeni hasta kaydı: " : "Hasta kartı güncellendi: ") + h.getAd());
            ErisimDao.kaydet(ErisimIslemi.DUZENLEME, KayitTuru.HASTA, h.getId(), h.getAd() + (yeni ? " · yeni kayıt" : " · bilgiler güncellendi"));
            UiYardimci.bilgi(this, h.getAd() + (yeni ? " kliniğimize kaydedildi!" : " güncellendi."));
            listeyiYenile();
            dao.bul(h.getId()).ifPresent(guncel -> liste.setSelectedValue(guncel, true));
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sil() {
        if (secili == null) {
            UiYardimci.hata(this, "Önce listeden bir hasta seçin.");
            return;
        }
        if (!UiYardimci.onay(this, secili.getAd() + " ve tüm muayene/aşı kayıtları silinsin mi?")) return;
        try {
            dao.sil(secili.getId());
            com.vetklinik.dao.GunlukDao.yaz("Hasta kaydını sildi: " + secili.getAd());
            ErisimDao.kaydet(ErisimIslemi.SILME, KayitTuru.HASTA, secili.getId(), secili.getAd() + " ve tüm geçmişi silindi");
            temizle();
            listeyiYenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void temizle() {
        secili = null;
        sonGoruntulenen = 0;
        fotoYolu = null;
        liste.clearSelection();
        lblBaslik.setText("Yeni hasta");
        lblAlt.setText("Bilgileri doldurup Kaydet'e basın. Fotoğraf eklemek isteğe bağlı.");
        for (JTextField t : new JTextField[]{txtAd, txtDogum, txtKilo, txtRenk, txtCip}) t.setText("");
        txtNot.setText("");
        chkKisir.setSelected(false);
        cmbSaglik.setSelectedItem(SaglikDurumu.SAGLIKLI);
        onizlemeGuncelle();
        gecmisiYukle();
    }
}
