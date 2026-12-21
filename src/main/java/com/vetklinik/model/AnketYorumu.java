package com.vetklinik.model;

/**
 * RECORD: Ekranda gösterilen anket yorumu. Sahibin adı MASKELİ gelir ("Ayşe K."),
 * böylece yorumlar hekim profilinde yayınlansa bile kimlik açığa çıkmaz.
 * gizli=true: yönetici yorumu yayından kaldırmış (moderasyon); herkese açık listelerde görünmez.
 */
public record AnketYorumu(String tarih, double puan, int tavsiye, String yorum, String sahipKisaAd,
                          String hayvanAdi, String turIkon, String irkRenk,
                          int veterinerId, String veterinerAdi, String veterinerRenk, boolean yayinIzni,
                          int anketId, boolean gizli) { }
