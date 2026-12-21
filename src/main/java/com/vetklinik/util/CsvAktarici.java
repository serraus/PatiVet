package com.vetklinik.util;

import com.vetklinik.model.Raporlanabilir;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * DOSYA İŞLEMLERİ + GENERIC METOT.
 * Raporlanabilir arayüzünü uygulayan HER türü (Hasta, Doktor, Randevu) CSV'ye yazar.
 */
public final class CsvAktarici {

    private CsvAktarici() { }

    public static <T extends Raporlanabilir> int aktar(List<T> liste, File dosya) throws IOException {
        if (liste.isEmpty()) {
            return 0;
        }
        // try-with-resources: dosya otomatik kapanır
        try (BufferedWriter w = Files.newBufferedWriter(dosya.toPath(), StandardCharsets.UTF_8)) {
            w.write('﻿'); // BOM: Excel Türkçe karakterleri doğru göstersin
            w.write(String.join(";", liste.get(0).csvBasliklari()));
            w.newLine();
            for (T kayit : liste) {
                w.write(kayit.csvSatiri());
                w.newLine();
            }
        }
        return liste.size();
    }
}
