package com.vetklinik.ui;

import com.vetklinik.dao.ErisimDao;
import com.vetklinik.model.Enumlar.ErisimIslemi;
import com.vetklinik.model.Enumlar.KayitTuru;
import com.vetklinik.model.Raporlanabilir;

import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.SahipDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Sahip;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.CsvAktarici;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Hayvan sahipleri: ekle / güncelle / sil / ara + sahibin hayvanları şeridi */
public class SahipPanel extends Sayfa {

    private final SahipDao dao = new SahipDao();
    private final HayvanDao hayvanDao = new HayvanDao();
    private final Rol rol;
    private List<Sahip> sahipler = new ArrayList<>();
    private Sahip secili;

    private final JTextField txtTc = new JTextField();
    private final JTextField txtAd = new JTextField();
    private final JTextField txtSoyad = new JTextField();
    private final JTextField txtTelefon = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextArea txtAdres = new JTextArea(3, 10);
    private final JTextField txtAra = new JTextField(18);
    private final JLabel formBaslik = UiYardimci.altBaslik("Yeni sahip");
    private final JCheckBox chkKvkk = new JCheckBox("<html>KVKK aydınlatma metni okundu,<br>açık rıza alındı</html>");
    private int sonGoruntulenen;   // aynı kaydı tekrar tekrar günlüğe yazmamak için

    private final DefaultTableModel model = UiYardimci.model("ID", "Ad Soyad", "TC Kimlik No", "Telefon", "E-posta", "Hayvan", "KVKK");
    private final JTable tablo = UiYardimci.tablo(model);
    private final JPanel hayvanSeridi = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));

    public SahipPanel(Rol rol) {
        super("Hayvan Sahipleri", "Patili dostlarımızın aileleri");
        this.rol = rol;

        txtAdres.setLineWrap(true);
        txtAdres.setWrapStyleWord(true);
        txtAdres.setBorder(BorderFactory.createLineBorder(Tema.CIZGI));

        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout(0, 12));
        formKart.setPreferredSize(new Dimension(330, 0));
        formKart.add(formBaslik, BorderLayout.NORTH);
        formKart.add(UiYardimci.form(
                new String[]{"TC Kimlik No", "Ad", "Soyad", "Telefon", "E-posta", "Adres", "KVKK"},
                new JComponent[]{txtTc, txtAd, txtSoyad, txtTelefon, txtEmail, new JScrollPane(txtAdres), chkKvkk}),
                BorderLayout.CENTER);

        YumusakButon btnKaydet = new YumusakButon("Kaydet", Tema.NANE_KOYU);
        YumusakButon btnYeni = YumusakButon.ikincil("Yeni");
        YumusakButon btnSil = new YumusakButon("Sil", Tema.KIRMIZI);
        btnKaydet.addActionListener(e -> kaydet());
        btnYeni.addActionListener(e -> temizle());
        btnSil.addActionListener(e -> sil());
        btnSil.setVisible(rol.silebilir());
        JPanel butonlar = new JPanel(new GridLayout(1, 3, 8, 0));
        butonlar.setOpaque(false);
        butonlar.add(btnYeni);
        butonlar.add(btnSil);
        butonlar.add(btnKaydet);
        formKart.add(butonlar, BorderLayout.SOUTH);

        // Arama + CSV
        txtAra.putClientProperty("JTextField.placeholderText", "Ara...");
        txtAra.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { yenile(); }
            public void removeUpdate(DocumentEvent e) { yenile(); }
            public void changedUpdate(DocumentEvent e) { yenile(); }
        });
        ustEkle(new JLabel("Ara (ad, TC, telefon):"));
        ustEkle(txtAra);
        YumusakButon btnCsv = YumusakButon.ikincil("CSV'ye aktar");
        btnCsv.addActionListener(e -> csv());
        ustEkle(btnCsv);

        chkKvkk.setOpaque(false);
        chkKvkk.setFont(Tema.KUCUK);
        UiYardimci.idGizle(tablo);
        // KVKK sütunu: onaylı yeşil, eksik turuncu (LAMBDA değil, anonim sınıf: setValue ezilir)
        tablo.getColumnModel().getColumn(6).setCellRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override protected void setValue(Object v) {
                setText(String.valueOf(v));
                setHorizontalAlignment(CENTER);
                setFont(Tema.KALIN.deriveFont(12f));
                setForeground("Onaylı".equals(v) ? Tema.NANE_KOYU : Tema.TURUNCU);
            }
        });
        javax.swing.table.DefaultTableCellRenderer orta = new javax.swing.table.DefaultTableCellRenderer();
        orta.setHorizontalAlignment(SwingConstants.CENTER);
        tablo.getColumnModel().getColumn(5).setCellRenderer(orta);
        tablo.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) sec();
        });

        hayvanSeridi.setOpaque(false);
        YuvarlakPanel seritKart = new YuvarlakPanel(new BorderLayout(0, 6));
        seritKart.add(UiYardimci.altBaslik("Seçili sahibin hayvanları"), BorderLayout.NORTH);
        seritKart.add(hayvanSeridi, BorderLayout.CENTER);
        seritKart.setPreferredSize(new Dimension(0, 150));

        YuvarlakPanel tabloKart = new YuvarlakPanel(new BorderLayout());
        tabloKart.add(UiYardimci.kaydir(tablo));

        JPanel sag = new JPanel(new BorderLayout(0, 16));
        sag.setOpaque(false);
        sag.add(tabloKart, BorderLayout.CENTER);
        sag.add(seritKart, BorderLayout.SOUTH);

        icerik.add(formKart, BorderLayout.WEST);
        icerik.add(sag, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            sahipler = dao.ara(txtAra.getText().trim());
            model.setRowCount(0);
            for (Sahip s : sahipler) {
                // GÜVENLİK: listede TC maskeli ("451******22"); tamamı sadece kayıt seçilince formda görünür
                model.addRow(new Object[]{s.getId(), s.getAdSoyad(), Dogrulayici.tcMaskele(s.getTcNo()), s.getTelefon(),
                        s.getEmail() == null ? "" : s.getEmail(), s.getHayvanSayisi(), s.kvkkOnayliMi() ? "Onaylı" : "Eksik"});
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sec() {
        int id = UiYardimci.seciliId(tablo);
        secili = sahipler.stream().filter(s -> s.getId() == id).findFirst().orElse(null);
        if (secili == null) return;
        formBaslik.setText("Düzenle: " + secili.getAdSoyad());
        txtTc.setText(secili.getTcNo());
        txtAd.setText(secili.getAd());
        txtSoyad.setText(secili.getSoyad());
        txtTelefon.setText(secili.getTelefon());
        txtEmail.setText(secili.getEmail());
        txtAdres.setText(secili.getAdres());
        chkKvkk.setSelected(secili.kvkkOnayliMi());
        chkKvkk.setEnabled(!secili.kvkkOnayliMi());   // verilmiş onay buradan geri alınmaz
        if (sonGoruntulenen != secili.getId()) {      // DENETİM İZİ: tam TC ve adres görüntülendi
            sonGoruntulenen = secili.getId();
            ErisimDao.kaydet(ErisimIslemi.GORUNTULEME, KayitTuru.SAHIP, secili.getId(), secili.getAdSoyad());
        }
        hayvanSeridiniDoldur();
    }

    private void hayvanSeridiniDoldur() {
        hayvanSeridi.removeAll();
        try {
            List<Hayvan> liste = hayvanDao.sahibinHayvanlari(secili.getId());
            if (liste.isEmpty()) hayvanSeridi.add(new JLabel("Henüz kayıtlı hayvanı yok."));
            for (Hayvan h : liste) {
                JLabel l = new JLabel("<html><center><b>" + h.getAd() + "</b><br><small>" + h.getIrkAdi()
                        + "</small></center></html>",
                        IkonFabrikasi.ikon(h.getTurIkon(), h.getIrkRenk(), 58), SwingConstants.CENTER);
                l.setVerticalTextPosition(SwingConstants.BOTTOM);
                l.setHorizontalTextPosition(SwingConstants.CENTER);
                hayvanSeridi.add(l);
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        hayvanSeridi.revalidate();
        hayvanSeridi.repaint();
    }

    private void kaydet() {
        try {
            Sahip s = new Sahip(secili == null ? 0 : secili.getId(),
                    Dogrulayici.tcNo(txtTc.getText()),
                    Dogrulayici.zorunlu("Ad", txtAd.getText()),
                    Dogrulayici.zorunlu("Soyad", txtSoyad.getText()),
                    Dogrulayici.telefon(txtTelefon.getText()),
                    Dogrulayici.email(txtEmail.getText()),
                    txtAdres.getText().trim());
            if (!chkKvkk.isSelected()) {
                throw new GecersizVeriException("KVKK", "Kişisel veriler kaydedilmeden önce sahibe KVKK aydınlatma metni okunmalı\n"
                        + "ve onayı alınmalıdır. Onay alındıysa KVKK kutusunu işaretleyin.");
            }
            if (secili == null) {
                s.setKvkkOnay(java.time.LocalDateTime.now().withNano(0).toString().replace('T', ' '));
                dao.ekle(s);
            } else {
                dao.guncelle(s);
                dao.kvkkOnayla(s.getId());
            }
            ErisimDao.kaydet(ErisimIslemi.DUZENLEME, KayitTuru.SAHIP, s.getId(), s.getAdSoyad() + (secili == null ? " · yeni kayıt" : ""));
            com.vetklinik.dao.GunlukDao.yaz((secili == null ? "Yeni hayvan sahibi kaydı: " : "Sahip bilgisi güncellendi: ")
                    + s.getAdSoyad());
            UiYardimci.bilgi(this, s.getAdSoyad() + " kaydedildi.");
            temizle();
            yenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sil() {
        if (secili == null) {
            UiYardimci.hata(this, "Önce listeden bir sahip seçin.");
            return;
        }
        if (!UiYardimci.onay(this, secili.getAdSoyad() + " silinsin mi?\nKayıtlı " + secili.getHayvanSayisi()
                + " hayvanı ve tüm geçmişleri de silinecek.")) return;
        try {
            dao.sil(secili.getId());
            com.vetklinik.dao.GunlukDao.yaz("Hayvan sahibini sildi: " + secili.getAdSoyad());
            ErisimDao.kaydet(ErisimIslemi.SILME, KayitTuru.SAHIP, secili.getId(), secili.getAdSoyad() + " ve hayvanları");
            temizle();
            yenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void temizle() {
        secili = null;
        tablo.clearSelection();
        formBaslik.setText("Yeni sahip");
        sonGoruntulenen = 0;
        chkKvkk.setSelected(false);
        chkKvkk.setEnabled(true);
        for (JTextField t : new JTextField[]{txtTc, txtAd, txtSoyad, txtTelefon, txtEmail}) t.setText("");
        txtAdres.setText("");
        hayvanSeridi.removeAll();
        hayvanSeridi.repaint();
    }

    private void csv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("sahipler.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            int n;
            if (rol.guvenlikGorebilir()) {
                n = CsvAktarici.aktar(sahipler, fc.getSelectedFile());
            } else {   // yönetici dışındakiler TC'yi maskeli aktarır (ANONİM SINIF ile sarma)
                List<Raporlanabilir> maskeli = new ArrayList<>();
                for (Sahip s : sahipler) {
                    maskeli.add(new Raporlanabilir() {
                        @Override public String[] csvBasliklari() { return s.csvBasliklari(); }
                        @Override public String[] csvDegerleri() {
                            String[] d = s.csvDegerleri().clone();
                            d[1] = Dogrulayici.tcMaskele(d[1]);   // 2. sütun TC
                            return d;
                        }
                    });
                }
                n = CsvAktarici.aktar(maskeli, fc.getSelectedFile());
            }
            ErisimDao.kaydet(ErisimIslemi.DISA_AKTARMA, KayitTuru.SAHIP, 0, fc.getSelectedFile().getName() + " (" + n + " kayıt)");
            UiYardimci.bilgi(this, n + " kayıt aktarıldı." + (rol.guvenlikGorebilir() ? "" : "\nTC Kimlik numaraları maskelendi."));
        } catch (IOException e) {
            UiYardimci.hata(this, "Dosya yazılamadı: " + e.getMessage());
        }
    }
}
