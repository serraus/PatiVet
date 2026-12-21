package com.vetklinik.ui.bilesen;

import com.vetklinik.model.AnketYorumu;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.ikon.IkonFabrikasi;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YuvarlakPanel;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Bir anket yorumunun kartı: hayvan ikonu, pati puanı, yorum metni ve MASKELİ sahip adı.
 * hekimiGoster=true ise sağ üstte yorumun hangi hekime yapıldığı da görünür (yönetici sayfası).
 */
public class YorumKarti extends YuvarlakPanel {

    private static final DateTimeFormatter TR = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr"));

    public YorumKarti(AnketYorumu y, boolean hekimiGoster) {
        super(new BorderLayout(12, 4), new Color(0xFFFBF7), 18);
        setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        JLabel hayvan = new JLabel(IkonFabrikasi.ikon(y.turIkon(), y.irkRenk(), 40));
        hayvan.setVerticalAlignment(SwingConstants.TOP);

        PatiPuan puan = new PatiPuan(14);
        puan.setPuan(y.puan());
        JLabel kim = new JLabel(y.sahipKisaAd() + "  ·  " + y.hayvanAdi() + "  ·  " + tarih(y.tarih()));
        kim.setFont(Tema.KUCUK);
        kim.setForeground(Tema.SOLUK);
        JPanel ust = new JPanel(new BorderLayout(8, 0));   // dar alanda isim "…" ile kısalır, kaybolmaz
        ust.setOpaque(false);
        ust.add(puan, BorderLayout.WEST);
        ust.add(kim, BorderLayout.CENTER);

        JTextArea metin = new JTextArea();
        metin.setLineWrap(true);
        metin.setWrapStyleWord(true);
        metin.setEditable(false);
        metin.setFocusable(false);
        // İmleç hareketi kaydırma çubuğunu kendine doğru çekmesin (liste en üstten başlasın)
        ((javax.swing.text.DefaultCaret) metin.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        metin.setText("“" + y.yorum() + "”");   // metin, imleç kuralı ayarlandıktan SONRA verilir
        metin.setOpaque(false);
        metin.setFont(Tema.NORMAL.deriveFont(Font.ITALIC, 13f));
        metin.setForeground(Tema.METIN);

        JPanel orta = new JPanel(new BorderLayout(0, 4));
        orta.setOpaque(false);
        orta.add(ust, BorderLayout.NORTH);
        orta.add(metin, BorderLayout.CENTER);
        add(hayvan, BorderLayout.WEST);
        add(orta, BorderLayout.CENTER);
        if (hekimiGoster) {
            JLabel hekim = new JLabel(HekimAvatari.ikon(y.veterinerId(), y.veterinerRenk(), 30));
            hekim.setToolTipText("Dr. " + y.veterinerAdi());
            hekim.setVerticalAlignment(SwingConstants.TOP);
            add(hekim, BorderLayout.EAST);
        }
        setAlignmentX(LEFT_ALIGNMENT);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    static String tarih(String zaman) {
        try {
            return LocalDate.parse(zaman.substring(0, 10)).format(TR);
        } catch (RuntimeException e) {
            return zaman;
        }
    }
}
