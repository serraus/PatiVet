package com.vetklinik.dao;

import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Anket;
import com.vetklinik.model.AnketYorumu;
import com.vetklinik.model.HekimDurumu;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.PuanOzeti;
import com.vetklinik.model.SahipDegerlendirmesi;
import com.vetklinik.model.Veteriner;
import com.vetklinik.util.Dogrulayici;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MEMNUNİYET ANKETİ
 * Hayvan sahibi, tamamlanan muayenesini online portaldan bir kez değerlendirir.
 * Güvenlik: anket yalnızca muayene O SAHİBİN hayvanına aitse, TAMAMLANDI durumundaysa ve
 * daha önce doldurulmamışsa kaydedilir (UNIQUE muayene_id + alt sorgulu kontrol).
 */
public class AnketDao extends TemelDao {

    /** Muayeneden sonra en fazla bu kadar gün içinde anket doldurulabilir */
    public static final int ANKET_SURESI_GUN = 90;

    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final VeterinerDao veterinerDao = new VeterinerDao();

    /** Sahibin değerlendirmesini bekleyen (tamamlanmış, anketi yok, süresi geçmemiş) muayeneleri */
    public List<Muayene> bekleyenler(int sahipId) throws SQLException {
        return muayeneDao.sahibinAnketBekleyenleri(sahipId, ANKET_SURESI_GUN);
    }

    public void kaydet(Anket a, int sahipId) throws SQLException, GecersizVeriException {
        Dogrulayici.yorum(a.yorum());   // herkese açık olabilecek yorumda telefon/TC/e-posta olmasın
        boolean uygun = sayi("SELECT COUNT(*) FROM muayeneler m WHERE m.id=? AND m.durum='TAMAMLANDI' "
                + "AND m.tarih >= date('now','localtime',?) "
                + "AND m.hayvan_id IN (SELECT id FROM hayvanlar WHERE sahip_id=?) "
                + "AND NOT EXISTS (SELECT 1 FROM anketler x WHERE x.muayene_id = m.id)",
                a.muayeneId(), "-" + ANKET_SURESI_GUN + " days", sahipId) > 0;
        if (!uygun) throw new GecersizVeriException("Anket", "Bu muayene için değerlendirme yapılamaz ya da zaten yapılmış.");
        calistir("INSERT INTO anketler(muayene_id, veteriner_id, puan_genel, puan_hekim, puan_temizlik, puan_bekleme, "
                + "tavsiye, yorum, yayin_izni, tarih) "
                + "SELECT id, veteriner_id, ?,?,?,?,?,?,?, datetime('now','localtime') FROM muayeneler WHERE id=?",
                a.puanGenel(), a.puanHekim(), a.puanTemizlik(), a.puanBekleme(), a.tavsiye(), a.yorum(), a.yayinIzni(),
                a.muayeneId());
        GunlukDao.yaz("Memnuniyet anketi dolduruldu (muayene #" + a.muayeneId() + ", " + a.puanGenel() + "/5)");
    }

    // ------------------------------------------------------------------ raporlar

    private static final String OZET = "SELECT COUNT(*), AVG(puan_genel), AVG(puan_hekim), AVG(puan_temizlik), AVG(puan_bekleme), "
            + "SUM(tavsiye >= 9), SUM(tavsiye BETWEEN 7 AND 8), SUM(tavsiye <= 6) FROM anketler ";

    private static PuanOzeti ozetEsle(ResultSet rs) throws SQLException {
        return new PuanOzeti(rs.getInt(1), rs.getDouble(2), rs.getDouble(3), rs.getDouble(4), rs.getDouble(5),
                rs.getInt(6), rs.getInt(7), rs.getInt(8));
    }

    public PuanOzeti klinikOzeti() throws SQLException {
        return tek(OZET, AnketDao::ozetEsle).orElse(PuanOzeti.bos());
    }

    public PuanOzeti hekimOzeti(int veterinerId) throws SQLException {
        return tek(OZET + "WHERE veteriner_id=?", AnketDao::ozetEsle, veterinerId).orElse(PuanOzeti.bos());
    }

    /** Tüm hekimlerin özeti tek sorguda (GROUP BY) — portaldaki hekim kartları için */
    public Map<Integer, PuanOzeti> hekimOzetleri() throws SQLException {
        Map<Integer, PuanOzeti> m = new LinkedHashMap<>();
        for (Object[] r : liste("SELECT veteriner_id, COUNT(*), AVG(puan_genel), AVG(puan_hekim), AVG(puan_temizlik), "
                + "AVG(puan_bekleme), SUM(tavsiye >= 9), SUM(tavsiye BETWEEN 7 AND 8), SUM(tavsiye <= 6) "
                + "FROM anketler GROUP BY veteriner_id",
                rs -> new Object[]{rs.getInt(1), new PuanOzeti(rs.getInt(2), rs.getDouble(3), rs.getDouble(4),
                        rs.getDouble(5), rs.getDouble(6), rs.getInt(7), rs.getInt(8), rs.getInt(9))})) {
            m.put((Integer) r[0], (PuanOzeti) r[1]);
        }
        return m;
    }

    /** Hekim adı → ortalama hekim puanı (grafik) */
    public Map<String, Double> hekimBazinda() throws SQLException {
        return harita("SELECT v.ad || ' ' || substr(v.soyad,1,1) || '.', AVG(a.puan_hekim) FROM anketler a "
                + "JOIN veterinerler v ON v.id = a.veteriner_id GROUP BY a.veteriner_id ORDER BY 2 DESC");
    }

    /** Son 6 ayın ortalama genel puanı (strftime ile aylara gruplama) */
    public Map<String, Double> aylikTrend() throws SQLException {
        return harita("SELECT strftime('%m.%Y', tarih), AVG(puan_genel) FROM anketler "
                + "WHERE tarih >= date('now','localtime','start of month','-5 months') "
                + "GROUP BY strftime('%Y-%m', tarih) ORDER BY strftime('%Y-%m', tarih)");
    }

    /** 1'den 5'e kaç anket hangi genel puanı verdi */
    public Map<String, Double> puanDagilimi() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) m.put(i + " pati", 0.0);
        for (Object[] r : liste("SELECT puan_genel, COUNT(*) FROM anketler GROUP BY puan_genel",
                rs -> new Object[]{rs.getInt(1), rs.getDouble(2)})) {
            m.put(r[0] + " pati", (Double) r[1]);
        }
        return m;
    }

    /** Son 90 günde tamamlanan muayenelerin yüzde kaçı değerlendirildi? */
    public double yanitOrani() throws SQLException {
        double tamam = sayi("SELECT COUNT(*) FROM muayeneler WHERE durum='TAMAMLANDI' AND tarih >= date('now','localtime','-90 days')");
        if (tamam == 0) return 0;
        double anket = sayi("SELECT COUNT(*) FROM anketler a JOIN muayeneler m ON m.id = a.muayene_id "
                + "WHERE m.tarih >= date('now','localtime','-90 days')");
        return anket / tamam;
    }

    /**
     * Yorumlar. Sahip adı MASKELENEREK döner. sadeceYayinlanabilir=true ise yalnızca
     * sahibin "profilde yayınlanabilir" izni verdiği yorumlar gelir (portal ve hekim profili).
     * veterinerId null ise tüm hekimler.
     */
    public List<AnketYorumu> yorumlar(Integer veterinerId, boolean sadeceYayinlanabilir, int adet) throws SQLException {
        String sql = "SELECT * FROM v_anket_detay WHERE yorum IS NOT NULL "
                + (veterinerId == null ? "AND ?=0 " : "AND veteriner_id=? ")
                + (sadeceYayinlanabilir ? "AND yayin_izni=1 AND gizli=0 " : "")
                + "ORDER BY tarih DESC LIMIT ?";
        return liste(sql, AnketDao::yorumEsle, veterinerId == null ? 0 : veterinerId, adet);
    }

    /** v_anket_detay satırı → AnketYorumu (METOT REFERANSI olarak SatirEsleyici yerine geçer) */
    private static AnketYorumu yorumEsle(ResultSet rs) throws SQLException {
        return new AnketYorumu(rs.getString("tarih"),
                (rs.getInt("puan_genel") + rs.getInt("puan_hekim") + rs.getInt("puan_temizlik") + rs.getInt("puan_bekleme")) / 4.0,
                rs.getInt("tavsiye"), rs.getString("yorum"), Dogrulayici.isimMaskele(rs.getString("sahip_adi")),
                rs.getString("hayvan_adi"), rs.getString("tur_ikon"), rs.getString("irk_renk"), rs.getInt("veteriner_id"),
                rs.getString("veteriner_adi"), rs.getString("veteriner_renk"), rs.getInt("yayin_izni") == 1,
                rs.getInt("id"), rs.getInt("gizli") == 1);
    }

    // ------------------------------------------------------------------ portal: herkese açık yorumlar

    /** Yorum listesinde puana göre süzme. Her sabit kendi SQL koşulunu taşır. */
    public enum PuanFiltresi {
        TUMU("Tüm puanlar", "1=1"),
        BES("5 pati", "ROUND(" + Ortalama.SQL + ") = 5"),
        DORT_VE_USTU("4 pati ve üzeri", "ROUND(" + Ortalama.SQL + ") >= 4"),
        UC_VE_ALTI("3 pati ve altı", "ROUND(" + Ortalama.SQL + ") <= 3");

        private final String etiket;
        final String kosul;
        PuanFiltresi(String etiket, String kosul) { this.etiket = etiket; this.kosul = kosul; }
        @Override public String toString() { return etiket; }
    }

    public enum Siralama {
        YENI("En yeni", "tarih DESC"),
        YUKSEK("En yüksek puan", Ortalama.SQL + " DESC, tarih DESC"),
        DUSUK("En düşük puan", Ortalama.SQL + " ASC, tarih DESC");

        private final String etiket;
        final String sql;
        Siralama(String etiket, String sql) { this.etiket = etiket; this.sql = sql; }
        @Override public String toString() { return etiket; }
    }

    /** Dört kategorinin ortalaması (enum'ların sabitlerinde ortak kullanılır) */
    private static final class Ortalama {
        static final String SQL = "(puan_genel + puan_hekim + puan_temizlik + puan_bekleme) / 4.0";
    }

    /**
     * Portalda HERKESE AÇIK yorumlar: yalnızca sahibin yayın izni verdiği ve yöneticinin gizlemediği yorumlar.
     * Kullanıcının seçimi SQL'e değer olarak değil, enum'un sabit koşulu olarak girer (SQL enjeksiyonu yok).
     */
    public List<AnketYorumu> yayinlananYorumlar(Integer veterinerId, PuanFiltresi filtre, Siralama siralama, int adet)
            throws SQLException {
        String sql = "SELECT * FROM v_anket_detay WHERE yorum IS NOT NULL AND yayin_izni=1 AND gizli=0 "
                + (veterinerId == null ? "AND ?=0 " : "AND veteriner_id=? ")
                + "AND " + filtre.kosul + " ORDER BY " + siralama.sql + " LIMIT ?";
        return liste(sql, AnketDao::yorumEsle, veterinerId == null ? 0 : veterinerId, adet);
    }

    /** Bir hekimin (null = tüm klinik) değerlendirmelerinin 5'ten 1'e pati dağılımı (dört kategori ortalaması) */
    public Map<Integer, Integer> patiDagilimi(Integer veterinerId) throws SQLException {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        for (int i = 5; i >= 1; i--) m.put(i, 0);
        for (Object[] r : liste("SELECT CAST(ROUND(" + Ortalama.SQL + ") AS INTEGER), COUNT(*) FROM anketler "
                + (veterinerId == null ? "WHERE ?=0 " : "WHERE veteriner_id=? ") + "GROUP BY 1",
                rs -> new Object[]{rs.getInt(1), rs.getInt(2)}, veterinerId == null ? 0 : veterinerId)) {
            m.put((Integer) r[0], (Integer) r[1]);
        }
        return m;
    }

    // ------------------------------------------------------------------ portal: sahibin kendi değerlendirmeleri

    /** Giriş yapan sahibin gönderdiği tüm değerlendirmeler (en yeni önce) */
    public List<SahipDegerlendirmesi> sahibinDegerlendirmeleri(int sahipId) throws SQLException {
        return liste("SELECT * FROM v_anket_detay WHERE sahip_id=? ORDER BY tarih DESC",
                rs -> new SahipDegerlendirmesi(rs.getInt("id"), rs.getString("muayene_tarihi"), rs.getString("tarih"),
                        rs.getString("duzenleme"), rs.getString("hayvan_adi"), rs.getString("tur_ikon"),
                        rs.getString("irk_renk"), rs.getInt("veteriner_id"), rs.getString("veteriner_adi"),
                        rs.getString("veteriner_renk"),
                        new Anket(rs.getInt("muayene_id"), rs.getInt("puan_genel"), rs.getInt("puan_hekim"),
                                rs.getInt("puan_temizlik"), rs.getInt("puan_bekleme"), rs.getInt("tavsiye"),
                                rs.getString("yorum"), rs.getInt("yayin_izni") == 1),
                        rs.getInt("gizli") == 1),
                sahipId);
    }

    /**
     * Sahip kendi değerlendirmesini DUZENLEME_SURESI_GUN gün içinde düzenleyebilir.
     * Güvenlik: anket bu sahibin hayvanına ait olmalı, süresi geçmemiş ve yönetici tarafından gizlenmemiş olmalı.
     * Muayene numarası değiştirilemez (WHERE ile sabitlenir).
     */
    public void guncelle(int anketId, Anket a, int sahipId) throws SQLException, GecersizVeriException {
        Dogrulayici.yorum(a.yorum());
        boolean uygun = sayi("SELECT COUNT(*) FROM v_anket_detay WHERE id=? AND muayene_id=? AND sahip_id=? AND gizli=0 "
                + "AND tarih >= datetime('now','localtime',?)",
                anketId, a.muayeneId(), sahipId, "-" + SahipDegerlendirmesi.DUZENLEME_SURESI_GUN + " days") > 0;
        if (!uygun) {
            throw new GecersizVeriException("Anket", "Bu değerlendirme artık düzenlenemez ("
                    + SahipDegerlendirmesi.DUZENLEME_SURESI_GUN + " günlük süre dolmuş olabilir).");
        }
        calistir("UPDATE anketler SET puan_genel=?, puan_hekim=?, puan_temizlik=?, puan_bekleme=?, tavsiye=?, yorum=?, "
                + "yayin_izni=?, duzenleme=datetime('now','localtime') WHERE id=? AND muayene_id=?",
                a.puanGenel(), a.puanHekim(), a.puanTemizlik(), a.puanBekleme(), a.tavsiye(), a.yorum(), a.yayinIzni(),
                anketId, a.muayeneId());
        GunlukDao.yaz("Memnuniyet anketi düzenlendi (anket #" + anketId + ", " + a.puanGenel() + "/5)");
    }

    /** Sahibin her hekimle kaç muayenesi tamamlandı (hekim id → sayı) */
    public Map<Integer, Integer> tamamlananSayilari(int sahipId) throws SQLException {
        Map<Integer, Integer> m = new HashMap<>();
        for (Object[] r : liste("SELECT m.veteriner_id, COUNT(*) FROM muayeneler m JOIN hayvanlar h ON h.id = m.hayvan_id "
                + "WHERE h.sahip_id=? AND m.durum='TAMAMLANDI' GROUP BY m.veteriner_id",
                rs -> new Object[]{rs.getInt(1), rs.getInt(2)}, sahipId)) {
            m.put((Integer) r[0], (Integer) r[1]);
        }
        return m;
    }

    /**
     * "Hekimleri değerlendir" sekmesi: her hekim için sahibin durumu.
     * Birkaç sorgunun sonucu Java tarafında birleştirilir (STREAM + gruplama).
     */
    public List<HekimDurumu> hekimDurumlari(int sahipId) throws SQLException {
        Map<Integer, PuanOzeti> ozetler = hekimOzetleri();
        Map<Integer, Integer> tamamlanan = tamamlananSayilari(sahipId);
        Map<Integer, List<Muayene>> bekleyen = bekleyenler(sahipId).stream()
                .collect(java.util.stream.Collectors.groupingBy(Muayene::getVeterinerId));
        Map<Integer, List<SahipDegerlendirmesi>> benim = sahibinDegerlendirmeleri(sahipId).stream()
                .collect(java.util.stream.Collectors.groupingBy(SahipDegerlendirmesi::veterinerId));
        List<HekimDurumu> sonuc = new ArrayList<>();
        for (Veteriner v : veterinerDao.tumu()) {
            List<SahipDegerlendirmesi> d = benim.getOrDefault(v.getId(), List.of());
            double ort = d.stream().mapToDouble(x -> x.anket().ortalama()).average().orElse(0);
            sonuc.add(new HekimDurumu(v, ozetler.getOrDefault(v.getId(), PuanOzeti.bos()),
                    bekleyen.getOrDefault(v.getId(), List.of()), d.size(), ort, tamamlanan.getOrDefault(v.getId(), 0)));
        }
        // Önce değerlendirme bekleyen hekimler, sonra değerlendirilenler, sonra diğerleri
        sonuc.sort(java.util.Comparator.comparing(HekimDurumu::durum));
        return sonuc;
    }

    // ------------------------------------------------------------------ yönetici: moderasyon

    /** Yönetici uygunsuz bir yorumu herkese açık listelerden kaldırır ya da geri yayına alır */
    public void gizle(int anketId, boolean gizli) throws SQLException {
        calistir("UPDATE anketler SET gizli=? WHERE id=?", gizli, anketId);
        GunlukDao.yaz("Anket yorumu " + (gizli ? "gizlendi" : "yeniden yayına alındı") + " (anket #" + anketId + ")");
    }

    private Map<String, Double> harita(String sql, Object... p) throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (Object[] r : liste(sql, rs -> new Object[]{rs.getString(1), rs.getDouble(2)}, p)) m.put((String) r[0], (Double) r[1]);
        return m;
    }
}
