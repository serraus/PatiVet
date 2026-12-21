package com.vetklinik.util;

import com.vetklinik.exception.GecersizVeriException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Form alanlarını doğrular; hata varsa GecersizVeriException fırlatır. */
public final class Dogrulayici {

    private Dogrulayici() { }

    public static String zorunlu(String alan, String deger) throws GecersizVeriException {
        if (deger == null || deger.trim().isEmpty()) {
            throw new GecersizVeriException(alan, alan + " boş bırakılamaz.");
        }
        return deger.trim();
    }

    /**
     * T.C. Kimlik No resmi algoritma kontrolü açık mı?
     * Demo ve sunumda rastgele 11 haneli numaralar kullanılabilsin diye varsayılan olarak KAPALI.
     * Gerçek kullanımda true yapın: o zaman sadece algoritmaya uyan (gerçek) numaralar kabul edilir.
     */
    public static boolean tcAlgoritmaKontrolu = false;

    /**
     * T.C. Kimlik No kontrolü.
     * Önce boşluk, tire ve nokta temizlenir ("451 819 093 22" → "45181909322").
     * Her zaman: 11 hane, sadece rakam, ilk hane 0 olamaz.
     * Algoritma açıksa ayrıca:
     *   10. hane = ((tek sıradaki ilk 5 hanenin toplamı * 7) - çift sıradaki ilk 4 hanenin toplamı) mod 10,
     *   11. hane = ilk 10 hanenin toplamı mod 10.
     */
    public static String tcNo(String tc) throws GecersizVeriException {
        tc = zorunlu("TC Kimlik No", tc).replaceAll("[\\s.\\-]", "");
        if (!tc.matches("[0-9]+")) {
            throw new GecersizVeriException("TC Kimlik No", "TC Kimlik No sadece rakamlardan oluşmalı.");
        }
        if (tc.length() != 11) {
            throw new GecersizVeriException("TC Kimlik No", "TC Kimlik No 11 haneli olmalı (şu an " + tc.length() + " hane).");
        }
        if (tc.charAt(0) == '0') {
            throw new GecersizVeriException("TC Kimlik No", "TC Kimlik No 0 ile başlayamaz.");
        }
        if (tcAlgoritmaKontrolu && !tcAlgoritmayaUygun(tc)) {
            throw new GecersizVeriException("TC Kimlik No", "Bu numara T.C. Kimlik No algoritmasına uymuyor "
                    + "(son iki hane kontrol hanesidir). Lütfen numarayı kontrol edin.");
        }
        return tc;
    }

    /** Resmi algoritma: 10. ve 11. haneler kontrol hanesidir. */
    public static boolean tcAlgoritmayaUygun(String tc) {
        if (tc == null || !tc.matches("[1-9][0-9]{10}")) return false;
        int[] d = new int[11];
        for (int i = 0; i < 11; i++) d[i] = tc.charAt(i) - '0';
        int tek = d[0] + d[2] + d[4] + d[6] + d[8];
        int cift = d[1] + d[3] + d[5] + d[7];
        int h10 = ((tek * 7 - cift) % 10 + 10) % 10;
        int toplam = 0;
        for (int i = 0; i < 10; i++) toplam += d[i];
        return d[9] == h10 && d[10] == toplam % 10;
    }

    public static String telefon(String tel) throws GecersizVeriException {
        tel = zorunlu("Telefon", tel).replaceAll("[\\s()-]", "");
        if (!tel.matches("0?5[0-9]{9}")) {
            throw new GecersizVeriException("Telefon", "Telefon 05XXXXXXXXX biçiminde olmalı.");
        }
        return tel.startsWith("0") ? tel : "0" + tel;
    }

    /** Ondalık sayı ("4,5" veya "4.5") ve aralık kontrolü. Boşsa null döner. */
    public static Double ondalik(String alan, String metin, double min, double max) throws GecersizVeriException {
        if (metin == null || metin.trim().isEmpty()) return null;
        try {
            double d = Double.parseDouble(metin.trim().replace(',', '.'));
            if (d < min || d > max) {
                throw new GecersizVeriException(alan, alan + " " + min + " ile " + max + " arasında olmalı.");
            }
            return d;
        } catch (NumberFormatException e) {
            throw new GecersizVeriException(alan, alan + " sayı olmalı (ör. 4,5).");
        }
    }

    /** E-posta isteğe bağlı; girildiyse biçimi kontrol edilir. */
    public static String email(String email) throws GecersizVeriException {
        if (email == null || email.trim().isEmpty()) return null;
        email = email.trim();
        if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            throw new GecersizVeriException("E-posta", "Geçerli bir e-posta adresi giriniz.");
        }
        return email;
    }

    /** Mikroçip numarası isteğe bağlı; girildiyse 15 haneli olmalı (ISO 11784). */
    public static String cipNo(String cip) throws GecersizVeriException {
        if (cip == null || cip.trim().isEmpty()) return null;
        cip = cip.replaceAll("\\s", "");
        if (!cip.matches("[0-9]{15}")) {
            throw new GecersizVeriException("Çip No", "Mikroçip numarası 15 haneli olmalı.");
        }
        return cip;
    }

    // ------------------- KART (DEMO ÖDEME) -------------------

    /**
     * Kart numarası: boşluklar temizlenir, 16 hane ve LUHN algoritması kontrol edilir.
     * Luhn: sağdan itibaren her ikinci hane 2 ile çarpılır (9'dan büyükse 9 çıkarılır), toplam 10'a bölünmeli.
     */
    public static String kartNo(String no) throws GecersizVeriException {
        no = zorunlu("Kart numarası", no).replaceAll("[\\s-]", "");
        if (!no.matches("[0-9]{16}")) {
            throw new GecersizVeriException("Kart numarası", "Kart numarası 16 haneli olmalı.");
        }
        int toplam = 0;
        for (int i = 0; i < 16; i++) {
            int h = no.charAt(15 - i) - '0';
            if (i % 2 == 1) {
                h *= 2;
                if (h > 9) h -= 9;
            }
            toplam += h;
        }
        if (toplam % 10 != 0) {
            throw new GecersizVeriException("Kart numarası", "Kart numarası geçerli görünmüyor. Deneme için 4242 4242 4242 4242 kullanabilir ya da \"Deneme kartını doldur\" düğmesine basabilirsiniz.");
        }
        return no;
    }

    /** Son kullanma tarihi "AA/YY" ve geçmemiş olmalı */
    public static void sonKullanma(String s) throws GecersizVeriException {
        s = zorunlu("Son kullanma tarihi", s);
        if (!s.matches("(0[1-9]|1[0-2])/[0-9]{2}")) {
            throw new GecersizVeriException("Son kullanma", "Son kullanma tarihi AA/YY biçiminde olmalı (ör. 08/28).");
        }
        java.time.YearMonth ay = java.time.YearMonth.of(2000 + Integer.parseInt(s.substring(3)), Integer.parseInt(s.substring(0, 2)));
        if (ay.isBefore(java.time.YearMonth.now())) {
            throw new GecersizVeriException("Son kullanma", "Kartın son kullanma tarihi geçmiş.");
        }
    }

    public static void cvv(String s) throws GecersizVeriException {
        if (s == null || !s.trim().matches("[0-9]{3}")) {
            throw new GecersizVeriException("CVV", "CVV kartın arkasındaki 3 haneli koddur.");
        }
    }

    public static LocalDate tarih(String alan, String metin) throws GecersizVeriException {
        try {
            return LocalDate.parse(zorunlu(alan, metin));
        } catch (DateTimeParseException e) {
            throw new GecersizVeriException(alan, alan + " YYYY-AA-GG biçiminde olmalı (ör. 2026-12-25).");
        }
    }

    // ---------------------------------------------------------------- MASKELEME (kişisel veri koruma)

    /** "45181909322" → "451******22": listelerde TC'nin tamamı görünmez */
    public static String tcMaskele(String tc) {
        if (tc == null || tc.length() < 6) return tc;
        return tc.substring(0, 3) + "*".repeat(tc.length() - 5) + tc.substring(tc.length() - 2);
    }

    /** "Ayşe Kara" → "Ayşe K." : yorumlarda sahibin soyadı gizlenir */
    public static String isimMaskele(String adSoyad) {
        if (adSoyad == null || adSoyad.isBlank()) return "Bir hayvan sahibi";
        String[] p = adSoyad.trim().split("\\s+");
        if (p.length == 1) return p[0];
        return p[0] + " " + p[p.length - 1].substring(0, 1).toUpperCase(java.util.Locale.forLanguageTag("tr")) + ".";
    }

    /** 10 ya da daha fazla rakam (aralarında boşluk, tire, nokta olabilir): telefon / TC / kart numarası */
    private static final java.util.regex.Pattern UZUN_NUMARA = java.util.regex.Pattern.compile("(\\d[\\s.\\-]?){10,}");
    private static final java.util.regex.Pattern EPOSTA = java.util.regex.Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+");

    /**
     * Herkese açık yayınlanabilecek yorumda KİŞİSEL VERİ olmasın (KVKK):
     * telefon, TC kimlik ya da kart numarası gibi uzun rakam dizileri ve e-posta adresi reddedilir.
     */
    public static void yorum(String yorum) throws GecersizVeriException {
        if (yorum == null || yorum.isBlank()) return;
        if (UZUN_NUMARA.matcher(yorum).find()) {
            throw new GecersizVeriException("Yorum", "Yorumunuzda telefon, TC kimlik ya da kart numarası olmamalı. "
                    + "Güvenliğiniz için lütfen kişisel bilgilerinizi çıkarın.");
        }
        if (EPOSTA.matcher(yorum).find()) {
            throw new GecersizVeriException("Yorum", "Yorumunuzda e-posta adresi olmamalı. Lütfen kişisel bilgilerinizi çıkarın.");
        }
    }
}
