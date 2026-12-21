package com.vetklinik.util;

import com.vetklinik.model.Kullanici;

/**
 * Açık oturumu tutan yardımcı sınıf (statik alan).
 * Online portalda kimse giriş yapmadığı için kullanıcı null'dır.
 */
public final class Oturum {

    private static Kullanici kullanici;

    private Oturum() { }

    public static void ac(Kullanici k) { kullanici = k; }
    public static void kapat() { kullanici = null; }
    public static Kullanici getKullanici() { return kullanici; }

    /** Günlükte görünecek isim */
    public static String kimlik() {
        return kullanici == null ? "Online Portal" : kullanici.getGorunenAd();
    }
}
