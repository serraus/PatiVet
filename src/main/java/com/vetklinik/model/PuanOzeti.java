package com.vetklinik.model;

/**
 * RECORD: Bir hekimin ya da tüm kliniğin anket özeti.
 * NPS = destekçi yüzdesi − eleştirmen yüzdesi (−100 ile +100 arası).
 */
public record PuanOzeti(int sayi, double genel, double hekim, double temizlik, double bekleme,
                        int destekci, int pasif, int elestirmen) {

    public static PuanOzeti bos() {
        return new PuanOzeti(0, 0, 0, 0, 0, 0, 0, 0);
    }

    public boolean varMi() { return sayi > 0; }

    public int nps() {
        return sayi == 0 ? 0 : (int) Math.round((destekci - elestirmen) * 100.0 / sayi);
    }

    /** "4,6" gibi tek ondalıklı puan */
    public String genelMetin() {
        return sayi == 0 ? "—" : String.format(java.util.Locale.forLanguageTag("tr"), "%.1f", genel);
    }
}
