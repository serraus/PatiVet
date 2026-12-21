package com.vetklinik.ui;

import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.RaporDao;
import com.vetklinik.ui.grafik.CizgiGrafik;
import com.vetklinik.ui.grafik.CubukGrafik;
import com.vetklinik.ui.grafik.DolulukGrafik;
import com.vetklinik.ui.grafik.GrafikPaneli;
import com.vetklinik.ui.grafik.IsiHaritasi;
import com.vetklinik.ui.grafik.PastaGrafik;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.function.Function;

/** GENEL DURUM RAPORLARI (sadece yönetici): ciro, yoğunluk, hekim performansı, hasta dağılımları */
public class RaporPanel extends Sayfa {

    private final RaporDao raporDao = new RaporDao();
    private final HayvanDao hayvanDao = new HayvanDao();

    private final IstatistikKarti kartCiro =
            new IstatistikKarti("Bu ayın cirosu", new MiniIkon(MiniIkon.Tip.RAPOR, 40, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartMuayene =
            new IstatistikKarti("Bu ay muayene", new MiniIkon(MiniIkon.Tip.MUAYENE, 40, Tema.koyu(Tema.SEFTALI, 0.3)), Tema.SEFTALI);
    private final IstatistikKarti kartOrtalama =
            new IstatistikKarti("Ortalama ücret", IkonFabrikasi.ikon("HAMSTER", "#E8B872", 46), Tema.LIMON);
    private final IstatistikKarti kartOnline =
            new IstatistikKarti("Bekleyen online", IkonFabrikasi.ikon("TAVSAN", "#F3E4D2", 46), Tema.PEMBE);
    private final IstatistikKarti kartIptal =
            new IstatistikKarti("İptal oranı", IkonFabrikasi.ikon("KEDI", "#A3A3A3", 46), Tema.LAVANTA);

    /** Bin TL kısaltması (lambda olarak tekrar kullanılır) */
    private static final Function<Double, String> PARA =
            d -> d >= 1000 ? String.format("%.1f bin", d / 1000).replace('.', ',') : String.valueOf(d.intValue());
    private static final Function<Double, String> ADET = d -> String.valueOf(d.intValue());

    // ÇOK BİÇİMLİLİK: hepsi GrafikPaneli türünde bir diziye konur
    private final CubukGrafik gelirGrafigi = new CubukGrafik("Son 6 ayın geliri (TL)", Tema.NANE, PARA, true);
    private final CizgiGrafik muayeneGrafigi = new CizgiGrafik("Aylık tamamlanan muayene", "").renk(Tema.LAVANTA);
    private final PastaGrafik turGrafigi = new PastaGrafik("Türlere göre hastalar");
    private final PastaGrafik saglikGrafigi = new PastaGrafik("Hastaların sağlık durumu")
            .renkler(new Color(0x8FD19E), new Color(0x9CC9F0), new Color(0xFFCB77), new Color(0xF4846E)).ortaYazi("hasta");
    private final IsiHaritasi yogunluk = new IsiHaritasi("Klinik en çok ne zaman yoğun?");
    private final DolulukGrafik doluluk = new DolulukGrafik("Hekimlerin bugünkü doluluğu");
    private final CubukGrafik veterinerGrafigi = new CubukGrafik("Hekim başına tamamlanan muayene", Tema.GOK, ADET);
    private final CubukGrafik turGeliri = new CubukGrafik("Tür bazında gelir (TL)", Tema.SEFTALI, PARA);
    private final PastaGrafik kaynakGrafigi = new PastaGrafik("Randevu nereden geliyor?")
            .renkler(new Color(0x9CC9F0), new Color(0xF6A6C1)).ortaYazi("randevu");
    private final CubukGrafik teshisGrafigi = new CubukGrafik("En sık teşhisler", Tema.PEMBE, ADET);

    public RaporPanel() {
        super("Raporlar", "Kliniğin genel durumu · grafiklerin üzerine gelince ayrıntı görünür");
        yogunluk.aciklamaEkle("Gün ve saate göre randevu sayısı (iptaller hariç)");
        kaynakGrafigi.aciklamaEkle("Klinik masası mı, şifresiz online portal mı?");
        doluluk.aciklamaEkle("Dolu saat / çalışma saati");
        gelirGrafigi.aciklamaEkle("Tamamlanan muayenelerin ücreti");

        JPanel kartlar = new JPanel(new GridLayout(1, 5, 14, 0));
        kartlar.setOpaque(false);
        for (IstatistikKarti k : new IstatistikKarti[]{kartCiro, kartMuayene, kartOrtalama, kartOnline, kartIptal}) {
            kartlar.add(k);
        }

        GrafikPaneli[][] satirlar = {
            {gelirGrafigi, muayeneGrafigi},
            {yogunluk, doluluk},
            {turGrafigi, saglikGrafigi},
            {veterinerGrafigi, kaynakGrafigi},
            {turGeliri, teshisGrafigi},
        };
        JPanel grafikler = new GenisPanel();
        grafikler.setLayout(new GridLayout(satirlar.length, 2, 16, 16));
        grafikler.setOpaque(false);
        for (GrafikPaneli[] satir : satirlar) {
            for (GrafikPaneli g : satir) {
                YuvarlakPanel k = new YuvarlakPanel(new BorderLayout());
                g.setPreferredSize(new Dimension(420, 290));
                k.add(g);
                grafikler.add(k);
            }
        }
        JScrollPane sp = new JScrollPane(grafikler, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(24);

        icerik.add(kartlar, BorderLayout.NORTH);
        icerik.add(sp, BorderLayout.CENTER);
    }

    /** Scrollable: genişlik pencereye uyar, sadece dikey kayar */
    private static class GenisPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    @Override
    public void yenile() {
        try {
            kartCiro.setDeger(UiYardimci.para(raporDao.buAyCiro()));
            kartMuayene.setDeger(String.valueOf(raporDao.buAyMuayene()));
            kartOrtalama.setDeger(UiYardimci.para(raporDao.ortalamaUcret()));
            kartOnline.setDeger(String.valueOf(raporDao.bekleyenOnlineSayisi()));
            kartIptal.setDeger("%" + Math.round(raporDao.iptalOrani()));
            gelirGrafigi.setVeri(raporDao.aylikGelir(6));
            muayeneGrafigi.setVeri(raporDao.aylikMuayeneSayisi(6));
            turGrafigi.setVeri(hayvanDao.turDagilimi());
            saglikGrafigi.setVeri(raporDao.saglikDagilimi());
            yogunluk.setMatris(raporDao.saatYogunlugu());
            doluluk.setSatirlar(raporDao.hekimDoluluklari(LocalDate.now()));
            veterinerGrafigi.setVeri(raporDao.veterinerMuayeneSayilari());
            turGeliri.setVeri(raporDao.turBazindaGelir());
            kaynakGrafigi.setVeri(raporDao.kaynakDagilimi());
            teshisGrafigi.setVeri(raporDao.enSikTeshisler());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }
}
