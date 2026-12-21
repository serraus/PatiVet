package com.vetklinik.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Aşı kartı kaydı. */
public class Asi implements Raporlanabilir {

    private int id;
    private int hayvanId;
    private String asiAdi;
    private LocalDate uygulamaTarihi;
    private LocalDate sonrakiTarih;   // tekrar aşı tarihi (null olabilir)
    private String notlar;

    private String hayvanAdi;
    private String turIkon;
    private String irkRenk;
    private String sahipAdi;
    private String sahipTelefon;

    /** Sonraki aşıya kalan gün. Negatifse gecikmiş. Tarih yoksa null. */
    public Long getKalanGun() {
        return sonrakiTarih == null ? null : ChronoUnit.DAYS.between(LocalDate.now(), sonrakiTarih);
    }

    @Override
    public String[] csvBasliklari() {
        return new String[]{"Hayvan", "Sahip", "Telefon", "Aşı", "Uygulama", "Sonraki", "Kalan Gün"};
    }

    @Override
    public String[] csvDegerleri() {
        return new String[]{hayvanAdi, sahipAdi, sahipTelefon, asiAdi, String.valueOf(uygulamaTarihi),
                Raporlanabilir.bos(sonrakiTarih), Raporlanabilir.bos(getKalanGun())};
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getHayvanId() { return hayvanId; }
    public void setHayvanId(int hayvanId) { this.hayvanId = hayvanId; }
    public String getAsiAdi() { return asiAdi; }
    public void setAsiAdi(String asiAdi) { this.asiAdi = asiAdi; }
    public LocalDate getUygulamaTarihi() { return uygulamaTarihi; }
    public void setUygulamaTarihi(LocalDate uygulamaTarihi) { this.uygulamaTarihi = uygulamaTarihi; }
    public LocalDate getSonrakiTarih() { return sonrakiTarih; }
    public void setSonrakiTarih(LocalDate sonrakiTarih) { this.sonrakiTarih = sonrakiTarih; }
    public String getNotlar() { return notlar; }
    public void setNotlar(String notlar) { this.notlar = notlar; }
    public String getHayvanAdi() { return hayvanAdi; }
    public void setHayvanAdi(String hayvanAdi) { this.hayvanAdi = hayvanAdi; }
    public String getTurIkon() { return turIkon; }
    public void setTurIkon(String turIkon) { this.turIkon = turIkon; }
    public String getIrkRenk() { return irkRenk; }
    public void setIrkRenk(String irkRenk) { this.irkRenk = irkRenk; }
    public String getSahipAdi() { return sahipAdi; }
    public void setSahipAdi(String sahipAdi) { this.sahipAdi = sahipAdi; }
    public String getSahipTelefon() { return sahipTelefon; }
    public void setSahipTelefon(String sahipTelefon) { this.sahipTelefon = sahipTelefon; }
}
