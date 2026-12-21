package com.vetklinik.model;

import java.util.List;

/**
 * RECORD: Portaldaki "Hekimleri değerlendir" kartı için, giriş yapan hayvan sahibinin bir hekimle durumu.
 * Durum, alanlardan HESAPLANIR (saklanmaz) — iç içe enum + switch ifadesi örneği.
 *
 * @param bekleyenler     bu hekimle tamamlanmış ama henüz değerlendirilmemiş muayeneler (90 gün içinde)
 * @param degerlendirilen sahibin bu hekim için gönderdiği değerlendirme sayısı
 * @param benimOrtalamam  sahibin bu hekime verdiği ortalama puan (0 = yok)
 * @param tamamlanan      bu hekimle tamamlanan toplam muayene sayısı
 */
public record HekimDurumu(Veteriner hekim, PuanOzeti klinikOzeti, List<Muayene> bekleyenler,
                          int degerlendirilen, double benimOrtalamam, int tamamlanan) {

    public enum Durum {
        BEKLIYOR("Değerlendirmenizi bekliyor"),
        DEGERLENDIRDI("Değerlendirdiniz"),
        SURESI_DOLDU("Değerlendirme süresi doldu"),
        MUAYENE_YOK("Henüz muayeneniz yok");

        private final String etiket;
        Durum(String etiket) { this.etiket = etiket; }
        @Override public String toString() { return etiket; }
    }

    public HekimDurumu {
        bekleyenler = List.copyOf(bekleyenler);   // dışarıdan değiştirilemesin (kapsülleme)
    }

    public Durum durum() {
        if (!bekleyenler.isEmpty()) return Durum.BEKLIYOR;
        if (degerlendirilen > 0) return Durum.DEGERLENDIRDI;
        if (tamamlanan > 0) return Durum.SURESI_DOLDU;
        return Durum.MUAYENE_YOK;
    }
}
