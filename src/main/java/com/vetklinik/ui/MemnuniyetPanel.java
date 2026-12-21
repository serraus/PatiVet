package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.model.AnketYorumu;
import com.vetklinik.model.Enumlar.NpsGrubu;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.ui.bilesen.BosDurum;
import com.vetklinik.ui.bilesen.GenislikTakipPaneli;
import com.vetklinik.ui.bilesen.YorumKarti;
import com.vetklinik.ui.grafik.CizgiGrafik;
import com.vetklinik.ui.grafik.CubukGrafik;
import com.vetklinik.ui.grafik.GrafikPaneli;
import com.vetklinik.ui.grafik.PastaGrafik;
import com.vetklinik.ui.grafik.YarimHalkaGrafik;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * MEMNUNİYET (sadece yönetici): hayvan sahiplerinin anket sonuçları.
 * Ortalama pati puanı, Net Tavsiye Skoru (NPS), kategori ve hekim bazında puanlar, aylık eğilim ve tüm yorumlar.
 */
public class MemnuniyetPanel extends Sayfa {

    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final Function<Double, String> PUAN = d -> String.format(TR, "%.1f", d);
    private static final Function<Double, String> ADET = d -> String.valueOf(d.intValue());

    private final AnketDao dao = new AnketDao();

    private final IstatistikKarti kartPuan =
            new IstatistikKarti("Ortalama puan (5 pati)", IkonFabrikasi.ikon("PATI", "#F2A65A", 44), Tema.LIMON);
    private final IstatistikKarti kartSayi =
            new IstatistikKarti("Değerlendirme", new MiniIkon(MiniIkon.Tip.ANKET, 40, Tema.koyu(Tema.LAVANTA, 0.3)), Tema.LAVANTA);
    private final IstatistikKarti kartNps =
            new IstatistikKarti("Net Tavsiye Skoru", new MiniIkon(MiniIkon.Tip.ODUL, 40, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartYanit =
            new IstatistikKarti("Yanıt oranı (90 gün)", IkonFabrikasi.ikon("KEDI", "#FFFFFF", 46), Tema.PEMBE);

    private final CubukGrafik kategoriGrafigi = new CubukGrafik("Kategorilere göre ortalama (5 üzerinden)", Tema.LIMON, PUAN);
    private final CubukGrafik hekimGrafigi = new CubukGrafik("Hekimlere göre puan (hekimin ilgisi)", Tema.GOK, PUAN);
    private final CizgiGrafik trendGrafigi = new CizgiGrafik("Aylık ortalama memnuniyet", "pati").renk(Tema.SEFTALI);
    private final PastaGrafik npsGrafigi = new PastaGrafik("Tavsiye grupları")
            .renkler(new Color(NpsGrubu.DESTEKCI.getRenk()), new Color(NpsGrubu.PASIF.getRenk()),
                    new Color(NpsGrubu.ELESTIRMEN.getRenk())).ortaYazi("yanıt");
    private final CubukGrafik dagilimGrafigi = new CubukGrafik("Genel puan dağılımı", Tema.PEMBE, ADET);
    private final YarimHalkaGrafik tavsiyeHalkasi = new YarimHalkaGrafik("Kliniği tavsiye edenler", Tema.NANE);

    private final GenislikTakipPaneli yorumListesi = new GenislikTakipPaneli(null);
    private final JScrollPane sp;

    public MemnuniyetPanel() {
        super("Memnuniyet", "Hayvan sahiplerinin muayene sonrası değerlendirmeleri · anketler online portaldan doldurulur");
        npsGrafigi.aciklamaEkle("NPS = destekçi % − eleştirmen %");
        dagilimGrafigi.aciklamaEkle("Kaç değerlendirme kaç pati verdi?");
        kategoriGrafigi.aciklamaEkle("En düşük kategori, ilk iyileştirilecek alandır");

        JPanel kartlar = new JPanel(new GridLayout(1, 4, 14, 0));
        kartlar.setOpaque(false);
        for (IstatistikKarti k : new IstatistikKarti[]{kartPuan, kartSayi, kartNps, kartYanit}) kartlar.add(k);

        GrafikPaneli[] grafikler = {kategoriGrafigi, hekimGrafigi, trendGrafigi, npsGrafigi, dagilimGrafigi, tavsiyeHalkasi};
        JPanel izgara = new JPanel(new GridLayout(3, 2, 16, 16));
        izgara.setOpaque(false);
        for (GrafikPaneli g : grafikler) {   // ÇOK BİÇİMLİLİK: farklı grafikler aynı tipte
            YuvarlakPanel k = new YuvarlakPanel(new BorderLayout());
            g.setPreferredSize(new Dimension(420, 270));
            k.add(g);
            izgara.add(k);
        }

        yorumListesi.setLayout(new BoxLayout(yorumListesi, BoxLayout.Y_AXIS));
        YuvarlakPanel yorumKart = new YuvarlakPanel(new BorderLayout(0, 10));
        JPanel yb = new JPanel(new BorderLayout());
        yb.setOpaque(false);
        yb.add(UiYardimci.altBaslik("Son yorumlar"), BorderLayout.WEST);
        JLabel not = new JLabel("Yönetici tüm yorumları görür; hekim profillerinde yalnızca yayın izni olanlar çıkar.");
        not.setFont(Tema.KUCUK);
        not.setForeground(Tema.SOLUK);
        yb.add(not, BorderLayout.EAST);
        yorumKart.add(yb, BorderLayout.NORTH);
        yorumKart.add(yorumListesi, BorderLayout.CENTER);

        GenislikTakipPaneli govde = new GenislikTakipPaneli(new BorderLayout(0, 16));
        govde.add(izgara, BorderLayout.NORTH);
        govde.add(yorumKart, BorderLayout.CENTER);
        sp = new JScrollPane(govde, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(24);

        icerik.add(kartlar, BorderLayout.NORTH);
        icerik.add(sp, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            PuanOzeti o = dao.klinikOzeti();
            kartPuan.setDeger(o.genelMetin() + (o.varMi() ? " / 5" : ""));
            kartSayi.setDeger(String.valueOf(o.sayi()));
            kartNps.setDeger(o.varMi() ? (o.nps() > 0 ? "+" : "") + o.nps() : "—");
            kartYanit.setDeger("%" + Math.round(dao.yanitOrani() * 100));

            Map<String, Double> kat = new LinkedHashMap<>();
            if (o.varMi()) {
                kat.put("Genel", o.genel());
                kat.put("Hekim", o.hekim());
                kat.put("Temizlik", o.temizlik());
                kat.put("Bekleme", o.bekleme());
            }
            kategoriGrafigi.setVeri(kat);
            hekimGrafigi.setVeri(dao.hekimBazinda());
            trendGrafigi.setVeri(dao.aylikTrend());
            Map<String, Double> nps = new LinkedHashMap<>();
            if (o.varMi()) {
                nps.put(NpsGrubu.DESTEKCI.toString(), (double) o.destekci());
                nps.put(NpsGrubu.PASIF.toString(), (double) o.pasif());
                nps.put(NpsGrubu.ELESTIRMEN.toString(), (double) o.elestirmen());
            }
            npsGrafigi.setVeri(nps);
            dagilimGrafigi.setVeri(o.varMi() ? dao.puanDagilimi() : new LinkedHashMap<>());
            if (o.varMi()) tavsiyeHalkasi.setOran(o.destekci() / (double) o.sayi(), "9-10 puan veren sahipler");

            yorumListesi.removeAll();
            List<AnketYorumu> yorumlar = dao.yorumlar(null, false, 30);
            if (yorumlar.isEmpty()) {
                BosDurum b = new BosDurum("Henüz yorum yok", "Sahipler portaldan değerlendirdikçe burada görünür.");
                b.setAlignmentX(LEFT_ALIGNMENT);
                yorumListesi.add(b);
            }
            for (AnketYorumu y : yorumlar) {
                JPanel satir = new JPanel(new BorderLayout(10, 0));
                satir.setOpaque(false);
                satir.add(new YorumKarti(y, true), BorderLayout.CENTER);
                Rozet r = y.gizli() ? new Rozet("Gizlendi", Tema.KIRMIZI)
                        : y.yayinIzni() ? new Rozet("Profilde yayında", Tema.NANE) : new Rozet("Sadece yönetici", Tema.SOLUK);
                // MODERASYON: uygunsuz yorum herkese açık listelerden kaldırılır (silinmez, puanı ortalamada kalır)
                YumusakButon mod = YumusakButon.ikincil(y.gizli() ? "Yayına al" : "Gizle");
                mod.setFont(Tema.KUCUK);
                mod.setToolTipText(y.gizli() ? "Yorum yeniden portalda ve hekim profilinde görünsün"
                        : "Yorum portalda ve hekim profilinde görünmesin");
                mod.addActionListener(e -> moderasyon(y));
                JPanel rk = new JPanel();
                rk.setLayout(new BoxLayout(rk, BoxLayout.Y_AXIS));
                rk.setOpaque(false);
                rk.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
                rk.setPreferredSize(new Dimension(140, 80));
                r.setAlignmentX(RIGHT_ALIGNMENT);
                mod.setAlignmentX(RIGHT_ALIGNMENT);
                rk.add(r);
                rk.add(Box.createVerticalStrut(8));
                if (y.yayinIzni() || y.gizli()) rk.add(mod);   // izinsiz yorum zaten yayında değil
                satir.add(rk, BorderLayout.EAST);
                satir.setAlignmentX(LEFT_ALIGNMENT);
                satir.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
                yorumListesi.add(satir);
                yorumListesi.add(Box.createVerticalStrut(8));
            }
            yorumListesi.revalidate();
            yorumListesi.repaint();
            SwingUtilities.invokeLater(() -> sp.getVerticalScrollBar().setValue(0));   // sayfa en üstten açılsın
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void moderasyon(AnketYorumu y) {
        String soru = y.gizli()
                ? y.sahipKisaAd() + " adlı sahibin yorumu yeniden yayına alınsın mı?"
                : y.sahipKisaAd() + " adlı sahibin yorumu portaldan ve hekim profilinden kaldırılsın mı?\n"
                  + "Yorum silinmez; puanı ortalamalarda kalır, sahip kendi sayfasında \"gizlendi\" olarak görür.";
        if (!UiYardimci.onay(this, soru)) return;
        try {
            dao.gizle(y.anketId(), !y.gizli());
            yenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }
}
