package com.vetklinik.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * ŞİFRE GÜVENLİĞİ
 * Şifreler veritabanında asla düz metin tutulmaz. Kayıt biçimi:
 *     pbkdf2$65536$TUZ$ÖZET          (TUZ ve ÖZET Base64)
 *
 *  - TUZ (salt): her şifre için rastgele 16 bayt. Aynı şifreyi kullanan iki kişinin kaydı bile farklı olur,
 *    hazır "rainbow table" saldırıları işe yaramaz.
 *  - PBKDF2 (65.536 tur HMAC-SHA256): özeti bilerek YAVAŞ hesaplar; kaba kuvvetle şifre denemeyi zorlaştırır.
 *  - Karşılaştırma MessageDigest.isEqual ile sabit sürede yapılır (zamanlama saldırısına karşı).
 *
 * Eski sürümde şifreler tuzsuz SHA-256 olarak saklanıyordu. Bu kayıtlar hâlâ doğrulanır ve kullanıcı
 * bir kez giriş yaptığında otomatik olarak yeni biçime çevrilir (KullaniciDao.girisYap).
 */
public final class SifreUtil {

    private static final String ON_EK = "pbkdf2";
    private static final int TUR = 65_536;
    private static final int TUZ_BAYT = 16;
    private static final int ANAHTAR_BIT = 256;
    private static final SecureRandom RASTGELE = new SecureRandom();

    private SifreUtil() { }

    /** Yeni şifre kaydı üretir (her çağrıda farklı tuz → farklı sonuç). */
    public static String hashle(String sifre) {
        byte[] tuz = new byte[TUZ_BAYT];
        RASTGELE.nextBytes(tuz);
        byte[] ozet = pbkdf2(sifre.toCharArray(), tuz, TUR);
        Base64.Encoder b64 = Base64.getEncoder();
        return ON_EK + "$" + TUR + "$" + b64.encodeToString(tuz) + "$" + b64.encodeToString(ozet);
    }

    /** Girilen şifre, kayıtlı özetle eşleşiyor mu? (yeni ve eski biçimi tanır) */
    public static boolean dogrula(String sifre, String kayitli) {
        if (sifre == null || kayitli == null) return false;
        if (eskiBicimMi(kayitli)) {
            return MessageDigest.isEqual(eskiSha256(sifre).getBytes(StandardCharsets.US_ASCII),
                    kayitli.getBytes(StandardCharsets.US_ASCII));
        }
        String[] p = kayitli.split("\\$");
        if (p.length != 4 || !ON_EK.equals(p[0])) return false;
        try {
            int tur = Integer.parseInt(p[1]);
            byte[] tuz = Base64.getDecoder().decode(p[2]);
            byte[] beklenen = Base64.getDecoder().decode(p[3]);
            return MessageDigest.isEqual(pbkdf2(sifre.toCharArray(), tuz, tur), beklenen);
        } catch (IllegalArgumentException e) {   // bozuk kayıt
            return false;
        }
    }

    /** Eski (tuzsuz SHA-256, 64 haneli onaltılık) kayıt mı? */
    public static boolean eskiBicimMi(String kayitli) {
        return kayitli != null && kayitli.matches("[0-9a-f]{64}");
    }

    private static byte[] pbkdf2(char[] sifre, byte[] tuz, int tur) {
        PBEKeySpec spec = new PBEKeySpec(sifre, tuz, tur, ANAHTAR_BIT);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 kullanılamıyor", e);
        } finally {
            spec.clearPassword();   // şifre bellekte gereğinden uzun kalmasın
        }
    }

    /** Sadece eski kayıtları doğrulamak için (yeni kayıt üretmez) */
    private static String eskiSha256(String sifre) {
        try {
            byte[] ozet = MessageDigest.getInstance("SHA-256").digest(sifre.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : ozet) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 bulunamadı", e);
        }
    }
}
