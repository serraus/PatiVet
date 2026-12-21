package com.vetklinik.ui;

import com.vetklinik.dao.ErisimDao;
import com.vetklinik.model.Enumlar.ErisimIslemi;
import com.vetklinik.model.Enumlar.KayitTuru;
import com.vetklinik.model.Raporlanabilir;

import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.dao.MusaitlikDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.MuayeneDurum;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.Enumlar.RandevuKaynagi;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Kullanici;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.bilesen.SaatIzgarasi;
import com.vetklinik.ui.bilesen.TarihSeridi;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.CsvAktarici;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Randevu ve muayene ekranı. İŞ BÖLÜMÜ:
 *  - Sekreter / Yönetici: hekimin müsait saatlerinden randevu verir, iptal eder.
 *  - Veteriner: sadece KENDİ hastalarını görür, muayene sonucunu girer.
 */
public class MuayenePanel extends Sayfa {

    private final MuayeneDao dao = new MuayeneDao();
    private final HayvanDao hayvanDao = new HayvanDao();
    private final VeterinerDao veterinerDao = new VeterinerDao();
    private final MusaitlikDao musaitlikDao = new MusaitlikDao();
    private final Rol rol;
    private final Integer hekimId;     // veteriner girişinde dolu
    private List<Muayene> muayeneler = new ArrayList<>();
    private boolean yukleniyor;        // açılır listeler doldurulurken olayları yok say

    private final JComboBox<String> cmbFiltre;

    private final JComboBox<Hayvan> cmbHayvan = new JComboBox<>();
    private final JComboBox<Veteriner> cmbVeteriner = new JComboBox<>();
    private final TarihSeridi tarihSeridi = new TarihSeridi(14, 7, 56);
    private final SaatIzgarasi saatIzgarasi = new SaatIzgarasi();
    private final JTextField txtSikayet = new JTextField();
    private final JLabel lblSecim = new JLabel(" ");

    private final DefaultTableModel model = UiYardimci.model("ID", "Tarih", "Saat", "Hasta", "Sahip",
            "Veteriner", "Şikayet", "Teşhis", "Ücret", "Kaynak", "Durum", "Ödeme");
    private final JTable tablo = UiYardimci.tablo(model);

    public MuayenePanel(Kullanici kullanici) {
        super(kullanici.getRol() == Rol.VETERINER ? "Muayenelerim" : "Muayeneler",
                kullanici.getRol() == Rol.VETERINER ? "Size ait randevular ve muayene kayıtları"
                        : "Hekim müsaitliğine göre randevu verme ve muayene kayıtları");
        this.rol = kullanici.getRol();
        this.hekimId = kullanici.getVeterinerId();

        cmbFiltre = new JComboBox<>(rol == Rol.VETERINER
                ? new String[]{"Bugün", "Bekleyenler", "Tamamlananlar", "Tümü"}
                : new String[]{"Bugün", "Bekleyenler", "Online gelenler", "Tamamlananlar", "İptaller", "Tümü"});
        cmbFiltre.addActionListener(e -> tabloyuYenile());
        YumusakButon btnCsv = YumusakButon.ikincil("CSV'ye aktar");
        btnCsv.addActionListener(e -> csv());
        ustEkle(new JLabel("Göster:"));
        ustEkle(cmbFiltre);
        ustEkle(btnCsv);

        // Hayvan seçiminde ikonlu görünüm (LAMBDA ile ListCellRenderer)
        DefaultListCellRenderer varsayilan = new DefaultListCellRenderer();
        cmbHayvan.setRenderer((list, h, i, sec, odak) -> {
            JLabel l = (JLabel) varsayilan.getListCellRendererComponent(list, h, i, sec, odak);
            if (h != null) {
                l.setIcon(IkonFabrikasi.ikon(h.getTurIkon(), h.getIrkRenk(), 24));
                l.setText(h.getAd() + "  —  " + h.getSahipAdi());
            }
            return l;
        });
        DefaultListCellRenderer varsayilan2 = new DefaultListCellRenderer();
        cmbVeteriner.setRenderer((list, v, i, sec, odak) -> {
            JLabel l = (JLabel) varsayilan2.getListCellRendererComponent(list, v, i, sec, odak);
            if (v != null) {
                l.setIcon(HekimAvatari.ikon(v.getId(), v.getRenk(), 26));
                l.setText(v.getKisaAd() + "  ·  " + v.getUzmanlik());
            }
            return l;
        });

        // Hekim değişince günler, gün değişince saatler yeniden hesaplanır (olay zinciri)
        tarihSeridi.setBosSayisi(t -> {
            Veteriner v = (Veteriner) cmbVeteriner.getSelectedItem();
            try {
                return v == null ? 0 : musaitlikDao.bosSaatSayisi(v.getId(), t);
            } catch (SQLException e) {
                return 0;
            }
        });
        tarihSeridi.setDinleyici(t -> saatleriYenile());
        saatIzgarasi.setDinleyici(t -> secimYazisi());
        cmbVeteriner.addActionListener(e -> {
            if (!yukleniyor) tarihSeridi.yenile();
        });

        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout(0, 10));
        formKart.add(UiYardimci.altBaslik("Yeni randevu"), BorderLayout.NORTH);
        JPanel form = new com.vetklinik.ui.bilesen.GenislikTakipPaneli(null);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(etiketli("Hasta", cmbHayvan));
        form.add(etiketli("Hekim", cmbVeteriner));
        form.add(etiketli("Gün", tarihSeridi));
        form.add(etiketli("Saat (sadece hekimin boş saatleri seçilebilir)", saatIzgarasi));
        form.add(etiketli("Şikayet", txtSikayet));
        JScrollPane formKaydir = new JScrollPane(form, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formKaydir.setBorder(null);
        formKaydir.setOpaque(false);
        formKaydir.getViewport().setOpaque(false);
        formKaydir.getVerticalScrollBar().setUnitIncrement(16);
        formKart.add(formKaydir, BorderLayout.CENTER);
        YumusakButon btnRandevu = new YumusakButon("Randevu oluştur", Tema.NANE_KOYU);
        btnRandevu.addActionListener(e -> randevuOlustur());
        lblSecim.setForeground(Tema.NANE_KOYU);
        lblSecim.setFont(Tema.KALIN);
        JPanel formAlt = new JPanel(new BorderLayout(0, 6));
        formAlt.setOpaque(false);
        formAlt.add(lblSecim, BorderLayout.NORTH);
        formAlt.add(btnRandevu, BorderLayout.SOUTH);
        formKart.add(formAlt, BorderLayout.SOUTH);
        formKart.setPreferredSize(new Dimension(380, 0));

        UiYardimci.idGizle(tablo);
        tablo.getColumnModel().getColumn(3).setCellRenderer(new Hucreler.IkonluHucre());
        tablo.getColumnModel().getColumn(9).setCellRenderer(new Hucreler.RozetHucre());
        tablo.getColumnModel().getColumn(10).setCellRenderer(new Hucreler.RozetHucre());
        tablo.getColumnModel().getColumn(11).setCellRenderer(new Hucreler.RozetHucre());
        tablo.setRowHeight(40);
        UiYardimci.genislikler(tablo, 0, 84, 46, 116, 96, 96, 100, 110, 70, 72, 90, 100);
        // İŞ BÖLÜMÜ: resepsiyon teşhis/ücret sütunlarını görmez (çift tıklayınca kayıt açılır); hekim ücreti görmez
        if (rol.randevuVerebilir()) {
            tablo.removeColumn(tablo.getColumnModel().getColumn(8));
            tablo.removeColumn(tablo.getColumnModel().getColumn(7));
        } else {   // hekim: ücret ve ödeme durumu kasanın işi
            tablo.removeColumn(tablo.getColumnModel().getColumn(11));
            tablo.removeColumn(tablo.getColumnModel().getColumn(8));
        }
        tablo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) muayeneEt();
            }
        });

        JPanel islemler = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        islemler.setOpaque(false);
        JLabel ipucu = new JLabel(rol.muayeneEdebilir() ? "İpucu: satıra çift tıklayarak muayeneyi açabilirsiniz.   "
                : "İpucu: çift tıklayınca muayene kaydı görüntülenir.   ");
        ipucu.setForeground(Tema.SOLUK);
        islemler.add(ipucu);
        if (rol.randevuVerebilir()) {
            YumusakButon btnIptal = new YumusakButon("Randevuyu iptal et", Tema.TURUNCU);
            btnIptal.addActionListener(e -> iptalEt());
            islemler.add(btnIptal);
        }
        if (rol.silebilir()) {
            YumusakButon btnSil = new YumusakButon("Sil", Tema.KIRMIZI);
            btnSil.addActionListener(e -> sil());
            islemler.add(btnSil);
        }
        YumusakButon btnMuayene = new YumusakButon(rol.muayeneEdebilir() ? "Muayene et / sonuç gir" : "Kaydı görüntüle",
                Tema.LAVANTA);
        btnMuayene.addActionListener(e -> muayeneEt());
        islemler.add(btnMuayene);

        YuvarlakPanel tabloKart = new YuvarlakPanel(new BorderLayout(0, 12));
        tabloKart.add(UiYardimci.kaydir(tablo), BorderLayout.CENTER);
        tabloKart.add(islemler, BorderLayout.SOUTH);

        if (rol.randevuVerebilir()) icerik.add(formKart, BorderLayout.WEST);
        icerik.add(tabloKart, BorderLayout.CENTER);
    }

    /** Küçük başlık + bileşen */
    private static JComponent etiketli(String etiket, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(etiket);
        l.setForeground(Tema.SOLUK);
        l.setFont(Tema.KALIN.deriveFont(12f));
        p.add(l, BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    private void saatleriYenile() {
        Veteriner v = (Veteriner) cmbVeteriner.getSelectedItem();
        LocalDate t = tarihSeridi.getSecili();
        if (v == null || t == null) {
            saatIzgarasi.setSlotlar(List.of(), "Önce hekim seçin");
            return;
        }
        try {
            String neden = musaitlikDao.uygunsuzlukNedeni(v.getId(), t);
            saatIzgarasi.setSlotlar(musaitlikDao.slotlar(v.getId(), t),
                    neden == null ? "" : neden.replace("Hekim", "Dr. " + v.getAd()));
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        secimYazisi();
    }

    private void secimYazisi() {
        LocalTime s = saatIzgarasi.getSecili();
        LocalDate t = tarihSeridi.getSecili();
        lblSecim.setText(s == null || t == null ? " " : "Seçilen: " + t.format(java.time.format.DateTimeFormatter
                .ofPattern("d MMMM EEEE", java.util.Locale.forLanguageTag("tr"))) + ", " + s);
    }

    @Override
    public void yenile() {
        yukleniyor = true;
        try {
            Object h = cmbHayvan.getSelectedItem();
            cmbHayvan.removeAllItems();
            for (Hayvan x : hayvanDao.tumu()) cmbHayvan.addItem(x);
            if (h != null) cmbHayvan.setSelectedItem(h);
            Object v = cmbVeteriner.getSelectedItem();
            cmbVeteriner.removeAllItems();
            for (Veteriner x : veterinerDao.tumu()) cmbVeteriner.addItem(x);
            if (v != null) cmbVeteriner.setSelectedItem(v);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        } finally {
            yukleniyor = false;
        }
        if (rol.randevuVerebilir()) tarihSeridi.yenile();
        tabloyuYenile();
    }

    private void tabloyuYenile() {
        try {
            String f = String.valueOf(cmbFiltre.getSelectedItem());
            List<Muayene> l = switch (f) {      // switch İFADESİ (Java 14+)
                case "Bugün" -> dao.listele(LocalDate.now());
                case "Bekleyenler" -> dao.listele(MuayeneDurum.BEKLIYOR);
                case "Tamamlananlar" -> dao.listele(MuayeneDurum.TAMAMLANDI);
                case "İptaller" -> dao.listele(MuayeneDurum.IPTAL);
                case "Online gelenler" -> dao.onlineBekleyenler();
                default -> dao.tumu();
            };
            // Hekim sadece kendi hastalarını görür (STREAM filtresi)
            muayeneler = hekimId == null ? l : l.stream().filter(m -> m.getVeterinerId() == hekimId).toList();
            model.setRowCount(0);
            for (Muayene m : muayeneler) {
                model.addRow(new Object[]{m.getId(), m.getTarih(), m.getSaat(),
                        new Hucreler.IkonluMetin(m.getHayvanAdi(), m.getTurIkon(), m.getIrkRenk()),
                        m.getSahipAdi(), m.getVeterinerAdi(), nz(m.getSikayet()), nz(m.getTeshis()),
                        m.getUcret() > 0 ? UiYardimci.para(m.getUcret()) : "", m.getKaynak(), m.getDurum(),
                        m.getDurum() == MuayeneDurum.IPTAL ? null : m.getOdemeDurumu()});
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private void randevuOlustur() {
        try {
            Hayvan h = (Hayvan) cmbHayvan.getSelectedItem();
            Veteriner v = (Veteriner) cmbVeteriner.getSelectedItem();
            if (h == null) throw new GecersizVeriException("Hasta", "Önce hasta kaydı oluşturun.");
            if (v == null) throw new GecersizVeriException("Veteriner", "Hekim seçiniz.");
            LocalDate tarih = tarihSeridi.getSecili();
            LocalTime saat = saatIzgarasi.getSecili();
            if (tarih == null || saat == null) {
                throw new GecersizVeriException("Saat", "Lütfen hekimin boş saatlerinden birini seçin.");
            }
            if (!musaitlikDao.uygunMu(v.getId(), tarih, saat)) {   // bu arada online biri almış olabilir
                saatleriYenile();
                throw new GecersizVeriException("Saat", "Bu saat az önce doldu, lütfen başka bir saat seçin.");
            }
            dao.iptalKaydiniTemizle(v.getId(), tarih, saat);
            Muayene m = new Muayene(h.getId(), v.getId(), tarih, saat, txtSikayet.getText().trim());
            m.setKaynak(RandevuKaynagi.KLINIK);
            m.setUcret(v.getMuayeneUcreti());   // muayene ücreti; hekim sonuçta tedaviyle birlikte günceller
            dao.ekle(m);
            GunlukDao.yaz(h.getAd() + " için randevu verdi → " + v.getKisaAd() + " " + tarih + " " + saat);
            UiYardimci.bilgi(this, h.getAd() + " için randevu oluşturuldu:\n" + v.getKisaAd() + ", " + tarih + " " + saat);
            txtSikayet.setText("");
            saatIzgarasi.temizle();
            tarihSeridi.yenile();
            tabloyuYenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private Optional<Muayene> secili() {
        int id = UiYardimci.seciliId(tablo);
        if (id < 0) {
            UiYardimci.hata(this, "Önce tablodan bir kayıt seçin.");
            return Optional.empty();
        }
        return muayeneler.stream().filter(m -> m.getId() == id).findFirst();
    }

    private void muayeneEt() {
        secili().ifPresent(m -> {
            if (m.getDurum() == MuayeneDurum.IPTAL) {
                UiYardimci.hata(this, "İptal edilmiş randevu muayene edilemez.");
                return;
            }
            if (m.getDurum() == MuayeneDurum.BEKLIYOR && !rol.muayeneEdebilir()) {
                UiYardimci.hata(this, "Muayene sonucunu sadece veteriner hekim girebilir.\n"
                        + "(Bu randevu henüz muayene edilmedi.)");
                return;
            }
            if (m.getDurum() == MuayeneDurum.TAMAMLANDI && !rol.tibbiKayitGorebilir()) {   // HASTA MAHREMİYETİ
                UiYardimci.bilgi(this, m.getHayvanAdi() + " muayenesi " + m.getTarih() + " tarihinde tamamlandı.\n"
                        + "Teşhis ve tedavi bilgileri hasta mahremiyeti gereği sadece hekim ve yönetici tarafından görülebilir.");
                return;
            }
            try {
                Hayvan h = hayvanDao.bul(m.getHayvanId()).orElseThrow(() -> new SQLException("Hasta bulunamadı"));
                boolean saltOkunur = m.getDurum() == MuayeneDurum.TAMAMLANDI;
                ErisimDao.kaydet(ErisimIslemi.GORUNTULEME, KayitTuru.MUAYENE, m.getId(), m.getHayvanAdi() + " · " + m.getTarih());
                MuayeneDialog d = new MuayeneDialog(SwingUtilities.getWindowAncestor(this), m, h, saltOkunur);
                d.setVisible(true);
                if (d.isKaydedildi()) {
                    ErisimDao.kaydet(ErisimIslemi.DUZENLEME, KayitTuru.MUAYENE, m.getId(), m.getHayvanAdi() + " · muayene sonucu girildi");
                    tabloyuYenile();
                }
            } catch (SQLException e) {
                UiYardimci.sqlHatasi(this, e);
            }
        });
    }

    private void iptalEt() {
        secili().ifPresent(m -> {
            if (m.getDurum() != MuayeneDurum.BEKLIYOR) {
                UiYardimci.hata(this, "Sadece bekleyen randevular iptal edilebilir.");
                return;
            }
            try {
                if (!UiYardimci.onay(this, m.getHayvanAdi() + " için " + m.getTarih() + " " + m.getSaat()
                        + " randevusu iptal edilsin mi?\nSahibi: " + m.getSahipAdi() + " " + nz(m.getSahipTel())
                        + (m.getOdenen() > 0 ? "\nÖdenmiş " + UiYardimci.para(m.getOdenen()) + " otomatik iade edilecek." : ""))) return;
                double iade = dao.iptalEt(m.getId());   // TRANSACTION: iptal + ödeme iadesi
                if (iade > 0) UiYardimci.bilgi(this, UiYardimci.para(iade) + " iade olarak işaretlendi.");
                GunlukDao.yaz(m.getHayvanAdi() + " randevusunu iptal etti (" + m.getTarih() + " " + m.getSaat() + ")");
                tabloyuYenile();
                if (rol.randevuVerebilir()) tarihSeridi.yenile();
            } catch (SQLException e) {
                UiYardimci.sqlHatasi(this, e);
            }
        });
    }

    private void sil() {
        secili().ifPresent(m -> {
            if (!UiYardimci.onay(this, "Kayıt kalıcı olarak silinsin mi?")) return;
            try {
                dao.sil(m.getId());
                GunlukDao.yaz("Muayene kaydını sildi: " + m.getHayvanAdi() + " " + m.getTarih());
                tabloyuYenile();
            } catch (SQLException e) {
                UiYardimci.sqlHatasi(this, e);
            }
        });
    }

    private void csv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("muayeneler.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            int n;
            if (rol.tibbiKayitGorebilir()) {
                n = CsvAktarici.aktar(muayeneler, fc.getSelectedFile());
            } else {   // sekreter: teşhis, tedavi, ateş ve kilo sütunları "gizli" yazılır
                List<Raporlanabilir> maskeli = new ArrayList<>();
                for (Muayene m : muayeneler) maskeli.add(maskele(m));
                n = CsvAktarici.aktar(maskeli, fc.getSelectedFile());
            }
            ErisimDao.kaydet(ErisimIslemi.DISA_AKTARMA, KayitTuru.MUAYENE, 0,
                    fc.getSelectedFile().getName() + " (" + n + " kayıt" + (rol.tibbiKayitGorebilir() ? "" : ", tıbbi alanlar gizli") + ")");
            UiYardimci.bilgi(this, n + " kayıt aktarıldı." + (rol.tibbiKayitGorebilir() ? ""
                    : "\nTeşhis, tedavi, ateş ve kilo sütunları gizlenmiştir."));
        } catch (IOException e) {
            UiYardimci.hata(this, "Dosya yazılamadı: " + e.getMessage());
        }
    }

    /**
     * ANONİM SINIF: Muayene'nin CSV satırını sarar, tıbbi sütunları "gizli" ile değiştirir.
     * Raporlanabilir'in iki soyut metodu olduğu için lambda değil anonim sınıf kullanılır.
     */
    private static Raporlanabilir maskele(Muayene m) {
        return new Raporlanabilir() {
            @Override public String[] csvBasliklari() { return m.csvBasliklari(); }
            @Override public String[] csvDegerleri() {
                String[] d = m.csvDegerleri().clone();
                String[] b = m.csvBasliklari();
                for (int i = 0; i < b.length; i++) {
                    if (b[i].equals("Teşhis") || b[i].equals("Tedavi") || b[i].equals("Ateş") || b[i].equals("Kilo")) d[i] = "gizli";
                }
                return d;
            }
        };
    }
}
