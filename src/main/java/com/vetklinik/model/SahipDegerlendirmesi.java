package com.vetklinik.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * RECORD: Hayvan sahibinin portalda "Değerlendirmelerim" sekmesinde gördüğü kendi değerlendirmesi.
 * İçinde puanları taşıyan Anket record'u vardır (KOMPOZİSYON: record içinde record).
 * Sahip, değerlendirmesini gönderdikten sonra DUZENLEME_SURESI_GUN gün boyunca düzenleyebilir.
 */
public record SahipDegerlendirmesi(int anketId, String muayeneTarihi, String tarih, String duzenleme,
                                   String hayvanAdi, String turIkon, String irkRenk,
                                   int veterinerId, String veterinerAdi, String veterinerRenk,
                                   Anket anket, boolean gizli) {

    /** Gönderdikten sonra kaç gün düzenlenebilir */
    public static final int DUZENLEME_SURESI_GUN = 7;

    private static final DateTimeFormatter ZAMAN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public boolean duzenlendiMi() { return duzenleme != null; }

    /** Düzenleme hakkı bitene kadar kalan gün (0 = bitti). Yönetici gizlediyse düzenlenemez. */
    public long kalanDuzenlemeGunu() {
        if (gizli) return 0;
        try {
            LocalDateTime gonderim = LocalDateTime.parse(tarih, ZAMAN);
            long gecen = ChronoUnit.DAYS.between(gonderim, LocalDateTime.now());
            return Math.max(0, DUZENLEME_SURESI_GUN - gecen);
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public boolean duzenlenebilir() { return kalanDuzenlemeGunu() > 0; }
}
