package com.vetklinik.ui;

import com.vetklinik.dao.AnketDao;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.ui.bilesen.PatiPuan;

import com.vetklinik.dao.HayvanDao;
import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.dao.MusaitlikDao;
import com.vetklinik.dao.VeterinerDao;
import com.vetklinik.model.CalismaSaati;
import com.vetklinik.model.Enumlar.MuayeneDurum;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Izin;
import com.vetklinik.model.Kullanici;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.bilesen.BosDurum;
import com.vetklinik.ui.grafik.HaftalikPlanGrafik;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.FotoUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Veteriner hekimin ana sayfası: sıradaki hasta, bugünkü hastalarım, takipteki hastalar, haftalık planım */
public class HekimPanosu extends PanoPanel {

    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final HayvanDao hayvanDao = new HayvanDao();
    private final MusaitlikDao musaitlikDao = new MusaitlikDao();
    private final int hekimId;

    private final IstatistikKarti kartBugun =
            new IstatistikKarti("Bugünkü hastalarım", IkonFabrikasi.ikon("KOPEK", "#E8B54D", 52), Tema.SEFTALI);
    private final IstatistikKarti kartBekleyen =
            new IstatistikKarti("Sırada bekleyen", IkonFabrikasi.ikon("KEDI", "#FFFFFF", 52), Tema.LAVANTA);
    private final IstatistikKarti kartAy =
            new IstatistikKarti("Bu ay muayene ettiğim", new MiniIkon(MiniIkon.Tip.MUAYENE, 44, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartTakip =
            new IstatistikKarti("Takipteki hastam", new MiniIkon(MiniIkon.Tip.MUAYENE, 44, Tema.KIRMIZI), Tema.PEMBE);

    private final AnketDao anketDao = new AnketDao();
    private final PatiPuan puanPati = new PatiPuan(15);
    private final JLabel lblPuan = new JLabel();

    private final SiradakiHasta siradaki = new SiradakiHasta();
    private final DefaultListModel<Muayene> bugunModel = new DefaultListModel<>();
    private final DefaultListModel<Hayvan> takipModel = new DefaultListModel<>();
    private final JPanel bugunKap, takipKap;
    private final HaftalikPlanGrafik plan = new HaftalikPlanGrafik("Bu haftaki çalışma saatlerim");

    public HekimPanosu(Kullanici k) {
        super(k, "Muayene ve hasta takibi: bugünkü hastaların ve takipteki dostların.");
        this.hekimId = k.getVeterinerId() == null ? 0 : k.getVeterinerId();

        JList<Muayene> bugunListe = new JList<>(bugunModel);
        bugunListe.setCellRenderer(new Hucreler.MuayeneHucresi());
        bugunKap = bosVeyaListe(bugunListe, new BosDurum("Bugün randevun yok", "Biraz dinlenme zamanı."));

        JList<Hayvan> takipListe = new JList<>(takipModel);
        takipListe.setCellRenderer(new Hucreler.HayvanHucresi());
        takipKap = bosVeyaListe(takipListe, new BosDurum("Takipte hasta yok", "Herkes sağlıklı!"));

        JPanel sol = new JPanel(new BorderLayout(0, 16));
        sol.setOpaque(false);
        sol.add(siradaki, BorderLayout.NORTH);
        sol.add(kart("Bugünkü hastalarım", bugunKap), BorderLayout.CENTER);

        JPanel sag = new JPanel(new GridLayout(2, 1, 0, 16));
        sag.setOpaque(false);
        sag.add(kart("Takipteki hastalarım", takipKap));
        sag.add(kart(null, plan));

        JPanel alt = new JPanel(new GridLayout(1, 2, 16, 0));
        alt.setOpaque(false);
        alt.add(sol);
        alt.add(sag);

        // Memnuniyet puanım: hasta sahiplerinin anketlerinden (başlığın sağında, pati puanı)
        lblPuan.setFont(Tema.KALIN);
        lblPuan.setForeground(Tema.METIN);
        JPanel puanKutusu = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        puanKutusu.setOpaque(false);
        puanKutusu.setToolTipText("Hasta sahiplerinin memnuniyet anketlerinden");
        puanKutusu.add(puanPati);
        puanKutusu.add(lblPuan);
        YumusakButon profil = YumusakButon.ikincil("Profilim ve yorumlar");
        profil.addActionListener(e -> HekimProfilDialog.goster(this, hekimId));
        ustEkle(puanKutusu);
        ustEkle(profil);
        icerik.add(kartSirasi(kartBugun, kartBekleyen, kartAy, kartTakip), BorderLayout.NORTH);
        icerik.add(alt, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            List<Muayene> bugun = muayeneDao.listele(LocalDate.now(), hekimId);
            Collections.sort(bugun);
            bugunModel.clear();
            bugun.forEach(bugunModel::addElement);
            goster(bugunKap, bugun.isEmpty());
            kartBugun.setDeger(String.valueOf(bugun.stream().filter(m -> m.getDurum() != MuayeneDurum.IPTAL).count()));

            Optional<Muayene> sonraki = bugun.stream().filter(m -> m.getDurum() == MuayeneDurum.BEKLIYOR).findFirst();
            kartBekleyen.setDeger(String.valueOf(bugun.stream().filter(m -> m.getDurum() == MuayeneDurum.BEKLIYOR).count()));
            siradaki.goster(sonraki.orElse(null));

            YearMonth buAy = YearMonth.now();
            kartAy.setDeger(String.valueOf(muayeneDao.hekiminMuayeneleri(hekimId).stream()
                    .filter(m -> m.getDurum() == MuayeneDurum.TAMAMLANDI && YearMonth.from(m.getTarih()).equals(buAy))
                    .count()));

            List<Hayvan> takip = hayvanDao.hekiminTakiptekileri(hekimId);
            takipModel.clear();
            takip.forEach(takipModel::addElement);
            goster(takipKap, takip.isEmpty());
            kartTakip.setDeger(String.valueOf(takip.size()));
            PuanOzeti puan = anketDao.hekimOzeti(hekimId);
            puanPati.setPuan(puan.genel());
            lblPuan.setText(puan.varMi() ? puan.genelMetin() + " (" + puan.sayi() + " değerlendirme)" : "Henüz değerlendirme yok");

            Optional<Veteriner> ben = new VeterinerDao().bul(hekimId);
            if (ben.isPresent()) {
                Map<DayOfWeek, CalismaSaati> p = musaitlikDao.haftalikPlan(hekimId);
                Set<String> izin = new HashSet<>();
                LocalDate pazartesi = LocalDate.now().with(DayOfWeek.MONDAY);
                for (Izin i : musaitlikDao.izinler()) {
                    if (i.veterinerId() == hekimId && !i.tarih().isBefore(pazartesi) && i.tarih().isBefore(pazartesi.plusDays(7))) {
                        izin.add(hekimId + "|" + i.tarih().getDayOfWeek());
                    }
                }
                plan.setVeri(List.of(ben.get()), Map.of(hekimId, p), izin);
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void muayeneyeBasla(Muayene m) {
        try {
            Hayvan h = hayvanDao.bul(m.getHayvanId()).orElseThrow(() -> new SQLException("Hasta bulunamadı"));
            MuayeneDialog d = new MuayeneDialog(SwingUtilities.getWindowAncestor(this), m, h, false);
            d.setVisible(true);
            if (d.isKaydedildi()) yenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** "Sıradaki hasta" kartı: büyük hayvan resmi, bilgiler ve "Muayeneye başla" butonu */
    private class SiradakiHasta extends YuvarlakPanel {   // İÇ SINIF (dış sınıfın metodunu çağırır)
        private final JLabel resim = new JLabel();
        private final JLabel ad = new JLabel();
        private final JLabel detay = new JLabel();
        private final JLabel sikayet = new JLabel();
        private final Rozet saat = new Rozet("", Tema.NANE);
        private final YumusakButon btn = new YumusakButon("Muayeneye başla", Tema.NANE_KOYU);
        private final JPanel dolu = new JPanel(new BorderLayout(16, 0));
        private Muayene muayene;

        SiradakiHasta() {
            super(new CardLayout(), Tema.acik(Tema.NANE, 0.72), 24);
            setPreferredSize(new Dimension(0, 150));
            ad.setFont(Tema.BASLIK);
            ad.setForeground(Tema.METIN);
            detay.setForeground(Tema.koyu(Tema.NANE_KOYU, 0.3));
            sikayet.setFont(Tema.KALIN);
            sikayet.setForeground(Tema.METIN);
            JLabel ust = new JLabel("SIRADAKİ HASTA");
            ust.setFont(Tema.KALIN.deriveFont(11f));
            ust.setForeground(Tema.NANE_KOYU);
            JPanel satir = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            satir.setOpaque(false);
            satir.add(ust);
            satir.add(Box.createHorizontalStrut(10));
            satir.add(saat);
            JPanel yazi = new JPanel(new GridLayout(4, 1, 0, 2));
            yazi.setOpaque(false);
            yazi.add(satir);
            yazi.add(ad);
            yazi.add(detay);
            yazi.add(sikayet);
            JPanel btnKap = new JPanel(new GridBagLayout());
            btnKap.setOpaque(false);
            btnKap.add(btn);
            btn.addActionListener(e -> { if (muayene != null) muayeneyeBasla(muayene); });
            dolu.setOpaque(false);
            dolu.add(resim, BorderLayout.WEST);
            dolu.add(yazi, BorderLayout.CENTER);
            dolu.add(btnKap, BorderLayout.EAST);
            add(dolu, "dolu");
            add(new BosKart(), "bos");
        }

        void goster(Muayene m) {
            this.muayene = m;
            CardLayout cl = (CardLayout) getLayout();
            if (m == null) {
                cl.show(this, "bos");
                return;
            }
            Optional<Hayvan> h;
            try {
                h = hayvanDao.bul(m.getHayvanId());
            } catch (SQLException e) {
                h = Optional.empty();
            }
            BufferedImage foto = h.map(x -> FotoUtil.yuvarlakResim(x.getFotoYolu(), 108)).orElse(null);
            resim.setIcon(new ImageIcon(foto != null ? foto : IkonFabrikasi.resim(m.getTurIkon(), m.getIrkRenk(), 108)));
            ad.setText(m.getHayvanAdi());
            detay.setText(h.map(x -> x.getIrkAdi() + " · " + x.getYasMetni() + " · " + x.getKilo() + " kg").orElse(""));
            sikayet.setText("<html>Şikayet: " + (m.getSikayet() == null || m.getSikayet().isEmpty() ? "-" : m.getSikayet())
                    + " &nbsp;<font color='#7A9E95'>· Sahibi: " + m.getSahipAdi() + "</font></html>");
            saat.guncelle(m.getSaat().toString() + (m.getKaynak() == com.vetklinik.model.Enumlar.RandevuKaynagi.ONLINE
                    ? " · Online" : ""), Tema.NANE_KOYU);
            cl.show(this, "dolu");
        }
    }

    /** Sırada kimse yoksa: uyuyan kedi */
    private static class BosKart extends JComponent {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            Illustrasyon.uyuyanKedi(g2, 10, 4, 110);
            g2.setFont(Tema.BASLIK);
            g2.setColor(Tema.METIN);
            g2.drawString("Sırada bekleyen hasta yok", 140, 58);
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.koyu(Tema.NANE_KOYU, 0.3));
            g2.drawString("Bugünkü muayenelerin tamamlandı. Eline sağlık!", 140, 82);
            g2.dispose();
        }
    }
}
