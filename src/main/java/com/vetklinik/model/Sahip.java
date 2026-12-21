package com.vetklinik.model;

/** Hayvan sahibi. KALITIM: Sahip bir Kisi'dir. */
public class Sahip extends Kisi implements Raporlanabilir {

    private String tcNo;
    private String email;
    private String adres;
    private int hayvanSayisi;   // alt sorgu (COUNT) ile doldurulur
    private String kvkkOnay;    // KVKK aydınlatma onayının alındığı zaman (null → onay yok)

    public Sahip() { }

    public Sahip(int id, String tcNo, String ad, String soyad, String telefon, String email, String adres) {
        super(id, ad, soyad, telefon);
        this.tcNo = tcNo;
        this.email = email;
        this.adres = adres;
    }

    @Override
    public String bilgiKarti() {
        return String.format("SAHİP | %s | Tel: %s | %d hayvan", getAdSoyad(), getTelefon(), hayvanSayisi);
    }

    @Override
    public String[] csvBasliklari() {
        return new String[]{"ID", "TC", "Ad", "Soyad", "Telefon", "E-posta", "Adres", "Hayvan Sayısı"};
    }

    @Override
    public String[] csvDegerleri() {
        return new String[]{String.valueOf(getId()), tcNo, getAd(), getSoyad(), getTelefon(),
                Raporlanabilir.bos(email), Raporlanabilir.bos(adres), String.valueOf(hayvanSayisi)};
    }

    public String getKvkkOnay() { return kvkkOnay; }
    public void setKvkkOnay(String kvkkOnay) { this.kvkkOnay = kvkkOnay; }
    public boolean kvkkOnayliMi() { return kvkkOnay != null && !kvkkOnay.isBlank(); }

    public String getTcNo() { return tcNo; }
    public void setTcNo(String tcNo) { this.tcNo = tcNo; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAdres() { return adres; }
    public void setAdres(String adres) { this.adres = adres; }
    public int getHayvanSayisi() { return hayvanSayisi; }
    public void setHayvanSayisi(int hayvanSayisi) { this.hayvanSayisi = hayvanSayisi; }
}
