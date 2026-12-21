package com.vetklinik.ui;

import com.vetklinik.dao.PortalDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Odeme;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Online portalın KARTLA ÖDEME formu: solda yazdıkça güncellenen sevimli kart çizimi, sağda form.
 * DEMO: gerçek tahsilat yapılmaz. Kart numarası ve CVV veritabanına YAZILMAZ; sadece son 4 hane saklanır,
 * ödeme bitince alanlar temizlenir.
 */
public class KartOdemeFormu extends JPanel {

    private final PortalDao portalDao = new PortalDao();
    private final JTextField txtIsim = new JTextField();
    private final JTextField txtNo = new JTextField();
    private final JTextField txtSkt = new JTextField();
    private final JPasswordField txtCvv = new JPasswordField();
    private final JLabel lblTutar = new JLabel();
    private final JLabel lblAciklama = new JLabel();
    private final KartCizimi kart = new KartCizimi();
    private final YumusakButon btnOde = new YumusakButon("Öde", Tema.NANE_KOYU);
    private final YumusakButon btnSonra = YumusakButon.ikincil("Klinikte öderim");
    private Muayene muayene;
    private int sahipId;
    private Consumer<Odeme> odendi = o -> { };
    private Runnable sonra = () -> { };

    public KartOdemeFormu() {
        super(new BorderLayout(24, 0));
        setOpaque(false);

        DocumentListener dl = new DocumentListener() {   // ANONİM SINIF: her tuşta kart çizimi güncellenir
            public void insertUpdate(DocumentEvent e) { kart.repaint(); }
            public void removeUpdate(DocumentEvent e) { kart.repaint(); }
            public void changedUpdate(DocumentEvent e) { kart.repaint(); }
        };
        // Yazarken biçimlendir: kart no 4'lü gruplar, son kullanma AA/YY (eğik çizgi otomatik), CVV en çok 3 rakam
        ((AbstractDocument) txtNo.getDocument()).setDocumentFilter(new RakamFiltresi(16, Bicim.GRUP4));
        ((AbstractDocument) txtSkt.getDocument()).setDocumentFilter(new RakamFiltresi(4, Bicim.AYYIL));
        ((AbstractDocument) txtCvv.getDocument()).setDocumentFilter(new RakamFiltresi(3, Bicim.DUZ));
        for (JTextField t : new JTextField[]{txtIsim, txtNo, txtSkt, txtCvv}) t.getDocument().addDocumentListener(dl);
        txtCvv.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { kart.arka = true; kart.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { kart.arka = false; kart.repaint(); }
        });
        for (JTextField t : new JTextField[]{txtIsim, txtNo, txtSkt, txtCvv}) {
            t.setFont(Tema.NORMAL.deriveFont(15f));
            t.setPreferredSize(new Dimension(120, 36));
        }

        lblTutar.setFont(Tema.DEV.deriveFont(30f));
        lblTutar.setForeground(Tema.METIN);
        lblAciklama.setForeground(Tema.SOLUK);
        JPanel ust = new JPanel(new GridLayout(3, 1, 0, 2));
        ust.setOpaque(false);
        JLabel b = new JLabel("ÖDENECEK TUTAR");
        b.setFont(Tema.KALIN.deriveFont(11f));
        b.setForeground(new Color(0xE987A8));
        ust.add(b);
        ust.add(lblTutar);
        ust.add(lblAciklama);

        JPanel satir2 = new JPanel(new GridLayout(1, 2, 12, 0));
        satir2.setOpaque(false);
        satir2.add(alan("Son kullanma (AA/YY)", txtSkt));
        satir2.add(alan("CVV", txtCvv));
        JPanel alanlar = new JPanel(new GridLayout(3, 1, 0, 10));
        alanlar.setOpaque(false);
        alanlar.add(alan("Kart üzerindeki isim", txtIsim));
        alanlar.add(alan("Kart numarası", txtNo));
        alanlar.add(satir2);

        JLabel demo = new JLabel("Demo ödeme: gerçek para çekilmez, kart numarası ve CVV kaydedilmez (sadece son 4 hane).");
        demo.setFont(Tema.KUCUK);
        demo.setForeground(Tema.SOLUK);

        YumusakButon btnDeneme = YumusakButon.ikincil("Deneme kartını doldur");
        btnDeneme.addActionListener(e -> {
            txtNo.setText("4242424242424242");
            txtSkt.setText("1229");
            txtCvv.setText("123");
        });
        btnOde.addActionListener(e -> ode());
        btnSonra.addActionListener(e -> sonra.run());
        JPanel butonlar = new JPanel(new GridLayout(1, 3, 10, 0));
        butonlar.setOpaque(false);
        butonlar.add(btnDeneme);
        butonlar.add(btnSonra);
        butonlar.add(btnOde);

        JPanel formIc = new JPanel(new BorderLayout(0, 14));
        formIc.setOpaque(false);
        formIc.add(ust, BorderLayout.NORTH);
        JPanel orta = new JPanel(new BorderLayout(0, 10));
        orta.setOpaque(false);
        orta.add(alanlar, BorderLayout.NORTH);
        orta.add(demo, BorderLayout.CENTER);
        formIc.add(orta, BorderLayout.CENTER);
        formIc.add(butonlar, BorderLayout.SOUTH);
        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout());
        formKart.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        formKart.add(formIc);

        JPanel sol = new JPanel(new GridBagLayout());
        sol.setOpaque(false);
        sol.add(kart);
        add(sol, BorderLayout.WEST);
        add(formKart, BorderLayout.CENTER);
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

    /** Hangi randevu ödenecek? */
    public void hazirla(Muayene m, int sahipId, String isim) {
        this.muayene = m;
        this.sahipId = sahipId;
        temizle();
        txtIsim.setText(isim == null ? "" : isim.toUpperCase(Locale.forLanguageTag("tr")));
        lblTutar.setText(UiYardimci.para(m.getKalan()));
        lblAciklama.setText(m.getHayvanAdi() + " · Muayene ücreti · Dr. " + m.getVeterinerAdi() + " · "
                + m.getTarih().format(DateTimeFormatter.ofPattern("d MMMM EEEE", Locale.forLanguageTag("tr")))
                + " " + m.getSaat());
        btnOde.setText(UiYardimci.para(m.getKalan()) + " Öde");
        btnOde.setEnabled(true);
        kart.repaint();
    }

    public void setOdendi(Consumer<Odeme> c) { this.odendi = c; }

    public void setSonra(Runnable r, String yazi) {
        this.sonra = r;
        btnSonra.setText(yazi);
    }

    private void temizle() {
        for (JTextField t : new JTextField[]{txtNo, txtSkt, txtCvv}) t.setText("");
    }

    private void ode() {
        if (!btnOde.isEnabled()) return;   // çift tıklamayla iki kez ödeme olmasın
        try {
            Dogrulayici.zorunlu("Kart üzerindeki isim", txtIsim.getText());
            String no = Dogrulayici.kartNo(txtNo.getText());
            Dogrulayici.sonKullanma(txtSkt.getText().trim());
            Dogrulayici.cvv(new String(txtCvv.getPassword()));
            btnOde.setEnabled(false);
            try {
                Odeme o = portalDao.kartlaOde(muayene.getId(), sahipId, no);
                temizle();   // kart bilgisi bellekte/ekranda kalmasın
                odendi.accept(o);
            } catch (GecersizVeriException | SQLException e) {
                btnOde.setEnabled(true);   // hata olursa tekrar denenebilsin
                throw e;
            }
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private enum Bicim { DUZ, GRUP4, AYYIL }

    /** Alana sadece rakam girilir; yazdıkça biçimlenir (yapıştırılan "4242 4242..." ya da "12/29" da çalışır) */
    private static class RakamFiltresi extends DocumentFilter {
        private final int maks;
        private final Bicim bicim;

        RakamFiltresi(int maks, Bicim bicim) { this.maks = maks; this.bicim = bicim; }

        @Override public void replace(FilterBypass fb, int offset, int length, String text, javax.swing.text.AttributeSet a)
                throws BadLocationException { uygula(fb, offset, length, text); }

        @Override public void insertString(FilterBypass fb, int offset, String text, javax.swing.text.AttributeSet a)
                throws BadLocationException { uygula(fb, offset, 0, text); }

        @Override public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
            uygula(fb, offset, length, "");
        }

        private void uygula(FilterBypass fb, int offset, int length, String text) throws BadLocationException {
            javax.swing.text.Document d = fb.getDocument();
            String eski = d.getText(0, d.getLength());
            String yeni = eski.substring(0, offset) + (text == null ? "" : text) + eski.substring(offset + length);
            String rakam = yeni.replaceAll("\\D", "");
            if (rakam.length() > maks) rakam = rakam.substring(0, maks);
            fb.replace(0, d.getLength(), bicimle(rakam), null);
        }

        private String bicimle(String r) {
            switch (bicim) {
                case GRUP4: {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < r.length(); i++) {
                        if (i > 0 && i % 4 == 0) sb.append(' ');
                        sb.append(r.charAt(i));
                    }
                    return sb.toString();
                }
                case AYYIL: {
                    if (r.length() == 1 && r.charAt(0) > '1') r = "0" + r;   // "5" yazınca "05"
                    return r.length() <= 2 ? r : r.substring(0, 2) + "/" + r.substring(2);
                }
                default:
                    return r;
            }
        }
    }

    /** Yazdıkça güncellenen kart çizimi; CVV'ye geçince kart arkasını gösterir */
    private class KartCizimi extends JComponent {
        boolean arka;

        KartCizimi() { setPreferredSize(new Dimension(380, 330)); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int x = 10, y = 20, w = 360, h = 224;
            // arkadaki ikinci kart (derinlik)
            g2.setColor(Tema.acik(Tema.LAVANTA, 0.4));
            g2.fill(new RoundRectangle2D.Double(x + 14, y + 18, w, h, 28, 28));
            g2.setColor(new Color(120, 90, 70, 40));
            g2.fill(new RoundRectangle2D.Double(x + 2, y + 8, w, h, 28, 28));
            RoundRectangle2D kartSekli = new RoundRectangle2D.Double(x, y, w, h, 28, 28);
            g2.setPaint(new GradientPaint(x, y, new Color(0x9FD9C9), x + w, y + h, new Color(0xC9B8F0)));
            g2.fill(kartSekli);
            Shape eski = g2.getClip();
            g2.clip(kartSekli);
            g2.setColor(new Color(255, 255, 255, 50));
            g2.fillOval(x + w - 150, y - 80, 260, 260);
            g2.fillOval(x - 60, y + h - 90, 180, 180);
            for (int i = 0; i < 3; i++) {   // sağ üstte uçuşan pati izleri
                Illustrasyon.patiIzi(g2, x + w - 40 - i * 34, y + 34 + (i % 2) * 16, 16, 25 - i * 12,
                        new Color(255, 255, 255, 90));
            }
            if (arka) {
                g2.setColor(new Color(0x5A4636));
                g2.fillRect(x, y + 30, w, 44);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(x + 24, y + 96, w - 110, 38, 8, 8);
                g2.setColor(new Color(0xF6EEE6));
                g2.fillRoundRect(x + w - 80, y + 96, 56, 38, 8, 8);
                g2.setColor(Tema.METIN);
                g2.setFont(Tema.BASLIK.deriveFont(18f));
                String cvv = "*".repeat(txtCvv.getPassword().length);
                g2.drawString(cvv.isEmpty() ? "CVV" : cvv, x + w - 72, y + 122);
                g2.setFont(Tema.KUCUK);
                g2.setColor(new Color(255, 255, 255, 220));
                g2.drawString("Kartın arkasındaki 3 haneli kod", x + 24, y + 160);
            } else {
                // logo: pati + PatiKart
                g2.drawImage(IkonFabrikasi.resim("PATI", "#FFFFFF", 34), x + 20, y + 18, null);
                g2.setFont(Tema.ALT_BASLIK);
                g2.setColor(Color.WHITE);
                g2.drawString("PatiKart", x + 60, y + 41);
                // çip
                g2.setColor(new Color(0xFFE08A));
                g2.fillRoundRect(x + 26, y + 70, 46, 36, 9, 9);
                g2.setColor(new Color(0xE0B85A));
                g2.drawLine(x + 26, y + 88, x + 72, y + 88);
                g2.drawLine(x + 49, y + 70, x + 49, y + 106);
                // temassız simgesi
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.setColor(new Color(255, 255, 255, 200));
                for (int i = 0; i < 3; i++) g2.drawArc(x + 82 + i * 7, y + 76 - i * 3, 12 + i * 6, 24 + i * 6, -50, 100);
                // numara: yazılmayanlar •
                String rakam = txtNo.getText().replaceAll("\\D", "");
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < 16; i++) {
                    if (i > 0 && i % 4 == 0) sb.append("  ");
                    sb.append(i < rakam.length() ? (i < 12 && rakam.length() == 16 ? '•' : rakam.charAt(i)) : '•');
                }
                g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 21));
                g2.setColor(Color.WHITE);
                g2.drawString(sb.toString(), x + 26, y + 146);
                g2.setFont(Tema.KUCUK);
                g2.setColor(new Color(255, 255, 255, 210));
                g2.drawString("KART SAHİBİ", x + 26, y + 176);
                g2.drawString("SON KULLANMA", x + w - 120, y + 176);
                g2.setFont(Tema.KALIN.deriveFont(14f));
                g2.setColor(Color.WHITE);
                String isim = txtIsim.getText().isBlank() ? "AD SOYAD" : txtIsim.getText().toUpperCase(Locale.forLanguageTag("tr"));
                g2.drawString(isim.length() > 22 ? isim.substring(0, 21) + "…" : isim, x + 26, y + 196);
                g2.drawString(txtSkt.getText().isBlank() ? "AA/YY" : txtSkt.getText(), x + w - 120, y + 196);
            }
            g2.setClip(eski);
            // altta: kime ödeniyor
            if (muayene != null) {
                g2.drawImage(IkonFabrikasi.resim(muayene.getTurIkon(), muayene.getIrkRenk(), 40), x + 20, y + h + 30, null);
                g2.drawImage(HekimAvatari.resim(muayene.getVeterinerId(), muayene.getVeterinerRenk(), 40), x + 52, y + h + 30, null);
                g2.setFont(Tema.KALIN);
                g2.setColor(Tema.METIN);
                g2.drawString("PatiVet Veteriner Kliniği", x + 104, y + h + 46);
                g2.setFont(Tema.KUCUK);
                g2.setColor(Tema.SOLUK);
                g2.drawString("Güvenli demo ödeme · kart bilgisi saklanmaz", x + 104, y + h + 63);
            }
            g2.dispose();
        }
    }
}
