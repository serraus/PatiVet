package com.vetklinik.exception;

/**
 * KENDİ İSTİSNA SINIFIMIZ (custom checked exception).
 * Form doğrulaması başarısız olduğunda fırlatılır.
 */
public class GecersizVeriException extends Exception {

    private final String alan;

    public GecersizVeriException(String alan, String mesaj) {
        super(mesaj);
        this.alan = alan;
    }

    public String getAlan() { return alan; }
}
