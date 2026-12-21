package com.vetklinik.model;

import com.vetklinik.model.Enumlar.MuayeneDurum;
import com.vetklinik.model.Enumlar.RandevuKaynagi;

import java.time.LocalDate;
import java.time.LocalTime;

/** Randevu + muayene kaydı (hasta geçmişi). Comparable → tarih/saate göre sıralanır. */
public class Muayene implements Raporlanabilir, Comparable<Muayene> {

    private int id;
    private int hayvanId;
    private int veterinerId;
    private LocalDate tarih;
    private LocalTime saat;
    private String sikayet;
    private String teshis;
    private String tedavi;
    private Double ates;     // null olabilir → wrapper sınıf
    private Double kilo;
    private double ucret;
    private MuayeneDurum durum = MuayeneDurum.BEKLIYOR;
    private RandevuKaynagi kaynak = RandevuKaynagi.KLINIK;
    private double odenen;      // VIEW'deki alt sorgudan: bu muayene için tahsil edilen toplam

    // VIEW alanları
    private String hayvanAdi;
    private String turAdi;
    private String turIkon;
    private String irkRenk;
    private String sahipAdi;
    private String veterinerAdi;
    private String veterinerRenk;
    private String sahipTel;

    public Muayene() { }

    public Muayene(int hayvanId, int veterinerId, LocalDate tarih, LocalTime saat, String sikayet) {
        this.hayvanId = hayvanId;
        this.veterinerId = veterinerId;
        this.tarih = tarih;
        this.saat = saat;
        this.sikayet = sikayet;
    }

    @Override
    public int compareTo(Muayene o) {
        int c = tarih.compareTo(o.tarih);
        return c != 0 ? c : saat.compareTo(o.saat);
    }

    @Override
    public String[] csvBasliklari() {
        return new String[]{"ID", "Tarih", "Saat", "Hasta", "Tür", "Sahip", "Veteriner", "Şikayet",
                "Teşhis", "Tedavi", "Ateş", "Kilo", "Ücret", "Durum"};
    }

    @Override
    public String[] csvDegerleri() {
        return new String[]{String.valueOf(id), String.valueOf(tarih), String.valueOf(saat), hayvanAdi, turAdi,
                sahipAdi, veterinerAdi, Raporlanabilir.bos(sikayet), Raporlanabilir.bos(teshis),
                Raporlanabilir.bos(tedavi), Raporlanabilir.bos(ates), Raporlanabilir.bos(kilo),
                String.format("%.2f", ucret), String.valueOf(durum)};
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getHayvanId() { return hayvanId; }
    public void setHayvanId(int hayvanId) { this.hayvanId = hayvanId; }
    public int getVeterinerId() { return veterinerId; }
    public void setVeterinerId(int veterinerId) { this.veterinerId = veterinerId; }
    public LocalDate getTarih() { return tarih; }
    public void setTarih(LocalDate tarih) { this.tarih = tarih; }
    public LocalTime getSaat() { return saat; }
    public void setSaat(LocalTime saat) { this.saat = saat; }
    public String getSikayet() { return sikayet; }
    public void setSikayet(String sikayet) { this.sikayet = sikayet; }
    public String getTeshis() { return teshis; }
    public void setTeshis(String teshis) { this.teshis = teshis; }
    public String getTedavi() { return tedavi; }
    public void setTedavi(String tedavi) { this.tedavi = tedavi; }
    public Double getAtes() { return ates; }
    public void setAtes(Double ates) { this.ates = ates; }
    public Double getKilo() { return kilo; }
    public void setKilo(Double kilo) { this.kilo = kilo; }
    public double getUcret() { return ucret; }
    public void setUcret(double ucret) { this.ucret = ucret; }
    public MuayeneDurum getDurum() { return durum; }
    public void setDurum(MuayeneDurum durum) { this.durum = durum; }
    public String getHayvanAdi() { return hayvanAdi; }
    public void setHayvanAdi(String hayvanAdi) { this.hayvanAdi = hayvanAdi; }
    public String getTurAdi() { return turAdi; }
    public void setTurAdi(String turAdi) { this.turAdi = turAdi; }
    public String getTurIkon() { return turIkon; }
    public void setTurIkon(String turIkon) { this.turIkon = turIkon; }
    public String getIrkRenk() { return irkRenk; }
    public void setIrkRenk(String irkRenk) { this.irkRenk = irkRenk; }
    public String getSahipAdi() { return sahipAdi; }
    public void setSahipAdi(String sahipAdi) { this.sahipAdi = sahipAdi; }
    public double getOdenen() { return odenen; }
    public void setOdenen(double odenen) { this.odenen = odenen; }
    /** Kalan borç */
    public double getKalan() { return Math.max(0, ucret - odenen); }
    public Enumlar.OdemeDurumu getOdemeDurumu() { return Enumlar.OdemeDurumu.hesapla(ucret, odenen); }
    public RandevuKaynagi getKaynak() { return kaynak; }
    public void setKaynak(RandevuKaynagi kaynak) { this.kaynak = kaynak; }
    public String getVeterinerRenk() { return veterinerRenk; }
    public void setVeterinerRenk(String veterinerRenk) { this.veterinerRenk = veterinerRenk; }
    public String getSahipTel() { return sahipTel; }
    public void setSahipTel(String sahipTel) { this.sahipTel = sahipTel; }
    public String getVeterinerAdi() { return veterinerAdi; }
    public void setVeterinerAdi(String veterinerAdi) { this.veterinerAdi = veterinerAdi; }
}
