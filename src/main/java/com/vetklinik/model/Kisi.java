package com.vetklinik.model;

/**
 * SOYUT SINIF + KAPSÜLLEME.
 * Hayvan sahibi (Sahip) ve Veteriner bu sınıftan KALITIM alır.
 */
public abstract class Kisi {

    private int id;
    private String ad;
    private String soyad;
    private String telefon;

    protected Kisi() { }

    protected Kisi(int id, String ad, String soyad, String telefon) {
        this.id = id;
        this.ad = ad;
        this.soyad = soyad;
        this.telefon = telefon;
    }

    /** Her alt sınıf kendi bilgi kartını üretir (ÇOK BİÇİMLİLİK). */
    public abstract String bilgiKarti();

    public String getAdSoyad() {
        return ad + " " + soyad;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }
    public String getSoyad() { return soyad; }
    public void setSoyad(String soyad) { this.soyad = soyad; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }

    @Override
    public String toString() { return getAdSoyad(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        return id == ((Kisi) o).id;
    }

    @Override
    public int hashCode() { return Integer.hashCode(id); }
}
