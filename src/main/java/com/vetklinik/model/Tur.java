package com.vetklinik.model;

/** Hayvan türü: Kedi, Köpek, Kuş ... ikonKodu çizilecek ikonu belirler. */
public class Tur {

    private final int id;
    private final String ad;
    private final String ikonKodu;

    public Tur(int id, String ad, String ikonKodu) {
        this.id = id;
        this.ad = ad;
        this.ikonKodu = ikonKodu;
    }

    public int getId() { return id; }
    public String getAd() { return ad; }
    public String getIkonKodu() { return ikonKodu; }

    @Override public String toString() { return ad; }
    @Override public boolean equals(Object o) { return o instanceof Tur && ((Tur) o).id == id; }
    @Override public int hashCode() { return Integer.hashCode(id); }
}
