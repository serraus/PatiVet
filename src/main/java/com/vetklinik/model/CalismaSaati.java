package com.vetklinik.model;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * RECORD (Java 16+): Hekimin bir gündeki çalışma aralığı.
 * Kurucu, getter, equals, hashCode ve toString derleyici tarafından üretilir.
 */
public record CalismaSaati(int veterinerId, DayOfWeek gun, LocalTime baslangic, LocalTime bitis) {

    /** Kompakt kurucu: geçersiz aralığı engeller */
    public CalismaSaati {
        if (!baslangic.isBefore(bitis)) throw new IllegalArgumentException("Başlangıç saati bitişten önce olmalı");
    }

    public String gunAdi() {
        return gun.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("tr"));
    }

    @Override
    public String toString() {
        return gunAdi() + " " + baslangic + "–" + bitis;
    }
}
