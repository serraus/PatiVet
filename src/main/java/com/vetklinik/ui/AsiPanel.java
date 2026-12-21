package com.vetklinik.ui;

import com.vetklinik.dao.AsiDao;
import com.vetklinik.dao.HayvanDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Asi;
import com.vetklinik.model.Enumlar;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.Hayvan;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.CsvAktarici;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Aşı takvimi: aşı kaydı + yaklaşan / gecikmiş aşı hatırlatmaları */
public class AsiPanel extends Sayfa {

    private final AsiDao dao = new AsiDao();
    private final HayvanDao hayvanDao = new HayvanDao();
    private List<Asi> asilar = new ArrayList<>();

    private final JComboBox<String> cmbFiltre =
            new JComboBox<>(new String[]{"Tüm aşılar", "Yaklaşanlar (30 gün)", "Gecikmiş olanlar"});
    private final JComboBox<Hayvan> cmbHayvan = new JComboBox<>();
    private final JComboBox<String> cmbAsi = new JComboBox<>(Enumlar.ASILAR);
    private final JTextField txtUygulama = new JTextField(LocalDate.now().toString());
    private final JTextField txtSonraki = new JTextField(LocalDate.now().plusYears(1).toString());
    private final JTextField txtNot = new JTextField();

    private final DefaultTableModel model = UiYardimci.model("ID", "Hasta", "Sahip", "Telefon", "Aşı",
            "Uygulama", "Sonraki", "Kalan gün", "Not");
    private final JTable tablo = UiYardimci.tablo(model);

    public AsiPanel(Rol rol) {
        super("Aşı Takvimi", rol.asiUygulayabilir() ? "Aşı uygulama ve takip"
                : "Aşısı yaklaşan dostlarımızın sahiplerini arayalım");

        cmbFiltre.addActionListener(e -> tabloyuYenile());
        YumusakButon btnCsv = YumusakButon.ikincil("Arama listesi (CSV)");
        btnCsv.addActionListener(e -> csv());
        ustEkle(cmbFiltre);
        ustEkle(btnCsv);

        cmbAsi.setEditable(true);   // listede olmayan aşı da yazılabilir
        DefaultListCellRenderer varsayilan = new DefaultListCellRenderer();
        cmbHayvan.setRenderer((list, h, i, sec, odak) -> {
            JLabel l = (JLabel) varsayilan.getListCellRendererComponent(list, h, i, sec, odak);
            if (h != null) {
                l.setIcon(IkonFabrikasi.ikon(h.getTurIkon(), h.getIrkRenk(), 24));
                l.setText(h.getAd() + "  —  " + h.getSahipAdi());
            }
            return l;
        });

        // Hızlı tarih butonları
        JPanel hizli = new JPanel(new GridLayout(1, 3, 6, 0));
        hizli.setOpaque(false);
        for (int ay : new int[]{1, 6, 12}) {
            YumusakButon b = YumusakButon.ikincil(ay == 12 ? "+1 yıl" : "+" + ay + " ay");
            b.setBorder(BorderFactory.createEmptyBorder(7, 4, 7, 4));
            b.addActionListener(e -> {
                try {
                    LocalDate u = Dogrulayici.tarih("Uygulama tarihi", txtUygulama.getText());
                    txtSonraki.setText(u.plusMonths(ay).toString());
                } catch (GecersizVeriException ex) {
                    UiYardimci.hata(this, ex.getMessage());
                }
            });
            hizli.add(b);
        }

        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout(0, 12));
        formKart.setPreferredSize(new Dimension(330, 0));
        formKart.add(UiYardimci.altBaslik("Aşı kaydı ekle"), BorderLayout.NORTH);
        formKart.add(UiYardimci.form(new String[]{"Hasta", "Aşı", "Uygulama", "Sonraki doz", "", "Not"},
                new JComponent[]{cmbHayvan, cmbAsi, txtUygulama, txtSonraki, hizli, txtNot}), BorderLayout.CENTER);
        YumusakButon btnEkle = new YumusakButon("Aşıyı kaydet", Tema.NANE_KOYU);
        btnEkle.addActionListener(e -> ekle());
        JPanel formAlt = new JPanel(new BorderLayout());
        formAlt.setOpaque(false);
        formAlt.add(btnEkle, BorderLayout.NORTH);
        formKart.add(formAlt, BorderLayout.SOUTH);

        UiYardimci.idGizle(tablo);
        tablo.setRowHeight(40);
        tablo.getColumnModel().getColumn(1).setCellRenderer(new Hucreler.IkonluHucre());
        tablo.getColumnModel().getColumn(7).setCellRenderer(new KalanGunHucresi());
        UiYardimci.genislikler(tablo, 0, 135, 100, 95, 110, 85, 85, 110, 110);

        YumusakButon btnSil = new YumusakButon("Kaydı sil", Tema.KIRMIZI);
        btnSil.setVisible(rol.silebilir());
        btnSil.addActionListener(e -> sil());
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        alt.setOpaque(false);
        JLabel aciklama = new JLabel("<html><font color='#E05A5A'>■</font> gecikti &nbsp; "
                + "<font color='#F0A04B'>■</font> 7 gün içinde &nbsp; <font color='#5CB85C'>■</font> zamanı var &nbsp;&nbsp;</html>");
        alt.add(aciklama);
        alt.add(btnSil);

        YuvarlakPanel tabloKart = new YuvarlakPanel(new BorderLayout(0, 12));
        tabloKart.add(UiYardimci.kaydir(tablo), BorderLayout.CENTER);
        tabloKart.add(alt, BorderLayout.SOUTH);

        if (rol.asiUygulayabilir()) icerik.add(formKart, BorderLayout.WEST);   // aşıyı sadece hekim uygular
        icerik.add(tabloKart, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            Object s = cmbHayvan.getSelectedItem();
            cmbHayvan.removeAllItems();
            for (Hayvan h : hayvanDao.tumu()) cmbHayvan.addItem(h);
            if (s != null) cmbHayvan.setSelectedItem(s);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        tabloyuYenile();
    }

    private void tabloyuYenile() {
        try {
            switch (cmbFiltre.getSelectedIndex()) {
                case 1: asilar = dao.yaklasanlar(30); break;
                case 2: asilar = dao.gecikmisler(); break;
                default: asilar = dao.tumu();
            }
            model.setRowCount(0);
            for (Asi a : asilar) {
                model.addRow(new Object[]{a.getId(),
                        new Hucreler.IkonluMetin(a.getHayvanAdi(), a.getTurIkon(), a.getIrkRenk()),
                        a.getSahipAdi(), a.getSahipTelefon(), a.getAsiAdi(), a.getUygulamaTarihi(),
                        a.getSonrakiTarih(),
                        a.getKalanGun(), a.getNotlar() == null ? "" : a.getNotlar()});
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void ekle() {
        try {
            Hayvan h = (Hayvan) cmbHayvan.getSelectedItem();
            if (h == null) throw new GecersizVeriException("Hasta", "Hasta seçiniz.");
            Asi a = new Asi();
            a.setHayvanId(h.getId());
            a.setAsiAdi(Dogrulayici.zorunlu("Aşı adı", String.valueOf(cmbAsi.getSelectedItem())));
            a.setUygulamaTarihi(Dogrulayici.tarih("Uygulama tarihi", txtUygulama.getText()));
            if (!txtSonraki.getText().trim().isEmpty()) {
                a.setSonrakiTarih(Dogrulayici.tarih("Sonraki doz tarihi", txtSonraki.getText()));
                if (!a.getSonrakiTarih().isAfter(a.getUygulamaTarihi())) {
                    throw new GecersizVeriException("Sonraki", "Sonraki doz, uygulama tarihinden sonra olmalı.");
                }
            }
            a.setNotlar(txtNot.getText().trim());
            dao.ekle(a);
            com.vetklinik.dao.GunlukDao.yaz("Aşı uyguladı: " + a.getAsiAdi());
            UiYardimci.bilgi(this, h.getAd() + " için " + a.getAsiAdi() + " kaydedildi.");
            txtNot.setText("");
            tabloyuYenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sil() {
        int id = UiYardimci.seciliId(tablo);
        if (id < 0) {
            UiYardimci.hata(this, "Önce bir aşı kaydı seçin.");
            return;
        }
        if (!UiYardimci.onay(this, "Aşı kaydı silinsin mi?")) return;
        try {
            dao.sil(id);
            tabloyuYenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void csv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("asi_arama_listesi.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            UiYardimci.bilgi(this, CsvAktarici.aktar(asilar, fc.getSelectedFile()) + " kayıt aktarıldı.");
        } catch (IOException e) {
            UiYardimci.hata(this, "Dosya yazılamadı: " + e.getMessage());
        }
    }

    /** Kalan gün sütununu trafik ışığı renkleriyle boyar */
    private static class KalanGunHucresi extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sec, boolean odak, int r, int c) {
            super.getTableCellRendererComponent(t, v, sec, odak, r, c);
            setHorizontalAlignment(CENTER);
            setFont(Tema.KALIN);
            if (v instanceof Long) {
                long gun = (Long) v;
                setText(gun < 0 ? (-gun) + " gün gecikti" : gun == 0 ? "Bugün!" : gun + " gün");
                setForeground(gun < 0 ? Tema.KIRMIZI : gun <= 7 ? Tema.TURUNCU : Tema.YESIL);
            } else {
                setText("-");
                setForeground(Tema.SOLUK);
            }
            return this;
        }
    }
}
