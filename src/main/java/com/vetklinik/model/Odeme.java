package com.vetklinik.model;

import com.vetklinik.model.Enumlar.OdemeKaydiDurumu;
import com.vetklinik.model.Enumlar.OdemeYontemi;
import com.vetklinik.model.Enumlar.RandevuKaynagi;

/**
 * Bir tahsilat kaydı. Raporlanabilir → CSV'ye aktarılabilir.
 * GÜVENLİK: Kart numarasının tamamı ve CVV hiçbir yerde tutulmaz; sadece son 4 hane saklanır.
 */
public class Odeme implements Raporlanabilir {

    private int id;
    private int muayeneId;
    private double tutar;
    private OdemeYontemi yontem;
    private RandevuKaynagi kanal = RandevuKaynagi.KLINIK;   // ödeme nereden yapıldı (enum yeniden kullanımı)
    private OdemeKaydiDurumu durum = OdemeKaydiDurumu.ODENDI;
    private String kartSon4;
    private String zaman;
    private String alan;

    // VIEW alanları
    private String hayvanAdi, turIkon, irkRenk, sahipAdi, sahipTel, veterinerAdi, muayeneTarihi;

    public Odeme() { }

    public Odeme(int muayeneId, double tutar, OdemeYontemi yontem, RandevuKaynagi kanal, String kartSon4) {
        this.muayeneId = muayeneId;
        this.tutar = tutar;
        this.yontem = yontem;
        this.kanal = kanal;
        this.kartSon4 = kartSon4;
    }

    /** "**** 4242" ya da "-" */
    public String getKartMaskeli() {
        return kartSon4 == null ? "-" : "•••• " + kartSon4;
    }

    /** Tabloda kısa gösterim: "•4242" */
    public String getKartKisa() {
        return kartSon4 == null ? "-" : "•" + kartSon4;
    }

    @Override
    public String[] csvBasliklari() {
        return new String[]{"ID", "Zaman", "Sahip", "Telefon", "Hasta", "Muayene tarihi", "Hekim", "Tutar", "Yöntem",
                "Kanal", "Kart", "Alan", "Durum"};
    }

    @Override
    public String[] csvDegerleri() {
        return new String[]{String.valueOf(id), zaman, sahipAdi, sahipTel, hayvanAdi, muayeneTarihi, veterinerAdi,
                String.format("%.2f", tutar), String.valueOf(yontem), String.valueOf(kanal), getKartMaskeli(), alan,
                String.valueOf(durum)};
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getMuayeneId() { return muayeneId; }
    public void setMuayeneId(int muayeneId) { this.muayeneId = muayeneId; }
    public double getTutar() { return tutar; }
    public void setTutar(double tutar) { this.tutar = tutar; }
    public OdemeYontemi getYontem() { return yontem; }
    public void setYontem(OdemeYontemi yontem) { this.yontem = yontem; }
    public RandevuKaynagi getKanal() { return kanal; }
    public void setKanal(RandevuKaynagi kanal) { this.kanal = kanal; }
    public OdemeKaydiDurumu getDurum() { return durum; }
    public void setDurum(OdemeKaydiDurumu durum) { this.durum = durum; }
    public String getKartSon4() { return kartSon4; }
    public void setKartSon4(String kartSon4) { this.kartSon4 = kartSon4; }
    public String getZaman() { return zaman; }
    public void setZaman(String zaman) { this.zaman = zaman; }
    public String getAlan() { return alan; }
    public void setAlan(String alan) { this.alan = alan; }
    public String getHayvanAdi() { return hayvanAdi; }
    public void setHayvanAdi(String s) { this.hayvanAdi = s; }
    public String getTurIkon() { return turIkon; }
    public void setTurIkon(String s) { this.turIkon = s; }
    public String getIrkRenk() { return irkRenk; }
    public void setIrkRenk(String s) { this.irkRenk = s; }
    public String getSahipAdi() { return sahipAdi; }
    public void setSahipAdi(String s) { this.sahipAdi = s; }
    public String getSahipTel() { return sahipTel; }
    public void setSahipTel(String s) { this.sahipTel = s; }
    public String getVeterinerAdi() { return veterinerAdi; }
    public void setVeterinerAdi(String s) { this.veterinerAdi = s; }
    public String getMuayeneTarihi() { return muayeneTarihi; }
    public void setMuayeneTarihi(String s) { this.muayeneTarihi = s; }
}
