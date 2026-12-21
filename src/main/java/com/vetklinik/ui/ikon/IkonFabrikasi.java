package com.vetklinik.ui.ikon;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * FABRİKA (Factory) tasarım deseni: tür koduna göre doğru ikon nesnesini verir.
 * Üretilen resimler HashMap'te önbelleğe alınır (aynı resim tekrar çizilmez).
 */
public final class IkonFabrikasi {

    private static final Map<String, HayvanIkonu> IKONLAR = new HashMap<>();
    private static final Map<String, BufferedImage> ONBELLEK = new HashMap<>();
    private static final HayvanIkonu VARSAYILAN = new PatiIkonu();

    static {
        IKONLAR.put("KEDI", new KediIkonu());
        IKONLAR.put("KOPEK", new KopekIkonu());
        IKONLAR.put("KUS", new KusIkonu());
        IKONLAR.put("TAVSAN", new TavsanIkonu());
        IKONLAR.put("HAMSTER", new HamsterIkonu());
        IKONLAR.put("KAPLUMBAGA", new KaplumbagaIkonu());
    }

    private IkonFabrikasi() { }

    public static HayvanIkonu getir(String turKodu) {
        return IKONLAR.getOrDefault(turKodu == null ? "" : turKodu, VARSAYILAN);
    }

    /**
     * Pastel daire içinde hayvan yüzü.
     * @param irkRenkHex ırkın tüy rengi; ikon bu renkte çizilir (Van Kedisi beyaz, Golden sarı ...)
     */
    public static BufferedImage resim(String turKodu, String irkRenkHex, int boyut) {
        String anahtar = turKodu + "|" + irkRenkHex + "|" + boyut;
        BufferedImage hazir = ONBELLEK.get(anahtar);
        if (hazir != null) return hazir;

        HayvanIkonu ikon = getir(turKodu);
        Color govde = Tema.renk(irkRenkHex, ikon == VARSAYILAN ? Tema.SEFTALI : new Color(0xD9B58F));
        BufferedImage img = new BufferedImage(boyut, boyut, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Tema.antialias(g);
        g.setColor(ikon.arkaPlanRengi());
        g.fillOval(0, 0, boyut, boyut);
        double ic = boyut * 0.80;
        ikon.ciz(g, (boyut - ic) / 2, (boyut - ic) / 2 + boyut * 0.01, ic, govde);
        g.dispose();
        ONBELLEK.put(anahtar, img);
        return img;
    }

    public static ImageIcon ikon(String turKodu, String irkRenkHex, int boyut) {
        return new ImageIcon(resim(turKodu, irkRenkHex, boyut));
    }
}
