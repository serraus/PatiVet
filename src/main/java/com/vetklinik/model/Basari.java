package com.vetklinik.model;

import com.vetklinik.model.Enumlar.BasariTuru;

import java.time.Year;

/**
 * RECORD: Hekimin özgeçmişindeki bir başarı (ödül, sertifika, eğitim, yayın, kongre).
 * Kompakt kurucu geçersiz veriyi daha nesne oluşurken reddeder.
 */
public record Basari(int id, int veterinerId, int yil, BasariTuru tur, String baslik, String aciklama) {

    public Basari {
        if (yil < 1950 || yil > Year.now().getValue() + 1) throw new IllegalArgumentException("Yıl 1950 ile bu yıl arasında olmalı");
        if (baslik == null || baslik.isBlank()) throw new IllegalArgumentException("Başlık boş olamaz");
        if (tur == null) throw new IllegalArgumentException("Tür seçilmeli");
        baslik = baslik.trim();
    }
}
