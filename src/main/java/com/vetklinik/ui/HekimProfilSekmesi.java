package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Basari;
import com.vetklinik.model.Enumlar.BasariTuru;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.bilesen.BasariZamanCizelgesi;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.Year;
import java.util.List;
import java.util.Map;

/**
 * Klinik Yönetimi → "Hekim Profilleri" sekmesi (yönetici).
 * Hekimin özgeçmişi (okul, başlama yılı, tanıtım yazısı) ve başarıları (ödül, sertifika, eğitim, yayın, kongre)
 * buradan düzenlenir; sağda zaman çizelgesi canlı önizlenir.
 */
class HekimProfilSekmesi extends JPanel implements Yenilenebilir {

    private final VeterinerDao dao = new VeterinerDao();
    private final AnketDao anketDao = new AnketDao();

    private final DefaultListModel<Veteriner> model = new DefaultListModel<>();
    private final JList<Veteriner> liste = new JList<>(model);
    private Map<Integer, PuanOzeti> puanlar = Map.of();

    private final JLabel lblBaslik = UiYardimci.altBaslik("Bir hekim seçin");
    private final JTextField txtOkul = new JTextField();
    private final JTextField txtBaslama = new JTextField();
    private final JTextArea txtOzgecmis = new JTextArea(5, 30);

    private final JTextField txtYil = new JTextField(String.valueOf(Year.now().getValue()), 5);
    private final JComboBox<BasariTuru> cmbTur = new JComboBox<>(BasariTuru.values());
    private final JTextField txtBasariBaslik = new JTextField(18);
    private final JTextField txtBasariAciklama = new JTextField(14);
    private final DefaultListModel<Basari> basariModel = new DefaultListModel<>();
    private final JList<Basari> basariListe = new JList<>(basariModel);
    private final BasariZamanCizelgesi onizleme = new BasariZamanCizelgesi();

    HekimProfilSekmesi() {
        super(new BorderLayout(16, 0));
        setOpaque(false);

        liste.setFixedCellHeight(62);
        DefaultListCellRenderer v = new DefaultListCellRenderer();
        liste.setCellRenderer((list, h, i, sec, odak) -> {
            JLabel l = (JLabel) v.getListCellRendererComponent(list, h, i, sec, odak);
            PuanOzeti p = puanlar.getOrDefault(h.getId(), PuanOzeti.bos());
            l.setIcon(HekimAvatari.ikon(h.getId(), h.getRenk(), 44));
            l.setText("<html><b>" + h.getKisaAd() + "</b><br><font color='#9A8C80'>"
                    + (h.getBaslamaYili() == null ? "deneyim girilmemiş" : h.getDeneyimYili() + " yıl deneyim")
                    + " · " + (p.varMi() ? p.genelMetin() + " pati" : "puan yok") + "</font></html>");
            l.setIconTextGap(10);
            l.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            l.setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : Tema.KART);
            return l;
        });
        liste.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) sec(liste.getSelectedValue());
        });
        YuvarlakPanel listeKart = new YuvarlakPanel(new BorderLayout(0, 8));
        listeKart.add(UiYardimci.altBaslik("Hekimler"), BorderLayout.NORTH);
        listeKart.add(UiYardimci.kaydir(liste), BorderLayout.CENTER);
        listeKart.setPreferredSize(new Dimension(260, 0));

        // ---- özgeçmiş formu ----
        txtOzgecmis.setLineWrap(true);
        txtOzgecmis.setWrapStyleWord(true);
        txtOzgecmis.setFont(Tema.NORMAL);
        JScrollPane ozSp = new JScrollPane(txtOzgecmis);
        ozSp.setBorder(BorderFactory.createLineBorder(Tema.CIZGI));
        ozSp.setPreferredSize(new Dimension(300, 96));
        YumusakButon btnKaydet = new YumusakButon("Özgeçmişi kaydet", Tema.NANE_KOYU);
        YumusakButon btnOnizle = YumusakButon.ikincil("Profili önizle");
        btnKaydet.addActionListener(e -> profilKaydet());
        btnOnizle.addActionListener(e -> {
            Veteriner h = liste.getSelectedValue();
            if (h == null) UiYardimci.hata(this, "Önce bir hekim seçin.");
            else HekimProfilDialog.goster(this, h.getId());
        });
        JPanel ozButon = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        ozButon.setOpaque(false);
        ozButon.add(btnOnizle);
        ozButon.add(btnKaydet);
        YuvarlakPanel ozKart = new YuvarlakPanel(new BorderLayout(0, 8));
        ozKart.add(lblBaslik, BorderLayout.NORTH);
        ozKart.add(UiYardimci.form(new String[]{"Mezun olduğu okul", "Mesleğe başlama yılı", "Tanıtım yazısı"},
                new JComponent[]{txtOkul, txtBaslama, ozSp}), BorderLayout.CENTER);
        ozKart.add(ozButon, BorderLayout.SOUTH);

        // ---- başarılar ----
        basariListe.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object o, int i, boolean sec, boolean odak) {
                super.getListCellRendererComponent(l, o, i, sec, odak);
                Basari b = (Basari) o;
                setText("<html><b>" + b.yil() + "</b> · " + b.baslik() + " <font color='#9A8C80'>(" + b.tur() + ")</font></html>");
                setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
                return this;
            }
        });
        basariListe.setFixedCellHeight(28);
        YumusakButon btnEkle = new YumusakButon("+ Ekle", Tema.SEFTALI);
        YumusakButon btnSil = new YumusakButon("Seçileni sil", Tema.TURUNCU);
        btnEkle.addActionListener(e -> basariEkle());
        btnSil.addActionListener(e -> basariSil());
        JPanel bb = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bb.setOpaque(false);
        bb.add(btnEkle);
        bb.add(btnSil);
        JPanel ekleKap = new JPanel(new BorderLayout(0, 6));
        ekleKap.setOpaque(false);
        ekleKap.add(UiYardimci.form(new String[]{"Yıl", "Tür", "Başlık", "Açıklama"},
                new JComponent[]{txtYil, cmbTur, txtBasariBaslik, txtBasariAciklama}), BorderLayout.CENTER);
        ekleKap.add(bb, BorderLayout.SOUTH);

        YuvarlakPanel basariKart = new YuvarlakPanel(new BorderLayout(0, 8));
        basariKart.add(UiYardimci.altBaslik("Başarılar ve sertifikalar"), BorderLayout.NORTH);
        basariKart.add(UiYardimci.kaydir(basariListe), BorderLayout.CENTER);
        basariKart.add(ekleKap, BorderLayout.SOUTH);

        JScrollPane onSp = new JScrollPane(onizleme);
        onSp.setBorder(null);
        onSp.setOpaque(false);
        onSp.getViewport().setOpaque(false);
        YuvarlakPanel onKart = new YuvarlakPanel(new BorderLayout(0, 6));
        onKart.add(UiYardimci.altBaslik("Zaman çizelgesi (profilde böyle görünür)"), BorderLayout.NORTH);
        onKart.add(onSp, BorderLayout.CENTER);
        onKart.setPreferredSize(new Dimension(340, 0));

        JPanel alt = new JPanel(new BorderLayout(16, 0));
        alt.setOpaque(false);
        alt.add(basariKart, BorderLayout.CENTER);
        alt.add(onKart, BorderLayout.EAST);

        JPanel sag = new JPanel(new BorderLayout(0, 16));
        sag.setOpaque(false);
        sag.add(ozKart, BorderLayout.NORTH);
        sag.add(alt, BorderLayout.CENTER);

        add(listeKart, BorderLayout.WEST);
        add(sag, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            Veteriner onceki = liste.getSelectedValue();
            puanlar = anketDao.hekimOzetleri();
            model.clear();
            dao.tumu().forEach(model::addElement);
            int idx = 0;
            for (int i = 0; i < model.size(); i++) if (onceki != null && model.get(i).getId() == onceki.getId()) idx = i;
            if (!model.isEmpty()) liste.setSelectedIndex(idx);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void sec(Veteriner h) {
        if (h == null) return;
        lblBaslik.setText("Özgeçmiş · " + h.getKisaAd());
        txtOkul.setText(h.getMezunOkul());
        txtBaslama.setText(h.getBaslamaYili() == null ? "" : String.valueOf(h.getBaslamaYili()));
        txtOzgecmis.setText(h.getOzgecmis());
        txtOzgecmis.setCaretPosition(0);
        basarilariYukle(h.getId());
    }

    private void basarilariYukle(int hekimId) {
        try {
            List<Basari> l = dao.basarilar(hekimId);
            basariModel.clear();
            l.forEach(basariModel::addElement);
            onizleme.setBasarilar(l);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void profilKaydet() {
        Veteriner h = liste.getSelectedValue();
        if (h == null) {
            UiYardimci.hata(this, "Önce bir hekim seçin.");
            return;
        }
        try {
            String y = txtBaslama.getText().trim();
            Integer yil = null;
            if (!y.isEmpty()) {
                if (!y.matches("\\d{4}")) throw new GecersizVeriException("Başlama yılı", "Başlama yılı 4 haneli olmalı (ör. 2015).");
                yil = Integer.parseInt(y);
                if (yil < 1950 || yil > Year.now().getValue()) {
                    throw new GecersizVeriException("Başlama yılı", "Başlama yılı 1950 ile bu yıl arasında olmalı.");
                }
            }
            String oz = txtOzgecmis.getText().trim();
            if (oz.length() > 1000) throw new GecersizVeriException("Tanıtım", "Tanıtım yazısı en fazla 1000 karakter olabilir.");
            h.setMezunOkul(txtOkul.getText().trim().isEmpty() ? null : txtOkul.getText().trim());
            h.setBaslamaYili(yil);
            h.setOzgecmis(oz.isEmpty() ? null : oz);
            dao.profilGuncelle(h);
            GunlukDao.yaz(h.getKisaAd() + " özgeçmişini güncelledi");
            liste.repaint();
            UiYardimci.bilgi(this, h.getKisaAd() + " profili kaydedildi.");
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void basariEkle() {
        Veteriner h = liste.getSelectedValue();
        if (h == null) {
            UiYardimci.hata(this, "Önce bir hekim seçin.");
            return;
        }
        try {
            String yilMetin = Dogrulayici.zorunlu("Yıl", txtYil.getText());
            if (!yilMetin.matches("\\d{4}")) throw new GecersizVeriException("Yıl", "Yıl 4 haneli olmalı.");
            Basari b = new Basari(0, h.getId(), Integer.parseInt(yilMetin), (BasariTuru) cmbTur.getSelectedItem(),
                    Dogrulayici.zorunlu("Başlık", txtBasariBaslik.getText()),
                    txtBasariAciklama.getText().trim().isEmpty() ? null : txtBasariAciklama.getText().trim());
            dao.basariEkle(b);
            GunlukDao.yaz(h.getKisaAd() + " için başarı eklendi: " + b.baslik());
            txtBasariBaslik.setText("");
            txtBasariAciklama.setText("");
            basarilariYukle(h.getId());
            liste.repaint();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (IllegalArgumentException e) {   // record'un kompakt kurucusundan gelen kural hatası
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void basariSil() {
        Basari b = basariListe.getSelectedValue();
        if (b == null) {
            UiYardimci.hata(this, "Silmek için listeden bir başarı seçin.");
            return;
        }
        if (!UiYardimci.onay(this, "\"" + b.baslik() + "\" silinsin mi?")) return;
        try {
            dao.basariSil(b.id());
            GunlukDao.yaz("Hekim başarısı silindi: " + b.baslik());
            basarilariYukle(b.veterinerId());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }
}
