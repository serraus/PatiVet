package com.vetklinik.model;

import java.text.Normalizer;
import java.util.Locale;

/** Irk (cins): Van Kedisi, Golden Retriever ... Rehber ekranında kart olarak görünür. */
public class Irk {

    private final int id;
    private final int turId;
    private final String turAdi;
    private final String turIkon;
    private final String ad;
    private final String aciklama;
    private final String omur;
    private final String boyut;
    private final String renk;   // "#RRGGBB" → ikon bu renkte çizilir

    public Irk(int id, int turId, String turAdi, String turIkon, String ad,
               String aciklama, String omur, String boyut, String renk) {
        this.id = id;
        this.turId = turId;
        this.turAdi = turAdi;
        this.turIkon = turIkon;
        this.ad = ad;
        this.aciklama = aciklama;
        this.omur = omur;
        this.boyut = boyut;
        this.renk = renk;
    }

    /**
     * Gerçek fotoğraf için dosya adı: "Van Kedisi" → "van-kedisi".
     * resimler/irklar/van-kedisi.jpg varsa rehberde o fotoğraf gösterilir.
     */
    public String getDosyaAdi() {
        String s = ad.toLowerCase(Locale.forLanguageTag("tr"))
                .replace('ı', 'i').replace('ğ', 'g').replace('ü', 'u')
                .replace('ş', 's').replace('ö', 'o').replace('ç', 'c');
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return s.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    public int getId() { return id; }
    public int getTurId() { return turId; }
    public String getTurAdi() { return turAdi; }
    public String getTurIkon() { return turIkon; }
    public String getAd() { return ad; }
    public String getAciklama() { return aciklama; }
    public String getOmur() { return omur; }
    public String getBoyut() { return boyut; }
    public String getRenk() { return renk; }

    @Override public String toString() { return ad; }
    @Override public boolean equals(Object o) { return o instanceof Irk && ((Irk) o).id == id; }
    @Override public int hashCode() { return Integer.hashCode(id); }
}
