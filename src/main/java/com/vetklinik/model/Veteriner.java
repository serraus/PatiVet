package com.vetklinik.model;

/** KALITIM: Veteriner bir Kisi'dir. */
public class Veteriner extends Kisi {

    private String uzmanlik;
    private String renk = "#7FCDBB";   // avatar rengi
    private double muayeneUcreti = 500;
    // ÖZGEÇMİŞ (profil sayfası)
    private String ozgecmis;
    private String mezunOkul;
    private Integer baslamaYili;   // mesleğe başlama yılı (null olabilir → wrapper)

    public Veteriner() { }

    public Veteriner(int id, String ad, String soyad, String telefon, String uzmanlik) {
        super(id, ad, soyad, telefon);
        this.uzmanlik = uzmanlik;
    }

    /** Üst sınıf metodunu EZME (override): ünvan ekler */
    @Override
    public String getAdSoyad() {
        return "Vet. Hek. " + super.getAdSoyad();
    }

    @Override
    public String bilgiKarti() {
        return String.format("VETERİNER | %s | %s", getAdSoyad(), uzmanlik);
    }

    public Veteriner(int id, String ad, String soyad, String telefon, String uzmanlik, String renk) {
        this(id, ad, soyad, telefon, uzmanlik);
        if (renk != null) this.renk = renk;
    }

    /** "Dr. Deniz Aksoy" → avatar altında kısa ad */
    public String getKisaAd() {
        return "Dr. " + getAd() + " " + getSoyad();
    }

    /** Deneyim yılı başlama yılından hesaplanır (saklanmaz, her yıl kendiliğinden artar) */
    public int getDeneyimYili() {
        return baslamaYili == null ? 0 : Math.max(0, java.time.Year.now().getValue() - baslamaYili);
    }

    public String getOzgecmis() { return ozgecmis; }
    public void setOzgecmis(String ozgecmis) { this.ozgecmis = ozgecmis; }
    public String getMezunOkul() { return mezunOkul; }
    public void setMezunOkul(String mezunOkul) { this.mezunOkul = mezunOkul; }
    public Integer getBaslamaYili() { return baslamaYili; }
    public void setBaslamaYili(Integer baslamaYili) { this.baslamaYili = baslamaYili; }

    public double getMuayeneUcreti() { return muayeneUcreti; }
    public void setMuayeneUcreti(double muayeneUcreti) { this.muayeneUcreti = muayeneUcreti; }
    public String getRenk() { return renk; }
    public void setRenk(String renk) { this.renk = renk; }
    public String getUzmanlik() { return uzmanlik; }
    public void setUzmanlik(String uzmanlik) { this.uzmanlik = uzmanlik; }
}
