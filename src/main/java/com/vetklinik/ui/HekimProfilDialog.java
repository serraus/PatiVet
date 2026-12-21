package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.model.AnketYorumu;
import com.vetklinik.model.Basari;
import com.vetklinik.model.Enumlar.BasariTuru;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.bilesen.BasariZamanCizelgesi;
import com.vetklinik.ui.bilesen.GenislikTakipPaneli;
import com.vetklinik.ui.bilesen.PatiPuan;
import com.vetklinik.ui.bilesen.YorumKarti;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * HEKİM PROFİLİ: özgeçmiş, başarılar zaman çizelgesi, memnuniyet puanı ve hasta sahiplerinin yorumları.
 * Portaldaki "Hekimlerimiz" sayfasından, hekim panosundan ve yönetim ekranından açılır.
 * Yorumlar yalnızca sahibin yayın izni verdikleridir ve sahip adı maskelidir.
 */
public class HekimProfilDialog extends JDialog {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private HekimProfilDialog(Window sahip, Veteriner v, List<Basari> basarilar, PuanOzeti puan, List<AnketYorumu> yorumlar) {
        super(sahip, v.getKisaAd() + " · Hekim profili", ModalityType.APPLICATION_MODAL);
        JPanel kok = new JPanel(new BorderLayout(18, 0));
        kok.setBackground(Tema.ARKA_PLAN);
        kok.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        kok.add(solKart(v, basarilar, puan), BorderLayout.WEST);
        kok.add(sagTaraf(v, basarilar, yorumlar), BorderLayout.CENTER);

        YumusakButon kapat = YumusakButon.ikincil("Kapat");
        kapat.addActionListener(e -> dispose());
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        alt.setOpaque(false);
        alt.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        alt.add(kapat);
        kok.add(alt, BorderLayout.SOUTH);
        setContentPane(kok);
        setSize(1180, 720);
        setLocationRelativeTo(sahip);
    }

    /** STATİK FABRİKA: verileri DAO'lardan toplar, pencereyi açar */
    public static void goster(Component ust, int veterinerId) {
        Window w = ust instanceof Window ? (Window) ust : SwingUtilities.getWindowAncestor(ust);
        try {
            VeterinerDao vd = new VeterinerDao();
            AnketDao ad = new AnketDao();
            Veteriner v = vd.bul(veterinerId).orElseThrow();
            new HekimProfilDialog(w, v, vd.basarilar(veterinerId), ad.hekimOzeti(veterinerId),
                    ad.yorumlar(veterinerId, true, 4)).setVisible(true);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(ust, e);
        }
    }

    // ------------------------------------------------------------------ sol: kimlik kartı + puan

    private JComponent solKart(Veteriner v, List<Basari> basarilar, PuanOzeti puan) {
        Color renk = Tema.renk(v.getRenk(), Tema.NANE);
        JComponent ust = new JComponent() {   // pastel tepe + konfeti patiler + avatar
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Tema.antialias(g2);
                int w = getWidth();
                g2.setColor(Tema.acik(renk, 0.6));
                g2.fillRoundRect(0, 0, w, 96, 22, 22);
                for (int i = 0; i < 6; i++) {
                    Illustrasyon.patiIzi(g2, 20 + i * 42, 22 + (i % 2) * 34, 14, -20 + i * 15, new Color(255, 255, 255, 120));
                }
                g2.setColor(Color.WHITE);
                g2.fillOval(w / 2 - 62, 34, 124, 124);
                HekimAvatari.ciz(g2, w / 2.0 - 56, 40, 112, v.getId(), renk);
                g2.dispose();
            }
        };
        ust.setPreferredSize(new Dimension(280, 166));

        JLabel ad = new JLabel(v.getKisaAd(), SwingConstants.CENTER);
        ad.setFont(Tema.BASLIK.deriveFont(20f));
        ad.setForeground(Tema.METIN);
        Rozet uzmanlik = new Rozet(v.getUzmanlik() == null ? "Veteriner Hekim" : v.getUzmanlik(), renk);
        JPanel rozetSatiri = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        rozetSatiri.setOpaque(false);
        rozetSatiri.add(uzmanlik);

        // Başarı türlerine göre sayım: EnumMap
        Map<BasariTuru, Integer> say = new EnumMap<>(BasariTuru.class);
        basarilar.forEach(b -> say.merge(b.tur(), 1, Integer::sum));

        JPanel bilgiler = new JPanel(new GridLayout(0, 1, 0, 6));
        bilgiler.setOpaque(false);
        bilgiler.add(bilgi("Deneyim", v.getBaslamaYili() == null ? "—" : v.getDeneyimYili() + " yıl (" + v.getBaslamaYili() + "'den beri)"));
        bilgiler.add(bilgi("Mezuniyet", v.getMezunOkul() == null || v.getMezunOkul().isBlank() ? "—" : v.getMezunOkul()));
        bilgiler.add(bilgi("Muayene ücreti", UiYardimci.para(v.getMuayeneUcreti())));
        bilgiler.add(bilgi("Ödül / sertifika", say.getOrDefault(BasariTuru.ODUL, 0) + " ödül · "
                + say.getOrDefault(BasariTuru.SERTIFIKA, 0) + " sertifika"));

        JPanel puanKutusu = puanKutusu(puan);

        JPanel orta = new JPanel();
        orta.setLayout(new BoxLayout(orta, BoxLayout.Y_AXIS));
        orta.setOpaque(false);
        for (JComponent c : new JComponent[]{ad, rozetSatiri, bilgiler, puanKutusu}) {
            c.setAlignmentX(CENTER_ALIGNMENT);
            orta.add(c);
            orta.add(Box.createVerticalStrut(10));
        }
        ad.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 8));
        kart.setPreferredSize(new Dimension(312, 0));
        kart.add(ust, BorderLayout.NORTH);
        kart.add(orta, BorderLayout.CENTER);
        return kart;
    }

    private static JComponent bilgi(String baslik, String deger) {
        JLabel l = new JLabel("<html><span style='color:#9A8C80'>" + baslik + "</span><br><b>" + deger + "</b></html>");
        l.setFont(Tema.NORMAL);
        l.setForeground(Tema.METIN);
        return l;
    }

    private static JPanel puanKutusu(PuanOzeti p) {
        YuvarlakPanel k = new YuvarlakPanel(new BorderLayout(0, 6), new Color(0xFFF4E6), 18);
        k.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        k.setMaximumSize(new Dimension(Integer.MAX_VALUE, 150));
        if (!p.varMi()) {
            JLabel l = new JLabel("Henüz değerlendirme yok", SwingConstants.CENTER);
            l.setForeground(Tema.SOLUK);
            k.add(l);
            return k;
        }
        JLabel sayi = new JLabel(p.genelMetin());
        sayi.setFont(Tema.DEV.deriveFont(34f));
        sayi.setForeground(Tema.METIN);
        PatiPuan pati = new PatiPuan(20);
        pati.setPuan(p.genel());
        JLabel adet = new JLabel(p.sayi() + " değerlendirme");
        JLabel tavsiye = new JLabel("%" + Math.round(p.destekci() * 100.0 / p.sayi()) + " kliniği tavsiye ediyor");
        for (JLabel l : new JLabel[]{adet, tavsiye}) {
            l.setFont(Tema.KUCUK);
            l.setForeground(Tema.SOLUK);
        }
        JPanel sag = new JPanel(new GridLayout(3, 1));
        sag.setOpaque(false);
        sag.add(pati);
        sag.add(adet);
        sag.add(tavsiye);
        JPanel ust = new JPanel(new BorderLayout(10, 0));
        ust.setOpaque(false);
        ust.add(sayi, BorderLayout.WEST);
        ust.add(sag, BorderLayout.CENTER);
        k.add(ust, BorderLayout.NORTH);
        k.add(new KategoriCubuklari(new String[]{"Hekimin ilgisi", "Temizlik", "Bekleme süresi"},
                new double[]{p.hekim(), p.temizlik(), p.bekleme()}), BorderLayout.CENTER);
        return k;
    }

    /** 5 üzerinden puanları ince, yuvarlak çubuklarla gösterir */
    static class KategoriCubuklari extends JComponent {
        private final String[] adlar;
        private final double[] degerler;

        KategoriCubuklari(String[] adlar, double[] degerler) {
            this.adlar = adlar;
            this.degerler = degerler;
            setPreferredSize(new Dimension(240, adlar.length * 20));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            g2.setFont(Tema.KUCUK);
            int etiketW = 96, w = getWidth() - etiketW - 30;
            for (int i = 0; i < adlar.length; i++) {
                int y = i * 20;
                g2.setColor(Tema.SOLUK);
                g2.drawString(adlar[i], 0, y + 12);
                g2.setColor(new Color(0xEFE4DA));
                g2.fillRoundRect(etiketW, y + 5, w, 8, 8, 8);
                Color c = degerler[i] >= 4.3 ? Tema.NANE_KOYU : degerler[i] >= 3.5 ? new Color(0xF2A65A) : Tema.KIRMIZI;
                g2.setColor(c);
                g2.fillRoundRect(etiketW, y + 5, (int) (w * degerler[i] / 5.0), 8, 8, 8);
                g2.setColor(Tema.METIN);
                g2.drawString(String.format(TR, "%.1f", degerler[i]), etiketW + w + 6, y + 13);
            }
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ sağ: hakkında + başarılar + yorumlar

    private JComponent sagTaraf(Veteriner v, List<Basari> basarilar, List<AnketYorumu> yorumlar) {
        JTextArea hakkinda = new JTextArea(v.getOzgecmis() == null || v.getOzgecmis().isBlank()
                ? "Özgeçmiş henüz eklenmedi." : v.getOzgecmis());
        hakkinda.setLineWrap(true);
        hakkinda.setWrapStyleWord(true);
        hakkinda.setEditable(false);
        hakkinda.setFocusable(false);
        hakkinda.setOpaque(false);
        hakkinda.setFont(Tema.NORMAL.deriveFont(13.5f));
        hakkinda.setForeground(Tema.METIN);
        hakkinda.setRows(4);
        YuvarlakPanel hakKart = new YuvarlakPanel(new BorderLayout(0, 6));
        hakKart.add(UiYardimci.altBaslik("Hakkında"), BorderLayout.NORTH);
        hakKart.add(hakkinda, BorderLayout.CENTER);

        BasariZamanCizelgesi zc = new BasariZamanCizelgesi();
        zc.setBasarilar(basarilar);
        JScrollPane zs = new JScrollPane(zc);
        zs.setBorder(null);
        zs.setOpaque(false);
        zs.getViewport().setOpaque(false);
        YuvarlakPanel basKart = new YuvarlakPanel(new BorderLayout(0, 6));
        basKart.add(UiYardimci.altBaslik("Başarılar, eğitimler ve sertifikalar"), BorderLayout.NORTH);
        basKart.add(zs, BorderLayout.CENTER);

        GenislikTakipPaneli yorumListe = new GenislikTakipPaneli(null);
        yorumListe.setLayout(new BoxLayout(yorumListe, BoxLayout.Y_AXIS));
        if (yorumlar.isEmpty()) {
            JLabel l = new JLabel("Yayınlanmış yorum henüz yok.");
            l.setForeground(Tema.SOLUK);
            yorumListe.add(l);
        }
        for (AnketYorumu y : yorumlar) {
            yorumListe.add(new YorumKarti(y, false));
            yorumListe.add(Box.createVerticalStrut(8));
        }
        JScrollPane ys = new JScrollPane(yorumListe);
        ys.setBorder(null);
        ys.setOpaque(false);
        ys.getViewport().setOpaque(false);
        ys.getVerticalScrollBar().setUnitIncrement(16);
        YuvarlakPanel yorumKart = new YuvarlakPanel(new BorderLayout(0, 6));
        JLabel yb = UiYardimci.altBaslik("Hasta sahiplerinin yorumları");
        JLabel gizlilik = new JLabel("Yalnızca yayın izni verilen yorumlar · isimler kısaltılmıştır");
        gizlilik.setFont(Tema.KUCUK);
        gizlilik.setForeground(Tema.SOLUK);
        JPanel ybs = new JPanel(new BorderLayout(0, 2));
        ybs.setOpaque(false);
        ybs.add(yb, BorderLayout.NORTH);
        ybs.add(gizlilik, BorderLayout.SOUTH);
        yorumKart.add(ybs, BorderLayout.NORTH);
        yorumKart.add(ys, BorderLayout.CENTER);

        yorumKart.setPreferredSize(new Dimension(360, 0));
        JPanel alt = new JPanel(new BorderLayout(16, 0));
        alt.setOpaque(false);
        alt.add(basKart, BorderLayout.CENTER);
        alt.add(yorumKart, BorderLayout.EAST);

        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setOpaque(false);
        p.add(hakKart, BorderLayout.NORTH);
        p.add(alt, BorderLayout.CENTER);
        return p;
    }
}
