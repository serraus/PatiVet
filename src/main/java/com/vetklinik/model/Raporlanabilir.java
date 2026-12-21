package com.vetklinik.model;

/** ARAYÜZ: CSV'ye aktarılabilen her sınıf bunu uygular. */
public interface Raporlanabilir {

    String[] csvBasliklari();

    String[] csvDegerleri();

    /** default metot (Java 8+) */
    default String csvSatiri() {
        return String.join(";", csvDegerleri());
    }

    /** static yardımcı metot (Java 8+) */
    static String bos(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
