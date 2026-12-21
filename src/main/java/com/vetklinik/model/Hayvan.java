package com.vetklinik.model;

import com.vetklinik.model.Enumlar.Cinsiyet;
import com.vetklinik.model.Enumlar.SaglikDurumu;

import java.time.LocalDate;
import java.time.Period;

/** Kliniğin hastası olan hayvan. */
public class Hayvan implements Raporlanabilir {

    private int id;
    private String ad;
    private int sahipId;
    private int irkId;
    private Cinsiyet cinsiyet;
    private LocalDate dogumTarihi;
    private double kilo;
    private String renk;
    private String cipNo;
    private boolean kisir;
    private SaglikDurumu saglik = SaglikDurumu.SAGLIKLI;
    private String fotoYolu;
    private String notlar;

    // VIEW'den gelen görüntüleme alanları
    private String sahipAdi;
    private String sahipTelefon;
    private String irkAdi;
    private String irkRenk;
    private String turAdi;
    private String turIkon;

    /** "2 yaş 3 ay" / "5 aylık" / "2 haftalık" */
    public String getYasMetni() {
        if (dogumTarihi == null) return "-";
        Period p = Period.between(dogumTarihi, LocalDate.now());
        if (p.getYears() > 0) {
            return p.getYears() + " yaş" + (p.getMonths() > 0 ? " " + p.getMonths() + " ay" : "");
        }
        if (p.getMonths() > 0) return p.getMonths() + " aylık";
        return Math.max(1, p.getDays() / 7) + " haftalık";
    }

    @Override
    public String toString() {
        return ad + " (" + (irkAdi == null ? "" : irkAdi) + ")";
    }

    @Override
    public boolean equals(Object o) { return o instanceof Hayvan && ((Hayvan) o).id == id; }

    @Override
    public int hashCode() { return Integer.hashCode(id); }

    @Override
    public String[] csvBasliklari() {
        return new String[]{"ID", "Ad", "Tür", "Irk", "Cinsiyet", "Yaş", "Kilo", "Renk", "Çip No",
                "Kısır", "Sağlık", "Sahip", "Sahip Tel"};
    }

    @Override
    public String[] csvDegerleri() {
        return new String[]{String.valueOf(id), ad, turAdi, irkAdi, Raporlanabilir.bos(cinsiyet), getYasMetni(),
                String.valueOf(kilo), Raporlanabilir.bos(renk), Raporlanabilir.bos(cipNo),
                kisir ? "Evet" : "Hayır", String.valueOf(saglik), sahipAdi, sahipTelefon};
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }
    public int getSahipId() { return sahipId; }
    public void setSahipId(int sahipId) { this.sahipId = sahipId; }
    public int getIrkId() { return irkId; }
    public void setIrkId(int irkId) { this.irkId = irkId; }
    public Cinsiyet getCinsiyet() { return cinsiyet; }
    public void setCinsiyet(Cinsiyet cinsiyet) { this.cinsiyet = cinsiyet; }
    public LocalDate getDogumTarihi() { return dogumTarihi; }
    public void setDogumTarihi(LocalDate dogumTarihi) { this.dogumTarihi = dogumTarihi; }
    public double getKilo() { return kilo; }
    public void setKilo(double kilo) { this.kilo = kilo; }
    public String getRenk() { return renk; }
    public void setRenk(String renk) { this.renk = renk; }
    public String getCipNo() { return cipNo; }
    public void setCipNo(String cipNo) { this.cipNo = cipNo; }
    public boolean isKisir() { return kisir; }
    public void setKisir(boolean kisir) { this.kisir = kisir; }
    public SaglikDurumu getSaglik() { return saglik; }
    public void setSaglik(SaglikDurumu saglik) { this.saglik = saglik; }
    public String getFotoYolu() { return fotoYolu; }
    public void setFotoYolu(String fotoYolu) { this.fotoYolu = fotoYolu; }
    public String getNotlar() { return notlar; }
    public void setNotlar(String notlar) { this.notlar = notlar; }
    public String getSahipAdi() { return sahipAdi; }
    public void setSahipAdi(String sahipAdi) { this.sahipAdi = sahipAdi; }
    public String getSahipTelefon() { return sahipTelefon; }
    public void setSahipTelefon(String sahipTelefon) { this.sahipTelefon = sahipTelefon; }
    public String getIrkAdi() { return irkAdi; }
    public void setIrkAdi(String irkAdi) { this.irkAdi = irkAdi; }
    public String getIrkRenk() { return irkRenk; }
    public void setIrkRenk(String irkRenk) { this.irkRenk = irkRenk; }
    public String getTurAdi() { return turAdi; }
    public void setTurAdi(String turAdi) { this.turAdi = turAdi; }
    public String getTurIkon() { return turIkon; }
    public void setTurIkon(String turIkon) { this.turIkon = turIkon; }
}
