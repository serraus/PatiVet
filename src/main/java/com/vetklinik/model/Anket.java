package com.vetklinik.model;

import com.vetklinik.model.Enumlar.NpsGrubu;

/**
 * RECORD: Hayvan sahibinin tamamlanan bir muayene için doldurduğu memnuniyet anketi.
 * Puanlar 1-5 (pati), tavsiye 0-10 (Net Tavsiye Skoru). Kompakt kurucu aralıkları denetler.
 */
public record Anket(int muayeneId, int puanGenel, int puanHekim, int puanTemizlik, int puanBekleme,
                    int tavsiye, String yorum, boolean yayinIzni) {

    public static final int YORUM_SINIRI = 500;

    public Anket {
        for (int p : new int[]{puanGenel, puanHekim, puanTemizlik, puanBekleme}) {
            if (p < 1 || p > 5) throw new IllegalArgumentException("Puanlar 1 ile 5 arasında olmalı");
        }
        if (tavsiye < 0 || tavsiye > 10) throw new IllegalArgumentException("Tavsiye puanı 0 ile 10 arasında olmalı");
        yorum = yorum == null || yorum.isBlank() ? null : yorum.trim();
        if (yorum != null && yorum.length() > YORUM_SINIRI) yorum = yorum.substring(0, YORUM_SINIRI);
    }

    public double ortalama() {
        return (puanGenel + puanHekim + puanTemizlik + puanBekleme) / 4.0;
    }

    public NpsGrubu npsGrubu() {
        return NpsGrubu.bul(tavsiye);
    }
}
