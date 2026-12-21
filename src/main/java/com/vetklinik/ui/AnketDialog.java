package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Anket;
import com.vetklinik.model.Enumlar.NpsGrubu;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.SahipDegerlendirmesi;
import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.ui.bilesen.PatiPuan;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * MEMNUNİYET ANKETİ penceresi (online portal). Hayvan sahibi tamamlanan muayeneyi değerlendirir:
 *  - 4 kategori × 5 pati (genel, hekim, temizlik, bekleme)
 *  - 0-10 "arkadaşınıza tavsiye eder misiniz?" (Net Tavsiye Skoru)
 *  - isteğe bağlı yorum (500 karakter) ve "profilde yayınlanabilir" izni
 * Kaydedince true döner.
 * DÜZENLEME MODU: duzenle(...) ile açılırsa sahibin önceki puanları doldurulur ve kayıt güncellenir
 * (gönderimden sonra 7 gün içinde).
 */
public class AnketDialog extends JDialog {

    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final String[] KATEGORILER = {"Genel memnuniyetiniz", "Hekimin ilgisi ve bilgisi",
            "Kliniğin temizliği", "Bekleme süresi"};

    private final AnketDao anketDao = new AnketDao();
    private final PatiPuan[] puanlar = new PatiPuan[KATEGORILER.length];
    private final JLabel[] puanYazilari = new JLabel[KATEGORILER.length];
    private final TavsiyeSecici tavsiye = new TavsiyeSecici();
    private final JTextArea txtYorum = new JTextArea(3, 30);
    private final JLabel lblKarakter = new JLabel();
    private final JCheckBox chkYayin = new JCheckBox("Yorumum hekimin profilinde adım kısaltılarak (ör. \"Ayşe K.\") yayınlanabilir");
    private final Muayene muayene;
    private final int sahipId;
    private final SahipDegerlendirmesi mevcut;   // null = yeni anket, dolu = düzenleme
    private boolean kaydedildi;

    private AnketDialog(Window ust, Muayene m, int sahipId, SahipDegerlendirmesi mevcut) {
        super(ust, mevcut == null ? "Muayeneyi değerlendirin" : "Değerlendirmenizi düzenleyin", ModalityType.APPLICATION_MODAL);
        this.muayene = m;
        this.sahipId = sahipId;
        this.mevcut = mevcut;

        JPanel kok = new JPanel(new BorderLayout(0, 14));
        kok.setBackground(Tema.ARKA_PLAN);
        kok.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        kok.add(baslik(), BorderLayout.NORTH);
        kok.add(form(), BorderLayout.CENTER);

        YumusakButon gonder = new YumusakButon(mevcut == null ? "Değerlendirmeyi gönder" : "Değişiklikleri kaydet", Tema.NANE_KOYU);
        YumusakButon vazgec = YumusakButon.ikincil("Daha sonra");
        gonder.addActionListener(e -> gonder());
        vazgec.addActionListener(e -> dispose());
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        alt.setOpaque(false);
        alt.add(vazgec);
        alt.add(gonder);
        kok.add(alt, BorderLayout.SOUTH);
        setContentPane(kok);
        setSize(720, 660);
        setLocationRelativeTo(ust);
        if (mevcut != null) doldur(mevcut.anket());
    }

    /** Düzenleme modunda önceki cevaplar forma yerleşir */
    private void doldur(Anket a) {
        int[] p = {a.puanGenel(), a.puanHekim(), a.puanTemizlik(), a.puanBekleme()};
        for (int i = 0; i < p.length; i++) {
            puanlar[i].setPuan(p[i]);
            puanYazilari[i].setText(puanAdi(p[i]));
        }
        tavsiye.secili = a.tavsiye();
        txtYorum.setText(a.yorum() == null ? "" : a.yorum());
        chkYayin.setSelected(a.yayinIzni());
    }

    /** Pencereyi açar; anket kaydedildiyse true */
    public static boolean ac(Component ust, Muayene m, int sahipId) {
        Window w = ust instanceof Window ? (Window) ust : SwingUtilities.getWindowAncestor(ust);
        AnketDialog d = new AnketDialog(w, m, sahipId, null);
        d.setVisible(true);
        return d.kaydedildi;
    }

    /** Daha önce gönderilmiş değerlendirmeyi düzenleme penceresi; güncellendiyse true */
    public static boolean duzenle(Component ust, SahipDegerlendirmesi d, int sahipId) {
        try {
            Muayene m = new MuayeneDao().bul(d.anket().muayeneId()).orElse(null);
            if (m == null) {
                UiYardimci.hata(ust, "Muayene kaydı bulunamadı.");
                return false;
            }
            Window w = ust instanceof Window ? (Window) ust : SwingUtilities.getWindowAncestor(ust);
            AnketDialog dlg = new AnketDialog(w, m, sahipId, d);
            dlg.setVisible(true);
            return dlg.kaydedildi;
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(ust, e);
            return false;
        }
    }

    private JComponent baslik() {
        JComponent resim = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.antialias(g2);
                g2.drawImage(IkonFabrikasi.resim(muayene.getTurIkon(), muayene.getIrkRenk(), 64), 0, 4, null);
                g2.drawImage(HekimAvatari.resim(muayene.getVeterinerId(), muayene.getVeterinerRenk(), 64), 44, 4, null);
                Illustrasyon.kalp(g2, 40, 0, 16, new Color(246, 166, 193, 220));
                g2.dispose();
            }
        };
        resim.setPreferredSize(new Dimension(112, 70));
        JLabel b = UiYardimci.baslik(mevcut == null ? muayene.getHayvanAdi() + "'in muayenesi nasıldı?"
                : "Değerlendirmenizi güncelleyin");
        JLabel a = new JLabel("Dr. " + muayene.getVeterinerAdi() + "  ·  "
                + muayene.getTarih().format(DateTimeFormatter.ofPattern("d MMMM yyyy", TR))
                + "  ·  Görüşleriniz bize yol gösterir.");
        a.setForeground(Tema.SOLUK);
        JPanel yazi = new JPanel(new GridLayout(2, 1, 0, 2));
        yazi.setOpaque(false);
        yazi.add(b);
        yazi.add(a);
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.add(resim, BorderLayout.WEST);
        p.add(yazi, BorderLayout.CENTER);
        return p;
    }

    private JComponent form() {
        YuvarlakPanel kart = new YuvarlakPanel(new GridBagLayout());
        kart.setBorder(BorderFactory.createEmptyBorder(14, 20, 16, 20));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 4);
        g.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < KATEGORILER.length; i++) {
            final int k = i;
            JLabel l = new JLabel(KATEGORILER[i]);
            l.setFont(Tema.KALIN);
            puanYazilari[i] = new JLabel("Seçiniz");
            puanYazilari[i].setForeground(Tema.SOLUK);
            puanlar[i] = new PatiPuan(28).etkilesimli(p -> puanYazilari[k].setText(puanAdi(p)));   // LAMBDA → IntConsumer
            g.gridy = i; g.gridx = 0; g.weightx = 0;
            kart.add(l, g);
            g.gridx = 1;
            kart.add(puanlar[i], g);
            g.gridx = 2; g.weightx = 1;
            kart.add(puanYazilari[i], g);
        }
        g.gridy = KATEGORILER.length; g.gridx = 0; g.gridwidth = 3; g.weightx = 1;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(14, 4, 4, 4);
        JLabel t = new JLabel("Kliniğimizi bir arkadaşınıza tavsiye etme olasılığınız nedir?  (0 = hiç, 10 = kesinlikle)");
        t.setFont(Tema.KALIN);
        kart.add(t, g);
        g.gridy++;
        g.insets = new Insets(4, 4, 4, 4);
        kart.add(tavsiye, g);

        g.gridy++;
        g.insets = new Insets(14, 4, 4, 4);
        JLabel y = new JLabel("Hekim hakkındaki yorumunuz (isteğe bağlı) · telefon, TC gibi kişisel bilgi yazmayın");
        y.setFont(Tema.KALIN);
        kart.add(y, g);
        g.gridy++;
        g.insets = new Insets(4, 4, 2, 4);
        txtYorum.setLineWrap(true);
        txtYorum.setWrapStyleWord(true);
        txtYorum.setFont(Tema.NORMAL.deriveFont(14f));
        txtYorum.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Tema.CIZGI, 1, true), Tema.bosluk(6)));
        kart.add(txtYorum, g);
        g.gridy++;
        lblKarakter.setFont(Tema.KUCUK);
        lblKarakter.setForeground(Tema.SOLUK);
        lblKarakter.setHorizontalAlignment(SwingConstants.RIGHT);
        kart.add(lblKarakter, g);
        txtYorum.getDocument().addDocumentListener(new DocumentListener() {   // kalan karakter sayacı
            public void insertUpdate(DocumentEvent e) { sayac(); }
            public void removeUpdate(DocumentEvent e) { sayac(); }
            public void changedUpdate(DocumentEvent e) { sayac(); }
        });
        sayac();
        g.gridy++;
        chkYayin.setOpaque(false);
        chkYayin.setFont(Tema.KUCUK);
        kart.add(chkYayin, g);
        g.gridy++; g.weighty = 1;
        JLabel gizlilik = new JLabel("<html>Anketiniz yalnızca bu muayene ile ilişkilendirilir. Teşhis ve tedavi bilgileriniz "
                + "değerlendirmeyle birlikte paylaşılmaz.</html>");
        gizlilik.setFont(Tema.KUCUK);
        gizlilik.setForeground(Tema.SOLUK);
        g.anchor = GridBagConstraints.SOUTHWEST;
        kart.add(gizlilik, g);
        return kart;
    }

    private void sayac() {
        int n = txtYorum.getText().length();
        lblKarakter.setText(n + " / " + Anket.YORUM_SINIRI);
        lblKarakter.setForeground(n > Anket.YORUM_SINIRI ? Tema.KIRMIZI : Tema.SOLUK);
    }

    private static String puanAdi(int p) {
        return switch (p) {
            case 1 -> "Hiç memnun değilim";
            case 2 -> "Memnun değilim";
            case 3 -> "İdare eder";
            case 4 -> "Memnunum";
            default -> "Çok memnunum!";
        };
    }

    private void gonder() {
        try {
            for (int i = 0; i < puanlar.length; i++) {
                if (puanlar[i].getSecilenPuan() == 0) {
                    throw new GecersizVeriException("Puan", "Lütfen \"" + KATEGORILER[i] + "\" için 1-5 pati seçin.");
                }
            }
            if (tavsiye.getSecili() < 0) throw new GecersizVeriException("Tavsiye", "Lütfen 0-10 arasında bir tavsiye puanı seçin.");
            if (txtYorum.getText().length() > Anket.YORUM_SINIRI) {
                throw new GecersizVeriException("Yorum", "Yorum en fazla " + Anket.YORUM_SINIRI + " karakter olabilir.");
            }
            Anket a = new Anket(muayene.getId(), puanlar[0].getSecilenPuan(), puanlar[1].getSecilenPuan(),
                    puanlar[2].getSecilenPuan(), puanlar[3].getSecilenPuan(), tavsiye.getSecili(),
                    txtYorum.getText(), chkYayin.isSelected());
            if (mevcut == null) {
                anketDao.kaydet(a, sahipId);
                UiYardimci.bilgi(this, "Teşekkür ederiz! " + muayene.getHayvanAdi() + " ve biz sizi bekliyoruz.");
            } else {
                anketDao.guncelle(mevcut.anketId(), a, sahipId);
                UiYardimci.bilgi(this, "Değerlendirmeniz güncellendi.");
            }
            kaydedildi = true;
            dispose();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** 0-10 arası 11 yuvarlak düğme; rengi kırmızıdan (eleştirmen) yeşile (destekçi) */
    private static class TavsiyeSecici extends JComponent {
        private int secili = -1;
        private int uzerinde = -1;

        TavsiyeSecici() {
            setPreferredSize(new Dimension(560, 62));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseAdapter f = new MouseAdapter() {
                @Override public void mouseMoved(MouseEvent e) { uzerinde = indeks(e.getX()); repaint(); }
                @Override public void mouseExited(MouseEvent e) { uzerinde = -1; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    int i = indeks(e.getX());
                    if (i >= 0) { secili = i; repaint(); }
                }
            };
            addMouseListener(f);
            addMouseMotionListener(f);
        }

        int getSecili() { return secili; }

        private int adim() { return Math.min(48, getWidth() / 11); }

        private int indeks(int x) {
            int i = x / adim();
            return i >= 0 && i <= 10 ? i : -1;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int a = adim(), d = a - 8;
            g2.setFont(Tema.KALIN.deriveFont(14f));
            for (int i = 0; i <= 10; i++) {
                Color renk = new Color(NpsGrubu.bul(i).getRenk());
                int x = i * a;
                boolean vurgu = i == secili || i == uzerinde;
                g2.setColor(i == secili ? renk : Tema.acik(renk, vurgu ? 0.35 : 0.7));
                g2.fillOval(x, 2, d, d);
                g2.setColor(i == secili ? Color.WHITE : Tema.koyu(renk, 0.35));
                String s = String.valueOf(i);
                g2.drawString(s, x + d / 2 - g2.getFontMetrics().stringWidth(s) / 2, 2 + d / 2 + 5);
            }
            g2.setFont(Tema.KUCUK);
            g2.setColor(Tema.SOLUK);
            g2.drawString("Hiç tavsiye etmem", 0, d + 16);
            String sag = "Kesinlikle tavsiye ederim";
            g2.drawString(sag, 11 * a - 8 - g2.getFontMetrics().stringWidth(sag), d + 16);
            g2.dispose();
        }
    }
}
