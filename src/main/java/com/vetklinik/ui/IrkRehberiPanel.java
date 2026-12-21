package com.vetklinik.ui;

import com.vetklinik.dao.TurIrkDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.Irk;
import com.vetklinik.model.Tur;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;
import com.vetklinik.util.FotoUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.sql.SQLException;

/**
 * Irk (cins) rehberi: her ırk için resimli kart.
 * resimler/irklar/<ırk-adı>.jpg varsa gerçek fotoğraf, yoksa ırk rengindeki çizim gösterilir.
 */
public class IrkRehberiPanel extends Sayfa {

    private final TurIrkDao dao = new TurIrkDao();
    private final JComboBox<Object> cmbTur = new JComboBox<>();
    private final JTextField txtAra = new JTextField(16);
    private final JPanel izgara = new JPanel(new GridLayout(0, 4, 16, 16));
    private JScrollPane sp;

    public IrkRehberiPanel(Rol rol) {
        super("Irk Rehberi", "Hangi patili hangi cins? Kartlara tıklayarak detayları görün.");

        cmbTur.addItem("Tüm türler");
        try {
            for (Tur t : dao.turler()) cmbTur.addItem(t);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        cmbTur.addActionListener(e -> yenile());
        txtAra.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { yenile(); }
            public void removeUpdate(DocumentEvent e) { yenile(); }
            public void changedUpdate(DocumentEvent e) { yenile(); }
        });
        ustEkle(new JLabel("Ara:"));
        ustEkle(txtAra);
        ustEkle(cmbTur);
        if (rol == Rol.ADMIN) {
            YumusakButon btnEkle = new YumusakButon("+ Irk ekle", Tema.NANE_KOYU);
            btnEkle.addActionListener(e -> irkEkle());
            ustEkle(btnEkle);
        }

        izgara.setOpaque(false);
        GenislikTakipPaneli kap = new GenislikTakipPaneli();   // kartlar pencere genişliğine sığar
        kap.add(izgara, BorderLayout.NORTH);
        sp = new JScrollPane(kap, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(20);
        icerik.add(sp);
    }

    @Override
    public void yenile() {
        izgara.removeAll();
        try {
            Object f = cmbTur.getSelectedItem();
            int turId = f instanceof Tur ? ((Tur) f).getId() : 0;
            for (Irk irk : dao.irklar(turId, txtAra.getText().trim())) izgara.add(new IrkKarti(irk));
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        izgara.revalidate();
        izgara.repaint();
        SwingUtilities.invokeLater(() -> sp.getVerticalScrollBar().setValue(0));   // en üste dön
    }

    /** Scrollable ARAYÜZÜ: genişlik kaydırma alanına uyar, sadece dikey kaydırılır */
    private static class GenislikTakipPaneli extends JPanel implements Scrollable {
        GenislikTakipPaneli() {
            super(new BorderLayout());
            setOpaque(false);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Gerçek fotoğraf varsa onu, yoksa çizimi döndürür */
    static Icon irkResmi(Irk irk, int boyut) {
        BufferedImage foto = FotoUtil.yuvarlakResim(FotoUtil.irkFotografi(irk.getDosyaAdi()), boyut);
        return new ImageIcon(foto != null ? foto : IkonFabrikasi.resim(irk.getTurIkon(), irk.getRenk(), boyut));
    }

    /** İÇ SINIF: tek bir ırk kartı */
    private class IrkKarti extends YuvarlakPanel {
        IrkKarti(Irk irk) {
            super(new BorderLayout(0, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel resim = new JLabel(irkResmi(irk, 110), SwingConstants.CENTER);
            JLabel ad = new JLabel(irk.getAd(), SwingConstants.CENTER);
            ad.setFont(Tema.ALT_BASLIK);
            ad.setForeground(Tema.METIN);

            JPanel rozetler = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
            rozetler.setOpaque(false);
            rozetler.add(new Rozet(irk.getTurAdi(), Tema.LAVANTA));
            rozetler.add(new Rozet(irk.getOmur(), Tema.NANE));
            rozetler.add(new Rozet(irk.getBoyut(), Tema.SEFTALI));

            JTextArea aciklama = new JTextArea(irk.getAciklama());
            aciklama.setLineWrap(true);
            aciklama.setWrapStyleWord(true);
            aciklama.setEditable(false);
            aciklama.setFocusable(false);
            aciklama.setOpaque(false);
            aciklama.setFont(Tema.KUCUK);
            aciklama.setForeground(Tema.SOLUK);
            aciklama.setRows(3);
            // metin değişince kaydırma çubuğunun aşağı atlamasını engelle
            ((javax.swing.text.DefaultCaret) aciklama.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);

            JPanel ust = new JPanel(new BorderLayout(0, 6));
            ust.setOpaque(false);
            ust.add(resim, BorderLayout.NORTH);
            ust.add(ad, BorderLayout.CENTER);
            ust.add(rozetler, BorderLayout.SOUTH);
            add(ust, BorderLayout.NORTH);
            add(aciklama, BorderLayout.CENTER);

            MouseAdapter tik = new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { detayGoster(irk); }
            };
            addMouseListener(tik);
            aciklama.addMouseListener(tik);
        }
    }

    private void detayGoster(Irk irk) {
        int sayi = 0;
        try {
            sayi = dao.irktakiHayvanSayisi(irk.getId());
        } catch (SQLException ignored) { }
        String foto = FotoUtil.irkFotografi(irk.getDosyaAdi());
        String mesaj = "<html><div style='width:300px'><h2>" + irk.getAd() + "</h2>"
                + "<b>Tür:</b> " + irk.getTurAdi() + "<br><b>Ortalama ömür:</b> " + irk.getOmur()
                + "<br><b>Boyut:</b> " + irk.getBoyut() + "<br><br>" + irk.getAciklama()
                + "<br><br><b>Kliniğimizde bu ırktan " + sayi + " hasta var.</b>"
                + "<br><br><font color='#9A8C80' size='2'>Gerçek fotoğraf için: resimler/irklar/"
                + irk.getDosyaAdi() + ".jpg" + (foto != null ? " (yüklü)" : "") + "</font></div></html>";
        JOptionPane.showMessageDialog(this, mesaj, irk.getAd(), JOptionPane.PLAIN_MESSAGE, irkResmi(irk, 140));
    }

    /** Yönetici yeni ırk ekler (JColorChooser ile tüy rengi seçilir) */
    private void irkEkle() {
        JComboBox<Tur> tur = new JComboBox<>();
        for (int i = 1; i < cmbTur.getItemCount(); i++) tur.addItem((Tur) cmbTur.getItemAt(i));
        JTextField ad = new JTextField();
        JTextField omur = new JTextField("10-15 yıl");
        JComboBox<String> boyut = new JComboBox<>(new String[]{"Çok Küçük", "Küçük", "Orta", "Büyük", "Çok Büyük"});
        JTextArea aciklama = new JTextArea(3, 20);
        aciklama.setLineWrap(true);
        final Color[] renk = {new Color(0xD9B58F)};
        JLabel onizleme = new JLabel();
        Runnable guncelle = () -> {
            Tur t = (Tur) tur.getSelectedItem();
            String hex = String.format("#%06X", renk[0].getRGB() & 0xFFFFFF);
            onizleme.setIcon(IkonFabrikasi.ikon(t == null ? null : t.getIkonKodu(), hex, 80));
        };
        JButton renkSec = new JButton("Tüy rengi seç");
        renkSec.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, "Tüy rengi", renk[0]);
            if (c != null) {
                renk[0] = c;
                guncelle.run();
            }
        });
        tur.addActionListener(e -> guncelle.run());
        guncelle.run();

        JPanel form = UiYardimci.form(new String[]{"Tür", "Irk adı", "Ortalama ömür", "Boyut", "Açıklama", "Renk"},
                new JComponent[]{tur, ad, omur, boyut, new JScrollPane(aciklama), renkSec});
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.add(onizleme, BorderLayout.WEST);
        p.add(form, BorderLayout.CENTER);

        if (JOptionPane.showConfirmDialog(this, p, "Yeni ırk", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            Tur t = (Tur) tur.getSelectedItem();
            if (t == null) throw new GecersizVeriException("Tür", "Tür seçiniz.");
            dao.irkEkle(t.getId(), Dogrulayici.zorunlu("Irk adı", ad.getText()), aciklama.getText().trim(),
                    omur.getText().trim(), (String) boyut.getSelectedItem(),
                    String.format("#%06X", renk[0].getRGB() & 0xFFFFFF));
            yenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }
}
