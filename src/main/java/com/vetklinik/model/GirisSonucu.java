package com.vetklinik.model;

import com.vetklinik.model.Enumlar.GirisDurumu;

import java.time.LocalDateTime;

/**
 * RECORD: Personel girişinin sonucu. Başarılıysa kullanıcı dolu,
 * hatalıysa kalan deneme hakkı, kilitliyse kilidin biteceği zaman gelir.
 */
public record GirisSonucu(GirisDurumu durum, Kullanici kullanici, int kalanHak, LocalDateTime kilitBitis) {

    public static GirisSonucu basarili(Kullanici k) { return new GirisSonucu(GirisDurumu.BASARILI, k, 0, null); }
    public static GirisSonucu hatali(int kalan)     { return new GirisSonucu(GirisDurumu.HATALI, null, kalan, null); }
    public static GirisSonucu kilitli(LocalDateTime bitis) { return new GirisSonucu(GirisDurumu.KILITLI, null, 0, bitis); }
    public static GirisSonucu pasif()               { return new GirisSonucu(GirisDurumu.PASIF, null, 0, null); }
}
