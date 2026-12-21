package com.vetklinik.ui;

import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.SaglikDurumu;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Muayene;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Muayene sonucu penceresi (modal JDialog).
 * Kaydedince TRANSACTION ile: muayene tamamlanır, hastanın kilo/sağlık durumu güncellenir,
 * istenirse kontrol randevusu açılır.
 */
public class MuayeneDialog extends JDialog {

    private final MuayeneDao dao = new MuayeneDao();
    private final Muayene muayene;
    private boolean kaydedildi;

    private final JTextField txtAtes = new JTextField();
    private final JTextField txtKilo = new JTextField();
    private final JTextField txtTeshis = new JTextField();
    private final JTextArea txtTedavi = new JTextArea(4, 24);
    private final JComboBox<SaglikDurumu> cmbSaglik = new JComboBox<>(SaglikDurumu.values());
    private final JTextField txtUcret = new JTextField();
    private final JCheckBox chkKontrol = new JCheckBox("Kontrol randevusu oluştur:");
    private final JTextField txtKontrol = new JTextField(LocalDate.now().plusDays(7).toString());

    public MuayeneDialog(Window sahip, Muayene m, Hayvan h, boolean saltOkunur) {
        super(sahip, "Muayene - " + h.getAd(), ModalityType.APPLICATION_MODAL);
        this.muayene = m;

        JPanel kok = new JPanel(new BorderLayout(0, 14));
        kok.setBackground(Tema.ARKA_PLAN);
        kok.setBorder(Tema.bosluk(18));

        // Üst: hasta kartı
        YuvarlakPanel ust = new YuvarlakPanel(new BorderLayout(14, 0), Tema.acik(Tema.LAVANTA, 0.6), 22);
        HayvanResmi resim = new HayvanResmi(84);
        resim.goster(h.getFotoYolu(), h.getTurIkon(), h.getIrkRenk());
        JLabel bilgi = new JLabel("<html><font size='5'><b>" + h.getAd() + "</b></font><br>"
                + h.getTurAdi() + " · " + h.getIrkAdi() + " · " + h.getYasMetni() + " · " + h.getCinsiyet()
                + "<br>Sahibi: " + h.getSahipAdi() + " (" + h.getSahipTelefon() + ")"
                + "<br><b>Şikayet:</b> " + (m.getSikayet() == null ? "-" : m.getSikayet())
                + "<br><b>Randevu:</b> " + m.getTarih() + " " + m.getSaat() + " · " + m.getVeterinerAdi() + "</html>");
        bilgi.setForeground(Tema.METIN);
        ust.add(resim, BorderLayout.WEST);
        ust.add(bilgi, BorderLayout.CENTER);

        // Form
        txtTedavi.setLineWrap(true);
        txtTedavi.setWrapStyleWord(true);
        txtTedavi.setBorder(BorderFactory.createLineBorder(Tema.CIZGI));
        chkKontrol.setOpaque(false);
        txtKontrol.setEnabled(false);
        chkKontrol.addActionListener(e -> txtKontrol.setEnabled(chkKontrol.isSelected()));
        JPanel kontrolSatiri = new JPanel(new BorderLayout(6, 0));
        kontrolSatiri.setOpaque(false);
        kontrolSatiri.add(chkKontrol, BorderLayout.WEST);
        kontrolSatiri.add(txtKontrol, BorderLayout.CENTER);

        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout());
        formKart.add(UiYardimci.form(
                new String[]{"Ateş (°C)", "Kilo (kg)", "Teşhis", "Tedavi / reçete", "Sağlık durumu", "Ücret (TL)", ""},
                new JComponent[]{txtAtes, txtKilo, txtTeshis, new JScrollPane(txtTedavi), cmbSaglik, txtUcret,
                        kontrolSatiri}));

        // Mevcut değerler
        txtAtes.setText(m.getAtes() == null ? "" : String.valueOf(m.getAtes()));
        txtKilo.setText(String.valueOf(m.getKilo() != null ? m.getKilo() : h.getKilo()));
        txtTeshis.setText(m.getTeshis());
        txtTedavi.setText(m.getTedavi());
        cmbSaglik.setSelectedItem(h.getSaglik());
        txtUcret.setText(m.getUcret() > 0 ? String.valueOf(m.getUcret()) : "");

        YumusakButon btnKaydet = new YumusakButon("Muayeneyi tamamla", Tema.NANE_KOYU);
        YumusakButon btnKapat = YumusakButon.ikincil(saltOkunur ? "Kapat" : "Vazgeç");
        btnKaydet.addActionListener(e -> kaydet());
        btnKapat.addActionListener(e -> dispose());
        JPanel butonlar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        butonlar.setOpaque(false);
        butonlar.add(btnKapat);
        if (!saltOkunur) butonlar.add(btnKaydet);

        if (saltOkunur) {
            for (JComponent c : new JComponent[]{txtAtes, txtKilo, txtTeshis, txtTedavi, cmbSaglik, txtUcret, chkKontrol}) {
                c.setEnabled(false);
            }
        }

        kok.add(ust, BorderLayout.NORTH);
        kok.add(formKart, BorderLayout.CENTER);
        kok.add(butonlar, BorderLayout.SOUTH);
        setContentPane(kok);
        pack();
        setMinimumSize(new Dimension(560, getHeight()));
        setLocationRelativeTo(sahip);
    }

    private void kaydet() {
        try {
            muayene.setAtes(Dogrulayici.ondalik("Ateş", txtAtes.getText(), 30, 45));
            muayene.setKilo(Dogrulayici.ondalik("Kilo", txtKilo.getText(), 0.005, 150));
            muayene.setTeshis(Dogrulayici.zorunlu("Teşhis", txtTeshis.getText()));
            muayene.setTedavi(txtTedavi.getText().trim());
            Double ucret = Dogrulayici.ondalik("Ücret", txtUcret.getText(), 0, 1_000_000);
            muayene.setUcret(ucret == null ? 0 : ucret);
            LocalDate kontrol = null;
            if (chkKontrol.isSelected()) {
                kontrol = Dogrulayici.tarih("Kontrol tarihi", txtKontrol.getText());
                if (!kontrol.isAfter(LocalDate.now())) {
                    throw new GecersizVeriException("Kontrol", "Kontrol tarihi ileri bir gün olmalı.");
                }
            }
            java.time.LocalDateTime kontrolZamani = dao.sonucKaydet(muayene, (SaglikDurumu) cmbSaglik.getSelectedItem(), kontrol);
            kaydedildi = true;
            com.vetklinik.dao.GunlukDao.yaz(muayene.getHayvanAdi() + " muayenesi tamamlandı (" + muayene.getTeshis() + ")");
            UiYardimci.bilgi(this, "Muayene kaydedildi."
                    + (kontrolZamani != null ? "\nKontrol randevusu: " + kontrolZamani.toLocalDate() + " "
                    + kontrolZamani.toLocalTime() + " (hekimin çalıştığı ilk boş saat)" : ""));
            dispose();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    public boolean isKaydedildi() {
        return kaydedildi;
    }
}
