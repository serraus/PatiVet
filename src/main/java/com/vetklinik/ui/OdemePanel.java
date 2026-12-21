package com.vetklinik.ui;

import com.vetklinik.dao.MuayeneDao;
import com.vetklinik.dao.OdemeDao;
import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.OdemeKaydiDurumu;
import com.vetklinik.model.Enumlar.OdemeYontemi;
import com.vetklinik.model.Enumlar.RandevuKaynagi;
import com.vetklinik.model.Kullanici;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Odeme;
import com.vetklinik.ui.grafik.CubukGrafik;
import com.vetklinik.ui.grafik.PastaGrafik;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.ikon.MiniIkon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.CsvAktarici;
import com.vetklinik.util.Dogrulayici;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * ÖDEMELER (KASA): Sekreter ve yönetici görür.
 *  - Online portaldan yapılan kart ödemeleri ve klinikte alınan tahsilatlar tek listede
 *  - Resepsiyonda tahsilat alma (nakit / kart / havale)
 *  - Borcu olanlar listesi, ödeme yöntemi ve son 7 gün grafikleri
 *  - İade sadece yönetici
 */
public class OdemePanel extends Sayfa {

    private final OdemeDao odemeDao = new OdemeDao();
    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final Kullanici kullanici;
    private List<Odeme> odemeler = new ArrayList<>();

    private final IstatistikKarti kartBugun =
            new IstatistikKarti("Bugünkü tahsilat", new MiniIkon(MiniIkon.Tip.ODEME, 42, Tema.NANE_KOYU), Tema.NANE);
    private final IstatistikKarti kartAy =
            new IstatistikKarti("Bu ay tahsilat", IkonFabrikasi.ikon("HAMSTER", "#E8B872", 50), Tema.LIMON);
    private final IstatistikKarti kartOnline =
            new IstatistikKarti("Bu ay online ödeme", IkonFabrikasi.ikon("TAVSAN", "#F3E4D2", 50), Tema.PEMBE);
    private final IstatistikKarti kartAlacak =
            new IstatistikKarti("Bekleyen alacak", IkonFabrikasi.ikon("KEDI", "#A3A3A3", 50), Tema.SEFTALI);

    private final JComboBox<String> cmbFiltre =
            new JComboBox<>(new String[]{"Bugün", "Bu ay", "Online ödemeler", "İadeler", "Tümü"});
    private final DefaultTableModel model = UiYardimci.model("ID", "Zaman", "Sahip", "Hasta", "Hekim", "Tutar",
            "Yöntem", "Kanal", "Kart", "Alan", "Durum");
    private final JTable tablo = UiYardimci.tablo(model);

    // tahsilat formu
    private final JComboBox<Muayene> cmbBorc = new JComboBox<>();
    private final JTextField txtTutar = new JTextField();
    private final JComboBox<OdemeYontemi> cmbYontem = new JComboBox<>(OdemeYontemi.values());
    private final JTextField txtSon4 = new JTextField();
    private final DefaultListModel<Muayene> borcModel = new DefaultListModel<>();

    private final PastaGrafik yontemGrafigi = new PastaGrafik("Ödeme yöntemleri")
            .renkler(new Color(0xB9A7E8), new Color(0x8FD19E), new Color(0x9CC9F0)).ortaYazi("TL");
    private final CubukGrafik gunGrafigi = new CubukGrafik("Son 7 günün tahsilatı (TL)", Tema.NANE,
            d -> d >= 1000 ? String.format("%.1f bin", d / 1000).replace('.', ',') : String.valueOf(d.intValue()), true);

    public OdemePanel(Kullanici kullanici) {
        super("Ödemeler", "Online ve klinikte alınan ödemeler, tahsilat ve borç takibi");
        this.kullanici = kullanici;

        cmbFiltre.setSelectedIndex(1);   // varsayılan: bu ay
        cmbFiltre.addActionListener(e -> tabloyuYenile());
        YumusakButon btnCsv = YumusakButon.ikincil("CSV'ye aktar");
        btnCsv.addActionListener(e -> csv());
        ustEkle(new JLabel("Göster:"));
        ustEkle(cmbFiltre);
        ustEkle(btnCsv);

        // ---- tahsilat formu ----
        DefaultListCellRenderer v = new DefaultListCellRenderer();
        cmbBorc.setRenderer((list, m, i, sec, odak) -> {
            JLabel l = (JLabel) v.getListCellRendererComponent(list, m, i, sec, odak);
            if (m != null) {
                l.setIcon(IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 24));
                l.setText(m.getHayvanAdi() + " · " + m.getTarih().format(DateTimeFormatter.ofPattern("dd.MM"))
                        + " · kalan " + UiYardimci.para(m.getKalan()));
            }
            return l;
        });
        cmbBorc.addActionListener(e -> {
            Muayene m = (Muayene) cmbBorc.getSelectedItem();
            txtTutar.setText(m == null ? "" : String.valueOf((long) Math.ceil(m.getKalan())));
        });
        cmbYontem.addActionListener(e -> txtSon4.setEnabled(cmbYontem.getSelectedItem() == OdemeYontemi.KART));
        txtSon4.setEnabled(false);
        txtSon4.setToolTipText("POS fişindeki kartın son 4 hanesi (isteğe bağlı)");

        YuvarlakPanel formKart = new YuvarlakPanel(new BorderLayout(0, 10));
        formKart.add(UiYardimci.altBaslik("Tahsilat al"), BorderLayout.NORTH);
        formKart.add(UiYardimci.form(new String[]{"Muayene", "Tutar (TL)", "Yöntem", "Kart son 4"},
                new JComponent[]{cmbBorc, txtTutar, cmbYontem, txtSon4}), BorderLayout.CENTER);
        YumusakButon btnTahsil = new YumusakButon("Tahsilatı kaydet", Tema.NANE_KOYU);
        btnTahsil.addActionListener(e -> tahsilEt());
        formKart.add(btnTahsil, BorderLayout.SOUTH);
        formKart.setPreferredSize(new Dimension(0, 260));

        JList<Muayene> borcListe = new JList<>(borcModel);
        borcListe.setCellRenderer(new BorcHucresi());
        borcListe.setFixedCellWidth(80);
        borcListe.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && borcListe.getSelectedValue() != null) {
                cmbBorc.setSelectedItem(borcListe.getSelectedValue());
            }
        });
        YuvarlakPanel borcKart = new YuvarlakPanel(new BorderLayout(0, 8));
        borcKart.add(UiYardimci.altBaslik("Ödemesi bekleyenler"), BorderLayout.NORTH);
        JScrollPane bsp = new JScrollPane(borcListe, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        bsp.setBorder(null);
        borcKart.add(bsp, BorderLayout.CENTER);

        JPanel sol = new JPanel(new BorderLayout(0, 16));
        sol.setOpaque(false);
        sol.add(formKart, BorderLayout.NORTH);
        sol.add(borcKart, BorderLayout.CENTER);
        sol.setPreferredSize(new Dimension(330, 0));

        // ---- grafikler + tablo ----
        JPanel grafikler = new JPanel(new GridLayout(1, 2, 16, 0));
        grafikler.setOpaque(false);
        for (JComponent g : new JComponent[]{yontemGrafigi, gunGrafigi}) {
            YuvarlakPanel k = new YuvarlakPanel(new BorderLayout());
            k.add(g);
            grafikler.add(k);
        }
        grafikler.setPreferredSize(new Dimension(0, 230));

        UiYardimci.idGizle(tablo);
        tablo.setRowHeight(38);
        tablo.getColumnModel().getColumn(3).setCellRenderer(new Hucreler.IkonluHucre());
        for (int c : new int[]{6, 7, 10}) tablo.getColumnModel().getColumn(c).setCellRenderer(new Hucreler.RozetHucre());
        UiYardimci.genislikler(tablo, 0, 80, 92, 104, 95, 66, 62, 62, 52, 86, 70);
        tablo.removeColumn(tablo.getColumnModel().getColumn(4));   // hekim sütunu tabloda gereksiz kalabalık (CSV'de var)

        JPanel islem = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        islem.setOpaque(false);
        JLabel ipucu = new JLabel("Online ödemeler hayvan sahiplerinin portaldan kartla yaptığı ödemelerdir.   ");
        ipucu.setForeground(Tema.SOLUK);
        islem.add(ipucu);
        if (kullanici.getRol().iadeYapabilir()) {
            YumusakButon btnIade = new YumusakButon("İade et", Tema.KIRMIZI);
            btnIade.addActionListener(e -> iadeEt());
            islem.add(btnIade);
        }
        YuvarlakPanel tabloKart = new YuvarlakPanel(new BorderLayout(0, 10));
        tabloKart.add(UiYardimci.kaydir(tablo), BorderLayout.CENTER);
        tabloKart.add(islem, BorderLayout.SOUTH);

        JPanel sag = new JPanel(new BorderLayout(0, 16));
        sag.setOpaque(false);
        sag.add(grafikler, BorderLayout.NORTH);
        sag.add(tabloKart, BorderLayout.CENTER);

        JPanel orta = new JPanel(new BorderLayout(16, 0));
        orta.setOpaque(false);
        orta.add(sol, BorderLayout.WEST);
        orta.add(sag, BorderLayout.CENTER);

        icerik.add(PanoPanel.kartSirasi(kartBugun, kartAy, kartOnline, kartAlacak), BorderLayout.NORTH);
        icerik.add(orta, BorderLayout.CENTER);
    }

    @Override
    public void yenile() {
        try {
            kartBugun.setDeger(UiYardimci.para(odemeDao.bugunTahsilat()));
            kartAy.setDeger(UiYardimci.para(odemeDao.buAyTahsilat()));
            kartOnline.setDeger(UiYardimci.para(odemeDao.buAyOnline()));
            kartAlacak.setDeger(UiYardimci.para(odemeDao.bekleyenAlacak()));
            yontemGrafigi.setVeri(odemeDao.yontemDagilimi());
            gunGrafigi.setVeri(odemeDao.gunlukTahsilat(7));

            List<Muayene> bekleyen = muayeneDao.odemesiBekleyenler();
            Object secili = cmbBorc.getSelectedItem();
            cmbBorc.removeAllItems();
            borcModel.clear();
            for (Muayene m : bekleyen) {
                cmbBorc.addItem(m);
                borcModel.addElement(m);
            }
            if (secili != null && bekleyen.stream().anyMatch(m -> m.getId() == ((Muayene) secili).getId())) {
                cmbBorc.setSelectedItem(secili);
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
        tabloyuYenile();
    }

    private void tabloyuYenile() {
        try {
            odemeler = switch (String.valueOf(cmbFiltre.getSelectedItem())) {
                case "Bugün" -> odemeDao.listele(LocalDate.now());
                case "Bu ay" -> odemeDao.buAy();
                case "Online ödemeler" -> odemeDao.listele(RandevuKaynagi.ONLINE);
                case "İadeler" -> odemeDao.listele(OdemeKaydiDurumu.IADE);
                default -> odemeDao.tumu();
            };
            model.setRowCount(0);
            for (Odeme o : odemeler) {
                model.addRow(new Object[]{o.getId(), kisaZaman(o.getZaman()), o.getSahipAdi(),
                        new Hucreler.IkonluMetin(o.getHayvanAdi(), o.getTurIkon(), o.getIrkRenk()), o.getVeterinerAdi(),
                        UiYardimci.para(o.getTutar()), o.getYontem(), o.getKanal(), o.getKartKisa(), o.getAlan(),
                        o.getDurum()});
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    /** "2026-12-11 14:05:33" → "11.12 14:05" */
    private static String kisaZaman(String z) {
        return z == null || z.length() < 16 ? String.valueOf(z) : z.substring(8, 10) + "." + z.substring(5, 7) + " " + z.substring(11, 16);
    }

    private void tahsilEt() {
        try {
            Muayene m = (Muayene) cmbBorc.getSelectedItem();
            if (m == null) throw new GecersizVeriException("Muayene", "Ödemesi bekleyen muayene yok.");
            Double tutar = Dogrulayici.ondalik("Tutar", txtTutar.getText(), 0.01, 1_000_000);
            if (tutar == null) throw new GecersizVeriException("Tutar", "Tutar giriniz.");
            OdemeYontemi y = (OdemeYontemi) cmbYontem.getSelectedItem();
            String son4 = y == OdemeYontemi.KART && !txtSon4.getText().isBlank() ? txtSon4.getText().trim() : null;
            odemeDao.tahsilEt(m, tutar, y, son4);
            UiYardimci.bilgi(this, m.getHayvanAdi() + " için " + UiYardimci.para(tutar) + " tahsil edildi (" + y + ").");
            txtSon4.setText("");
            yenile();
        } catch (GecersizVeriException e) {
            UiYardimci.hata(this, e.getMessage());
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void iadeEt() {
        int id = UiYardimci.seciliId(tablo);
        if (id < 0) {
            UiYardimci.hata(this, "Önce tablodan bir ödeme seçin.");
            return;
        }
        Odeme o = odemeler.stream().filter(x -> x.getId() == id).findFirst().orElse(null);
        if (o == null || o.getDurum() == OdemeKaydiDurumu.IADE) {
            UiYardimci.hata(this, "Bu ödeme zaten iade edilmiş.");
            return;
        }
        if (!UiYardimci.onay(this, o.getSahipAdi() + " kişisine " + UiYardimci.para(o.getTutar()) + " iade edilsin mi?")) return;
        try {
            odemeDao.iadeEt(id);
            yenile();
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void csv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("odemeler.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            UiYardimci.bilgi(this, CsvAktarici.aktar(odemeler, fc.getSelectedFile()) + " kayıt aktarıldı.");
        } catch (IOException e) {
            UiYardimci.hata(this, "Dosya yazılamadı: " + e.getMessage());
        }
    }

    /** Borç listesi satırı: hayvan ikonu, ad, sahip telefonu, kalan tutar */
    private static class BorcHucresi extends JPanel implements ListCellRenderer<Muayene> {
        private final JLabel resim = new JLabel();
        private final JLabel ust = new JLabel();
        private final JLabel alt = new JLabel();
        private final JLabel tutar = new JLabel();

        BorcHucresi() {
            super(new BorderLayout(10, 0));
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.CIZGI),
                    BorderFactory.createEmptyBorder(6, 6, 6, 8)));
            ust.setFont(Tema.KALIN);
            alt.setFont(Tema.KUCUK);
            alt.setForeground(Tema.SOLUK);
            tutar.setFont(Tema.ALT_BASLIK);
            JPanel orta = new JPanel(new GridLayout(2, 1));
            orta.setOpaque(false);
            orta.add(ust);
            orta.add(alt);
            add(resim, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(tutar, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Muayene> l, Muayene m, int i, boolean sec, boolean odak) {
            resim.setIcon(IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 34));
            boolean yapildi = m.getDurum() == com.vetklinik.model.Enumlar.MuayeneDurum.TAMAMLANDI;
            ust.setText(m.getHayvanAdi() + (yapildi ? "  · muayene yapıldı" : "  · randevu " + m.getTarih()
                    .format(DateTimeFormatter.ofPattern("dd.MM"))));
            alt.setText(m.getSahipAdi() + " · " + m.getSahipTel());
            tutar.setText(UiYardimci.para(m.getKalan()));
            tutar.setForeground(yapildi ? Tema.KIRMIZI : Tema.TURUNCU);   // yapılmış ama ödenmemiş: kırmızı
            setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : Tema.KART);
            return this;
        }
    }
}
