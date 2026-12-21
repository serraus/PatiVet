package com.vetklinik.model;

/**
 * Rozet olarak renkli gösterilebilen değerler (ör. sağlık durumu, muayene durumu).
 * ENUM'LAR DA ARAYÜZ UYGULAYABİLİR → tablo hücre çizicisi tek kodla hepsini boyar.
 */
public interface Renkli {
    int getRenk();
}
