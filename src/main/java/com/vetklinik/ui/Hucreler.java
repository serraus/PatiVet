package com.vetklinik.ui;

import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Renkli;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Rozet;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Tablo ve listelerde kullanılan özel hücre çizicileri (İÇ STATİK SINIFLAR). */
public final class Hucreler {

    private Hucreler() { }

    /** Tablo hücresinde ikon + metin göstermek için değer nesnesi. Comparable → sıralanabilir. */
    public static final class IkonluMetin implements Comparable<IkonluMetin> {
        final String metin;
        final String turKodu;
        final String renk;

        public IkonluMetin(String metin, String turKodu, String renk) {
            this.metin = metin;
            this.turKodu = turKodu;
            this.renk = renk;
        }

        @Override public int compareTo(IkonluMetin o) { return metin.compareToIgnoreCase(o.metin); }
        @Override public String toString() { return metin; }
    }

    /** HASTA MAHREMİYETİ: yetkisi olmayan role tıbbi ayrıntı yerine bu değer konur */
    public static final String GIZLI = "Gizli";

    /** GIZLI değerini kilit simgesi ve soluk italik yazıyla çizer; diğer değerleri normal gösterir */
    public static class GizliHucre extends DefaultTableCellRenderer {
        private final Icon kilit = new com.vetklinik.ui.ikon.MiniIkon(com.vetklinik.ui.ikon.MiniIkon.Tip.KILIT, 14, Tema.SOLUK);

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sec, boolean odak, int r, int c) {
            super.getTableCellRendererComponent(t, v, sec, odak, r, c);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            boolean gizli = GIZLI.equals(v);
            setIcon(gizli ? kilit : null);
            setFont(gizli ? Tema.NORMAL.deriveFont(Font.ITALIC, 12f) : Tema.NORMAL);
            if (!sec) setForeground(gizli ? Tema.SOLUK : Tema.METIN);
            setToolTipText(gizli ? "Teşhis ve tedavi bilgisi sadece hekim ve yönetici tarafından görülebilir" : null);
            return this;
        }
    }

    /** IkonluMetin hücrelerini çizer */
    public static class IkonluHucre extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sec, boolean odak, int r, int c) {
            super.getTableCellRendererComponent(t, v, sec, odak, r, c);
            setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            setIconTextGap(8);
            setFont(Tema.KALIN);
            if (v instanceof IkonluMetin) {
                IkonluMetin im = (IkonluMetin) v;
                setIcon(IkonFabrikasi.ikon(im.turKodu, im.renk, 28));
                setText(im.metin);
            } else {
                setIcon(null);
            }
            return this;
        }
    }

    /** Renkli arayüzünü uygulayan her değeri (enum) hap şeklinde rozet olarak çizer — ÇOK BİÇİMLİLİK */
    public static class RozetHucre implements TableCellRenderer {
        private final JPanel kap = new JPanel(new GridBagLayout());
        private final Rozet rozet = new Rozet("", Tema.NANE);

        public RozetHucre() {
            kap.add(rozet);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sec, boolean odak, int r, int c) {
            kap.setBackground(sec ? t.getSelectionBackground() : t.getBackground());
            if (v instanceof Renkli) {
                rozet.guncelle(v.toString(), new Color(((Renkli) v).getRenk()));
                rozet.setVisible(true);
            } else {
                rozet.setVisible(false);
            }
            return kap;
        }
    }

    /** Hayvan listesi için kart görünümlü satır */
    public static class HayvanHucresi extends JPanel implements ListCellRenderer<Hayvan> {
        private final JLabel resim = new JLabel();
        private final JLabel ad = new JLabel();
        private final JLabel detay = new JLabel();
        private final Rozet rozet = new Rozet("", Tema.NANE);

        public HayvanHucresi() {
            super(new BorderLayout(10, 0));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.CIZGI),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            ad.setFont(Tema.ALT_BASLIK.deriveFont(14f));
            ad.setForeground(Tema.METIN);
            detay.setFont(Tema.KUCUK);
            detay.setForeground(Tema.SOLUK);
            JPanel orta = new JPanel(new GridLayout(2, 1));
            orta.setOpaque(false);
            orta.add(ad);
            orta.add(detay);
            JPanel sag = new JPanel(new GridBagLayout());
            sag.setOpaque(false);
            sag.add(rozet);
            add(resim, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(sag, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Hayvan> l, Hayvan h, int i,
                                                      boolean sec, boolean odak) {
            java.awt.image.BufferedImage foto = com.vetklinik.util.FotoUtil.yuvarlakResim(h.getFotoYolu(), 44);
            resim.setIcon(new ImageIcon(foto != null ? foto : IkonFabrikasi.resim(h.getTurIkon(), h.getIrkRenk(), 44)));
            ad.setText(h.getAd());
            detay.setText(h.getIrkAdi() + "  •  " + h.getYasMetni() + "  •  " + h.getSahipAdi());
            rozet.guncelle(h.getSaglik().toString(), new Color(h.getSaglik().getRenk()));
            setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : Tema.KART);
            return this;
        }
    }

    /** Pano ekranındaki "Bugünün hastaları" listesi için satır */
    public static class MuayeneHucresi extends JPanel implements ListCellRenderer<Muayene> {
        private final JLabel saat = new JLabel();
        private final JLabel resim = new JLabel();
        private final JLabel ad = new JLabel();
        private final JLabel detay = new JLabel();
        private final Rozet rozet = new Rozet("", Tema.NANE);
        private final Rozet kaynak = new Rozet("Online", new Color(0xF6A6C1));
        private final boolean telefonGoster;

        public MuayeneHucresi() {
            this(false);
        }

        /** AŞIRI YÜKLENMİŞ KURUCU: resepsiyonda sahibin telefonu da görünür */
        public MuayeneHucresi(boolean telefonGoster) {
            super(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(7, 8, 7, 8));
            saat.setFont(Tema.ALT_BASLIK);
            saat.setForeground(Tema.NANE_KOYU);
            saat.setPreferredSize(new Dimension(52, 10));
            ad.setFont(Tema.KALIN);
            ad.setForeground(Tema.METIN);
            detay.setFont(Tema.KUCUK);
            detay.setForeground(Tema.SOLUK);
            JPanel sol = new JPanel(new BorderLayout(8, 0));
            sol.setOpaque(false);
            sol.add(saat, BorderLayout.WEST);
            sol.add(resim, BorderLayout.EAST);
            JPanel orta = new JPanel(new GridLayout(2, 1));
            orta.setOpaque(false);
            orta.add(ad);
            orta.add(detay);
            this.telefonGoster = telefonGoster;
            JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            sag.setOpaque(false);
            sag.add(kaynak);
            sag.add(rozet);
            JPanel sagDis = new JPanel(new GridBagLayout());
            sagDis.setOpaque(false);
            sagDis.add(sag);
            add(sol, BorderLayout.WEST);
            add(orta, BorderLayout.CENTER);
            add(sagDis, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Muayene> l, Muayene m, int i,
                                                      boolean sec, boolean odak) {
            saat.setText(m.getSaat().toString());
            resim.setIcon(IkonFabrikasi.ikon(m.getTurIkon(), m.getIrkRenk(), 36));
            ad.setText(m.getHayvanAdi() + "  ·  " + (m.getSikayet() == null ? "" : m.getSikayet()));
            detay.setText(m.getSahipAdi() + (telefonGoster && m.getSahipTel() != null ? " (" + m.getSahipTel() + ")" : "")
                    + "  →  Dr. " + m.getVeterinerAdi());
            rozet.guncelle(m.getDurum().toString(), new Color(m.getDurum().getRenk()));
            kaynak.setVisible(m.getKaynak() == com.vetklinik.model.Enumlar.RandevuKaynagi.ONLINE);
            setBackground(sec ? Tema.acik(Tema.NANE, 0.6) : (i % 2 == 0 ? Tema.KART : Tema.ARKA_PLAN));
            return this;
        }
    }
}
