package com.vetklinik.dao;

import com.vetklinik.model.IslemKaydi;
import com.vetklinik.util.Oturum;

import java.sql.SQLException;
import java.util.List;

/** Yöneticinin "genel işleyiş" takibi için işlem günlüğü. */
public class GunlukDao extends TemelDao {

    /**
     * Günlüğe yazar. Günlük yazılamasa bile asıl işlem bozulmasın diye hata yutulur
     * (sadece konsola yazılır).
     */
    public static void yaz(String islem) {
        yaz(Oturum.kimlik(), islem);
    }

    /** OVERLOAD: oturum açılmadan önceki olaylar için (ör. "Güvenlik" adına hatalı giriş kaydı) */
    public static void yaz(String kim, String islem) {
        try {
            new GunlukDao().calistir("INSERT INTO islem_gunlugu(zaman, kullanici, islem) "
                    + "VALUES (datetime('now','localtime'),?,?)", kim, islem);
        } catch (SQLException e) {
            System.err.println("Günlük yazılamadı: " + e.getMessage());
        }
    }

    /** Son 24 saatteki hatalı giriş denemesi sayısı (güvenlik ekranı) */
    public int hataliGirisSayisi24s() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM islem_gunlugu WHERE kullanici='Güvenlik' AND islem LIKE 'Hatalı giriş%' "
                + "AND zaman >= datetime('now','localtime','-1 day')");
    }

    /** Güvenlik olayları (hatalı giriş, kilitlenme, yedek, kilit açma) */
    public List<IslemKaydi> guvenlikOlaylari(int adet) throws SQLException {
        return liste("SELECT zaman, kullanici, islem FROM islem_gunlugu WHERE kullanici='Güvenlik' "
                + "OR islem LIKE '%kilit%' OR islem LIKE '%yedek%' ORDER BY zaman DESC, id DESC LIMIT ?",
                rs -> new IslemKaydi(rs.getString(1), rs.getString(2), rs.getString(3)), adet);
    }

    public List<IslemKaydi> son(int adet) throws SQLException {
        return liste("SELECT zaman, kullanici, islem FROM islem_gunlugu ORDER BY zaman DESC, id DESC LIMIT ?",
                rs -> new IslemKaydi(rs.getString(1), rs.getString(2), rs.getString(3)), adet);
    }
}
