package com.vetklinik.ui;

import com.vetklinik.dao.AsiDao;
import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.model.Asi;
import com.vetklinik.model.Kullanici;
import com.vetklinik.model.Muayene;
import com.vetklinik.ui.bilesen.BosDurum;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Sekreterin ana sayfası (resepsiyon masası): bugünkü randevular, online talepler, aranacak sahipler */
public class ResepsiyonPanosu extends PanoPanel {

    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final AsiDao asiDao = new AsiDao();

    private final IstatistikKarti kartBugun =
            new IstatistikKarti("Bugünkü randevu", IkonFabrikasi.ikon("KOPEK", "#E8B54D", 52), Tema.SEFTALI);
    private final IstatistikKarti kartOnline =
            new IstatistikKarti("Online gelen (bekleyen)", IkonFabrikasi.ikon("TAVSAN", "#F3E4D2", 52), Tema.PEMBE);
    private final IstatistikKarti kartAsi =
            new IstatistikKarti("Aşı hatırlatması", new MiniIkon(MiniIkon.Tip.ASI, 44, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartHasta =
            new IstatistikKarti("Bugünkü tahsilat", new MiniIkon(MiniIkon.Tip.ODEME, 44, Tema.koyu(Tema.LAVANTA, 0.35)), Tema.LAVANTA);

    private final DefaultListModel<Muayene> bugunModel = new DefaultListModel<>();
    private final DefaultListModel<Muayene> onlineModel = new DefaultListModel<>();
    private final DefaultListModel<String> asiModel = new DefaultListModel<>();
    private final JPanel bugunKap, onlineKap;

    public ResepsiyonPanosu(Kullanici k) {
        super(k, "Resepsiyon masası: bugünün randevuları, online talepler ve aranacak sahipler.");

        JList<Muayene> bugunListe = new JList<>(bugunModel);
        bugunListe.setCellRenderer(new Hucreler.MuayeneHucresi(true));
        bugunKap = bosVeyaListe(bugunListe, new BosDurum("Bugün randevu yok", "Kahveni al, patiler yolda!"));

        JList<Muayene> onlineListe = new JList<>(onlineModel);
        onlineListe.setCellRenderer(new OnlineHucresi());
        onlineKap = bosVeyaListe(onlineListe, new BosDurum("Yeni online talep yok", null));

        JList<String> asiListe = new JList<>(asiModel);
        asiListe.setFixedCellHeight(30);

        JPanel sag = new JPanel(new GridLayout(2, 1, 0, 16));
        sag.setOpaque(false);
        sag.add(kart("Online randevu talepleri", onlineKap));
        sag.add(kart("Aşı hatırlatması için aranacaklar", sade(asiListe)));

        JPanel alt = new JPanel(new GridLayout(1, 2, 16, 0));
        alt.setOpaque(false);
        alt.add(kart("Bugünün randevuları", bugunKap));
        alt.add(sag);

        icerik.add(kartSirasi(kartBugun, kartOnline, kartAsi, kartHasta), BorderLayout.NORTH);
        icerik.add(alt, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            List<Muayene> bugun = muayeneDao.listele(LocalDate.now());
            Collections.sort(bugun);   // Comparable: saate göre
            bugunModel.clear();
            bugun.forEach(bugunModel::addElement);
            goster(bugunKap, bugun.isEmpty());
            kartBugun.setDeger(String.valueOf(bugun.stream().filter(m -> m.getDurum() != com.vetklinik.model.Enumlar.MuayeneDurum.IPTAL).count()));

            List<Muayene> online = muayeneDao.onlineBekleyenler();
            onlineModel.clear();
            online.forEach(onlineModel::addElement);
            goster(onlineKap, online.isEmpty());
            kartOnline.setDeger(String.valueOf(online.size()));

            List<Asi> hatirlatma = new ArrayList<>(asiDao.gecikmisler());
            hatirlatma.addAll(asiDao.yaklasanlar(14));
            asiModel.clear();
            for (Asi a : hatirlatma) {
                long gun = a.getKalanGun();
                String durum = gun < 0 ? "<font color='#E05A5A'><b>" + (-gun) + " gün gecikti</b></font>"
                        : gun == 0 ? "<font color='#F0A04B'><b>bugün</b></font>"
                        : "<font color='#3E9E8A'>" + gun + " gün kaldı</font>";
                asiModel.addElement("<html>&nbsp;<b>" + a.getHayvanAdi() + "</b> · " + a.getAsiAdi() + " — " + durum
                        + " &nbsp;<font color='#9A8C80'>" + a.getSahipAdi() + " · " + a.getSahipTelefon() + "</font></html>");
            }
            if (hatirlatma.isEmpty()) asiModel.addElement("  Aranacak kimse yok.");
            kartAsi.setDeger(String.valueOf(hatirlatma.size()));
            kartHasta.setDeger(UiYardimci.para(new com.vetklinik.dao.OdemeDao().bugunTahsilat()));
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** Online talep satırı: tarih kutusu + hayvan + hekim */
    static class OnlineHucresi extends JPanel implements ListCellRenderer<Muayene> {
        private final JLabel tarih = new JLabel("", SwingConstants.CENTER);
        private final JLabel resim = new JLabel();
        private final JLabel ust = new JLabel();
        private final JLabel alt = new JLabel();

        OnlineHucresi() {
            super(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
            tarih.setOpaque(true);
            tarih.setBackground(Tema.acik(Tema.PEMBE, 0.65));
            tarih.setForeground(Tema.koyu(Tema.PEMBE, 0.45));
            tarih.setFont(Tema.KALIN.deriveFont(11f));
            tarih.setPreferredSize(new Dimension(58, 40));
            ust.setFont(Tema.KALIN);
            alt.setFont(Tema.KUCUK);
            alt.setForeground(Tema.SOLUK);
            JPanel sol = new JPanel(new BorderLayout(8, 0));
            sol.setOpaque(false);
            sol.add(tarih, BorderLayout.WEST);
            sol.add(resim, BorderLayout.EAST);
            JPanel orta = new JPanel(new GridLayout(2, 1));
            orta.setOpaque(false);
            orta.add(ust);
            orta.add(alt);
            add(sol, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Muayene> l, Muayene m, int i, boolean sec, boolean odak) {
            tarih.setText("<html><center>" + m.getTarih().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM"))
                    + "<br>" + m.getSaat() + "</center></html>");
            resim.setIcon(IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 34));
            ust.setText(m.getHayvanAdi() + "  ·  " + (m.getSikayet() == null ? "" : m.getSikayet()));
            alt.setText(m.getSahipAdi() + " (" + m.getSahipTel() + ")  →  Dr. " + m.getVeterinerAdi());
            setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : (i % 2 == 0 ? Tema.KART : Tema.ARKA_PLAN));
            return this;
        }
    }
}
