package com.vetklinik.dao;

import com.vetklinik.model.Enumlar.Rol;
import com.vetklinik.model.GirisSonucu;
import com.vetklinik.model.Kullanici;
import com.vetklinik.util.SifreUtil;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Personel hesapları: giriş, listeleme, ekleme, pasifleştirme, şifre sıfırlama.
 *
 * GÜVENLİK
 *  - Şifre PBKDF2 + tuz ile doğrulanır (SifreUtil). Eski SHA-256 kaydı girişte otomatik yükseltilir.
 *  - Art arda MAKS_HATA kez yanlış şifre girilirse hesap KILIT_DAKIKA dakika kilitlenir (kaba kuvvet saldırısına karşı).
 *  - Var olmayan kullanıcı adı ile yanlış şifre AYNI mesajı verir: dışarıdan hangi hesabın var olduğu anlaşılmaz.
 */
public class KullaniciDao extends TemelDao {

    public static final int MAKS_HATA = 5;
    public static final int KILIT_DAKIKA = 5;
    private static final DateTimeFormatter DB = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SatirEsleyici<Kullanici> esleyici = rs -> {
        int vet = rs.getInt("veteriner_id");
        Integer vetId = rs.wasNull() ? null : vet;
        String kilit = rs.getString("kilit_bitis");
        return new Kullanici(rs.getInt("id"), rs.getString("kullanici_adi"), rs.getString("gorunen_ad"),
                Rol.valueOf(rs.getString("rol")), vetId, rs.getInt("aktif") == 1,
                rs.getString("son_giris"), kilit == null ? null : LocalDateTime.parse(kilit, DB));
    };

    /** Giriş için gereken satır: kullanıcı + şifre özeti + hata sayacı */
    private record HesapSatiri(Kullanici kullanici, String sifreHash, int hataliDeneme) { }

    private Optional<HesapSatiri> hesap(String kullaniciAdi) throws SQLException {
        return tek("SELECT * FROM kullanicilar WHERE kullanici_adi=?",
                rs -> new HesapSatiri(esleyici.esle(rs), rs.getString("sifre_hash"), rs.getInt("hatali_deneme")),
                kullaniciAdi);
    }

    /**
     * Girişi dener. Sıra önemli: önce kilit, sonra pasiflik, en son şifre kontrolü yapılır.
     * Kilitliyken doğru şifre bile kabul edilmez.
     */
    public GirisSonucu girisYap(String kullaniciAdi, String sifre) throws SQLException {
        Optional<HesapSatiri> h = hesap(kullaniciAdi);
        if (h.isEmpty()) {
            SifreUtil.hashle(sifre);   // aynı süreyi harcasın: olmayan hesap hızlı cevapla belli olmasın
            GunlukDao.yaz("Güvenlik", "Hatalı giriş denemesi (bilinmeyen kullanıcı): @" + kullaniciAdi);
            return GirisSonucu.hatali(-1);
        }
        Kullanici k = h.get().kullanici();
        if (k.isKilitli()) return GirisSonucu.kilitli(k.getKilitBitis());
        if (!SifreUtil.dogrula(sifre, h.get().sifreHash())) {
            int hata = h.get().hataliDeneme() + 1;
            if (hata >= MAKS_HATA) {
                LocalDateTime bitis = LocalDateTime.now().plusMinutes(KILIT_DAKIKA);
                calistir("UPDATE kullanicilar SET hatali_deneme=0, kilit_bitis=? WHERE id=?", bitis.format(DB), k.getId());
                GunlukDao.yaz("Güvenlik", "@" + kullaniciAdi + " hesabı " + MAKS_HATA + " hatalı denemeden sonra "
                        + KILIT_DAKIKA + " dk kilitlendi");
                return GirisSonucu.kilitli(bitis);
            }
            calistir("UPDATE kullanicilar SET hatali_deneme=? WHERE id=?", hata, k.getId());
            GunlukDao.yaz("Güvenlik", "Hatalı giriş denemesi: @" + kullaniciAdi);
            return GirisSonucu.hatali(MAKS_HATA - hata);
        }
        if (!k.isAktif()) return GirisSonucu.pasif();
        // Başarılı: sayaç sıfırlanır; şifre eski biçimdeyse PBKDF2'ye yükseltilir
        String yeniHash = SifreUtil.eskiBicimMi(h.get().sifreHash()) ? SifreUtil.hashle(sifre) : h.get().sifreHash();
        calistir("UPDATE kullanicilar SET hatali_deneme=0, kilit_bitis=NULL, son_giris=datetime('now','localtime'), "
                + "sifre_hash=? WHERE id=?", yeniHash, k.getId());
        return GirisSonucu.basarili(k);
    }

    /** Ekran kilidini açarken: oturumdaki kullanıcının şifresi doğru mu? */
    public boolean sifreDogrula(int kullaniciId, String sifre) throws SQLException {
        Optional<String> hash = tek("SELECT sifre_hash FROM kullanicilar WHERE id=? AND aktif=1",
                rs -> rs.getString(1), kullaniciId);
        return hash.isPresent() && SifreUtil.dogrula(sifre, hash.get());
    }

    public List<Kullanici> tumu() throws SQLException {
        return liste("SELECT * FROM kullanicilar ORDER BY aktif DESC, rol, gorunen_ad", esleyici);
    }

    public void ekle(String kullaniciAdi, String sifre, String gorunenAd, Rol rol, Integer veterinerId) throws SQLException {
        calistir("INSERT INTO kullanicilar(kullanici_adi, sifre_hash, gorunen_ad, rol, veteriner_id) VALUES (?,?,?,?,?)",
                kullaniciAdi, SifreUtil.hashle(sifre), gorunenAd, rol, veterinerId);
    }

    public void guncelle(int id, String gorunenAd, Rol rol, Integer veterinerId) throws SQLException {
        calistir("UPDATE kullanicilar SET gorunen_ad=?, rol=?, veteriner_id=? WHERE id=?", gorunenAd, rol, veterinerId, id);
    }

    public void aktifYap(int id, boolean aktif) throws SQLException {
        calistir("UPDATE kullanicilar SET aktif=? WHERE id=?", aktif, id);
    }

    /** Yönetici şifre sıfırlayınca hesabın kilidi de açılır */
    public void sifreSifirla(int id, String yeniSifre) throws SQLException {
        calistir("UPDATE kullanicilar SET sifre_hash=?, hatali_deneme=0, kilit_bitis=NULL WHERE id=?",
                SifreUtil.hashle(yeniSifre), id);
    }

    public void kilidiKaldir(int id) throws SQLException {
        calistir("UPDATE kullanicilar SET hatali_deneme=0, kilit_bitis=NULL WHERE id=?", id);
    }

    /** Son aktif yöneticinin kilitlenmesini önlemek için */
    public int aktifYoneticiSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM kullanicilar WHERE rol='ADMIN' AND aktif=1");
    }

    // ---- Güvenlik ekranı göstergeleri ----

    public int kilitliSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM kullanicilar WHERE kilit_bitis > datetime('now','localtime')");
    }

    /** Henüz yeni (tuzlu) biçime geçmemiş şifre sayısı */
    public int eskiSifreSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM kullanicilar WHERE sifre_hash NOT LIKE 'pbkdf2$%'");
    }

    public int toplam() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM kullanicilar");
    }
}
