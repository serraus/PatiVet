package com.vetklinik.model;

import com.vetklinik.model.Enumlar.Rol;

import java.time.LocalDateTime;

/** Sisteme giriş yapan personel (yönetici, sekreter, veteriner hekim). */
public class Kullanici {

    private final int id;
    private final String kullaniciAdi;
    private final String gorunenAd;
    private final Rol rol;
    private final Integer veterinerId;   // sadece hekim hesaplarında dolu (null olabilir → wrapper)
    private final boolean aktif;
    private final String sonGiris;              // "2026-12-15 14:30:00" ya da null
    private final LocalDateTime kilitBitis;     // hatalı girişlerden sonra kilitliyse bitiş zamanı

    public Kullanici(int id, String kullaniciAdi, String gorunenAd, Rol rol) {
        this(id, kullaniciAdi, gorunenAd, rol, null, true);
    }

    public Kullanici(int id, String kullaniciAdi, String gorunenAd, Rol rol, Integer veterinerId, boolean aktif) {
        this(id, kullaniciAdi, gorunenAd, rol, veterinerId, aktif, null, null);
    }

    /** OVERLOAD: güvenlik bilgileriyle birlikte (personel listesi için) */
    public Kullanici(int id, String kullaniciAdi, String gorunenAd, Rol rol, Integer veterinerId, boolean aktif,
                     String sonGiris, LocalDateTime kilitBitis) {
        this.id = id;
        this.kullaniciAdi = kullaniciAdi;
        this.gorunenAd = gorunenAd;
        this.rol = rol;
        this.veterinerId = veterinerId;
        this.aktif = aktif;
        this.sonGiris = sonGiris;
        this.kilitBitis = kilitBitis;
    }

    public int getId() { return id; }
    public String getKullaniciAdi() { return kullaniciAdi; }
    public String getGorunenAd() { return gorunenAd; }
    public Rol getRol() { return rol; }
    public Integer getVeterinerId() { return veterinerId; }
    public boolean isAktif() { return aktif; }
    public String getSonGiris() { return sonGiris; }
    public LocalDateTime getKilitBitis() { return kilitBitis; }

    /** Hesap şu an hatalı giriş kilidinde mi? */
    public boolean isKilitli() { return kilitBitis != null && kilitBitis.isAfter(LocalDateTime.now()); }

    /** Hekim hesabı mı ve bir hekim kaydına bağlı mı? */
    public boolean hekimMi() { return rol == Rol.VETERINER && veterinerId != null; }

    @Override public String toString() { return gorunenAd + " (" + kullaniciAdi + ")"; }
}
