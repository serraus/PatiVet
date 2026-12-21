package com.vetklinik.ui;

import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.dao.RaporDao;
import com.vetklinik.model.IslemKaydi;
import com.vetklinik.model.Kullanici;
import com.vetklinik.ui.grafik.DolulukGrafik;
import com.vetklinik.ui.grafik.PastaGrafik;
import com.vetklinik.ui.grafik.YarimHalkaGrafik;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Yöneticinin ana sayfası: kliniğin genel işleyişi bir bakışta */
public class YoneticiPanosu extends PanoPanel {

    private final HayvanDao hayvanDao = new HayvanDao();
    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final RaporDao raporDao = new RaporDao();
    private final GunlukDao gunlukDao = new GunlukDao();

    private final IstatistikKarti kartHasta =
            new IstatistikKarti("Kayıtlı hasta", IkonFabrikasi.ikon("KEDI", "#FFFFFF", 52), Tema.LAVANTA);
    private final IstatistikKarti kartBugun =
            new IstatistikKarti("Bugünkü randevu", IkonFabrikasi.ikon("KOPEK", "#E8B54D", 52), Tema.SEFTALI);
    private final IstatistikKarti kartCiro =
            new IstatistikKarti("Bu ayın cirosu", new MiniIkon(MiniIkon.Tip.RAPOR, 42, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartOnline =
            new IstatistikKarti("Online bekleyen", IkonFabrikasi.ikon("TAVSAN", "#F3E4D2", 52), Tema.PEMBE);

    private final DolulukGrafik doluluk = new DolulukGrafik("Hekimlerin bugünkü doluluğu");
    private final YarimHalkaGrafik klinikDoluluk = new YarimHalkaGrafik("Klinik doluluğu", Tema.SEFTALI);
    private final PastaGrafik turGrafigi = new PastaGrafik("Türlere göre hastalar");
    private final DefaultListModel<IslemKaydi> gunlukModel = new DefaultListModel<>();

    public YoneticiPanosu(Kullanici k) {
        super(k, "Kliniğin genel işleyişi: ekip, doluluk ve son hareketler.");
        doluluk.aciklamaEkle("Dolu saat / çalışma saati");
        klinikDoluluk.aciklamaEkle("Bugün tüm hekimler");

        JList<IslemKaydi> gunlukListe = new JList<>(gunlukModel);
        gunlukListe.setCellRenderer(new GunlukHucresi());

        JPanel ust = new JPanel(new BorderLayout(16, 0));
        ust.setOpaque(false);
        ust.add(kart(null, doluluk), BorderLayout.CENTER);
        JComponent halka = kart(null, klinikDoluluk);
        halka.setPreferredSize(new Dimension(290, 0));
        ust.add(halka, BorderLayout.EAST);

        JPanel alt = new JPanel(new GridLayout(1, 2, 16, 0));
        alt.setOpaque(false);
        alt.add(kart("Son işlemler", sade(gunlukListe)));
        alt.add(kart(null, turGrafigi));

        JPanel orta = new JPanel(new GridLayout(2, 1, 0, 16));
        orta.setOpaque(false);
        orta.add(ust);
        orta.add(alt);

        icerik.add(kartSirasi(kartHasta, kartBugun, kartCiro, kartOnline), BorderLayout.NORTH);
        icerik.add(orta, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            kartHasta.setDeger(String.valueOf(hayvanDao.sayi()));
            kartBugun.setDeger(String.valueOf(muayeneDao.sayi(LocalDate.now())));
            kartCiro.setDeger(UiYardimci.para(raporDao.buAyCiro()));
            kartOnline.setDeger(String.valueOf(raporDao.bekleyenOnlineSayisi()));

            List<RaporDao.Doluluk> d = raporDao.hekimDoluluklari(LocalDate.now());
            doluluk.setSatirlar(d);
            int dolu = d.stream().mapToInt(RaporDao.Doluluk::dolu).sum();            // STREAM + method reference
            int toplam = d.stream().mapToInt(RaporDao.Doluluk::toplam).sum();
            klinikDoluluk.setOran(toplam == 0 ? 0 : (double) dolu / toplam, dolu + " / " + toplam + " saat dolu");
            turGrafigi.setVeri(hayvanDao.turDagilimi());

            gunlukModel.clear();
            gunlukDao.son(30).forEach(gunlukModel::addElement);
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** İşlem günlüğü satırı: saat + kişi + işlem */
    static class GunlukHucresi extends JPanel implements ListCellRenderer<IslemKaydi> {
        private final JLabel saat = new JLabel();
        private final JLabel kim = new JLabel();
        private final JLabel ne = new JLabel();

        GunlukHucresi() {
            super(new BorderLayout(10, 0));
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.CIZGI),
                    BorderFactory.createEmptyBorder(6, 6, 6, 6)));
            saat.setFont(Tema.KALIN);
            saat.setForeground(Tema.NANE_KOYU);
            saat.setPreferredSize(new Dimension(84, 10));
            kim.setFont(Tema.KALIN.deriveFont(12f));
            ne.setForeground(Tema.SOLUK);
            JPanel orta = new JPanel(new GridLayout(2, 1));
            orta.setOpaque(false);
            orta.add(kim);
            orta.add(ne);
            add(saat, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends IslemKaydi> l, IslemKaydi k, int i,
                                                      boolean sec, boolean odak) {
            String z = k.zaman();
            boolean bugun = z.startsWith(LocalDate.now().toString());
            saat.setText(bugun ? z.substring(11, 16) : z.substring(8, 10) + "." + z.substring(5, 7) + " " + z.substring(11, 16));
            kim.setText(k.kullanici());
            kim.setForeground("Online Portal".equals(k.kullanici()) ? Tema.koyu(Tema.PEMBE, 0.35) : Tema.METIN);
            ne.setText(k.islem());
            setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : Tema.KART);
            return this;
        }
    }
}
