package com.vetklinik.dao;

import com.vetklinik.model.Enumlar.ErisimIslemi;
import com.vetklinik.model.Enumlar.KayitTuru;
import com.vetklinik.model.ErisimKaydi;
import com.vetklinik.model.Kullanici;
import com.vetklinik.util.Oturum;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * DENETİM İZİ (audit log): hasta, sahip ve muayene kayıtlarına yapılan her erişim burada tutulur.
 * Bu kayıtlar ekrandan silinemez/düzenlenemez; yönetici "kim, neye, ne zaman baktı?" sorusunu cevaplayabilir.
 */
public class ErisimDao extends TemelDao {

    /** Bir kişinin 1 saatte bundan fazla farklı kayda bakması "olağandışı" sayılır */
    public static final int OLAGANDISI_ESIK = 15;

    private final SatirEsleyici<ErisimKaydi> esleyici = rs -> new ErisimKaydi(rs.getString("zaman"),
            rs.getString("kullanici"), rs.getString("rol"), ErisimIslemi.valueOf(rs.getString("islem")),
            KayitTuru.valueOf(rs.getString("kayit_turu")), rs.getInt("kayit_id"), rs.getString("aciklama"));

    /**
     * Erişimi kaydeder. Günlük yazılamasa bile asıl işlem durmasın diye hata yutulur.
     * Oturumdaki kullanıcı (Oturum) otomatik eklenir; dışarıdan kullanıcı adı verilemez.
     */
    public static void kaydet(ErisimIslemi islem, KayitTuru tur, int kayitId, String aciklama) {
        Kullanici k = Oturum.getKullanici();
        try {
            new ErisimDao().calistir("INSERT INTO erisim_kayitlari(zaman, kullanici_id, kullanici, rol, islem, kayit_turu, kayit_id, aciklama) "
                    + "VALUES (datetime('now','localtime'),?,?,?,?,?,?,?)",
                    k == null ? null : k.getId(), Oturum.kimlik(), k == null ? null : k.getRol(), islem, tur, kayitId, aciklama);
        } catch (SQLException e) {
            System.err.println("Erişim kaydı yazılamadı: " + e.getMessage());
        }
    }

    /** Son erişimler; islem null ise hepsi */
    public List<ErisimKaydi> son(ErisimIslemi islem, int adet) throws SQLException {
        if (islem == null) {
            return liste("SELECT * FROM erisim_kayitlari ORDER BY zaman DESC, id DESC LIMIT ?", esleyici, adet);
        }
        return liste("SELECT * FROM erisim_kayitlari WHERE islem=? ORDER BY zaman DESC, id DESC LIMIT ?", esleyici, islem, adet);
    }

    /** Tek bir kaydın erişim geçmişi (hasta kartındaki "Kimler baktı?" sekmesi) */
    public List<ErisimKaydi> kaydinGecmisi(KayitTuru tur, int kayitId, int adet) throws SQLException {
        return liste("SELECT * FROM erisim_kayitlari WHERE kayit_turu=? AND kayit_id=? ORDER BY zaman DESC, id DESC LIMIT ?",
                esleyici, tur, kayitId, adet);
    }

    public int bugunSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM erisim_kayitlari WHERE date(zaman) = date('now','localtime')");
    }

    /** Bugün kişi başına erişim sayısı (grafik için) — GROUP BY */
    public Map<String, Double> bugunKisiBasina() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (Object[] r : liste("SELECT kullanici, COUNT(*) FROM erisim_kayitlari WHERE date(zaman) = date('now','localtime') "
                + "GROUP BY kullanici ORDER BY 2 DESC", rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            m.put((String) r[0], (Double) r[1]);
        }
        return m;
    }

    /** Son 1 saatte eşikten fazla FARKLI kayda bakan kullanıcılar (COUNT DISTINCT + HAVING) */
    public Map<String, Integer> olagandisiErisimler() throws SQLException {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (Object[] r : liste("SELECT kullanici, COUNT(DISTINCT kayit_turu || kayit_id) AS farkli FROM erisim_kayitlari "
                + "WHERE islem='GORUNTULEME' AND zaman >= datetime('now','localtime','-1 hour') "
                + "GROUP BY kullanici HAVING farkli > ? ORDER BY farkli DESC",
                rs -> new Object[]{rs.getString(1), rs.getInt(2)}, OLAGANDISI_ESIK)) {
            m.put((String) r[0], (Integer) r[1]);
        }
        return m;
    }
}
