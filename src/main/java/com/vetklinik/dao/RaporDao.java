package com.vetklinik.dao;

import com.vetklinik.model.Enumlar.SaglikDurumu;
import com.vetklinik.model.Slot;
import com.vetklinik.model.Veteriner;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Raporlama sorguları: GROUP BY, SUM, AVG, strftime */
public class RaporDao extends TemelDao {

    private static final Locale TR = Locale.forLanguageTag("tr");

    /** Son N ayın gelirleri (boş aylar 0 olarak gelir). Anahtar: "Ara 2026" */
    public Map<String, Double> aylikGelir(int aySayisi) throws SQLException {
        Map<String, Double> veritabanindan = new LinkedHashMap<>();
        for (Object[] s : liste("SELECT strftime('%Y-%m', tarih) AS ay, SUM(ucret) FROM muayeneler "
                + "WHERE durum='TAMAMLANDI' GROUP BY ay", rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            veritabanindan.put((String) s[0], (Double) s[1]);
        }
        Map<String, Double> sonuc = new LinkedHashMap<>();
        LocalDate ay = LocalDate.now().withDayOfMonth(1).minusMonths(aySayisi - 1L);
        for (int i = 0; i < aySayisi; i++, ay = ay.plusMonths(1)) {
            String anahtar = String.format("%d-%02d", ay.getYear(), ay.getMonthValue());
            String etiket = ay.getMonth().getDisplayName(TextStyle.SHORT, TR);
            sonuc.put(etiket, veritabanindan.getOrDefault(anahtar, 0.0));
        }
        return sonuc;
    }

    /** Veteriner başına tamamlanan muayene sayısı */
    public Map<String, Double> veterinerMuayeneSayilari() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        List<Object[]> l = liste("SELECT v.ad || ' ' || v.soyad, COUNT(m.id) FROM veterinerler v "
                + "LEFT JOIN muayeneler m ON m.veteriner_id = v.id AND m.durum='TAMAMLANDI' "
                + "GROUP BY v.id ORDER BY 2 DESC", rs -> new Object[]{rs.getString(1), rs.getDouble(2)});
        for (Object[] s : l) m.put((String) s[0], (Double) s[1]);
        return m;
    }

    /** En sık konulan teşhisler (ilk 5) */
    public Map<String, Double> enSikTeshisler() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (Object[] s : liste("SELECT teshis, COUNT(*) FROM muayeneler WHERE teshis IS NOT NULL AND teshis<>'' "
                + "GROUP BY teshis ORDER BY 2 DESC LIMIT 5", rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            m.put((String) s[0], (Double) s[1]);
        }
        return m;
    }

    public double buAyCiro() throws SQLException {
        return sayi("SELECT IFNULL(SUM(ucret),0) FROM muayeneler WHERE durum='TAMAMLANDI' "
                + "AND strftime('%Y-%m', tarih) = strftime('%Y-%m', 'now', 'localtime')");
    }

    public int buAyMuayene() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM muayeneler WHERE durum='TAMAMLANDI' "
                + "AND strftime('%Y-%m', tarih) = strftime('%Y-%m', 'now', 'localtime')");
    }

    public double ortalamaUcret() throws SQLException {
        return sayi("SELECT IFNULL(AVG(ucret),0) FROM muayeneler WHERE durum='TAMAMLANDI' AND ucret > 0");
    }

    // ===================== YÖNETİCİ RAPORLARI (genişletilmiş) =====================

    /** RECORD: hekimin bir günlük doluluğu */
    public record Doluluk(Veteriner veteriner, int dolu, int toplam, boolean izinli) {
        public double oran() { return toplam == 0 ? 0 : (double) dolu / toplam; }
        public boolean calismiyor() { return toplam == 0 && !izinli; }
    }

    /** Her hekimin o günkü dolu / toplam randevu saati */
    public List<Doluluk> hekimDoluluklari(LocalDate tarih) throws SQLException {
        MusaitlikDao md = new MusaitlikDao();
        List<Doluluk> l = new ArrayList<>();
        for (Veteriner v : new VeterinerDao().tumu()) {
            boolean izinli = md.izinliMi(v.getId(), tarih);
            List<Slot> slotlar = md.slotlar(v.getId(), tarih);
            // geçmiş saatlerdeki randevular da "dolu" sayılsın diye veritabanından say
            int dolu = (int) sayi("SELECT COUNT(*) FROM muayeneler WHERE veteriner_id=? AND tarih=? AND durum<>'IPTAL'",
                    v.getId(), tarih);
            l.add(new Doluluk(v, dolu, Math.max(slotlar.size(), dolu), izinli));
        }
        return l;
    }

    /**
     * Isı haritası verisi: [gün 0=Pzt..5=Cmt][saat 0=09:00 .. 9=18:00] → randevu sayısı.
     * strftime('%w') Pazar=0 döndürür, Pazartesi=1.
     */
    public int[][] saatYogunlugu() throws SQLException {
        int[][] m = new int[6][10];
        for (int[] r : liste("SELECT CAST(strftime('%w', tarih) AS INTEGER), CAST(substr(saat,1,2) AS INTEGER), COUNT(*) "
                        + "FROM muayeneler WHERE durum<>'IPTAL' GROUP BY 1, 2",
                rs -> new int[]{rs.getInt(1), rs.getInt(2), rs.getInt(3)})) {
            int gun = r[0] == 0 ? -1 : r[0] - 1;   // Pazar haritada yok
            int saat = r[1] - 9;
            if (gun >= 0 && gun < 6 && saat >= 0 && saat < 10) m[gun][saat] += r[2];
        }
        return m;
    }

    /** Randevuların geldiği yer: klinik masası mı, online portal mı? */
    public Map<String, Double> kaynakDagilimi() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("Klinik", 0.0);
        m.put("Online", 0.0);
        for (Object[] s : liste("SELECT kaynak, COUNT(*) FROM muayeneler WHERE durum<>'IPTAL' GROUP BY kaynak",
                rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            m.put("ONLINE".equals(s[0]) ? "Online" : "Klinik", (Double) s[1]);
        }
        return m;
    }

    /** Hastaların sağlık durumu dağılımı (enum sırasıyla) */
    public Map<String, Double> saglikDagilimi() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (SaglikDurumu d : SaglikDurumu.values()) {
            m.put(d.toString(), sayi("SELECT COUNT(*) FROM hayvanlar WHERE saglik=?", d));
        }
        return m;
    }

    /** Tür bazında toplam gelir */
    public Map<String, Double> turBazindaGelir() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (Object[] s : liste("SELECT tur_adi, SUM(ucret) FROM v_muayene_detay WHERE durum='TAMAMLANDI' "
                + "GROUP BY tur_adi ORDER BY 2 DESC", rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            m.put((String) s[0], (Double) s[1]);
        }
        return m;
    }

    /** Son N ayda tamamlanan muayene sayısı (çizgi grafik) */
    public Map<String, Double> aylikMuayeneSayisi(int aySayisi) throws SQLException {
        Map<String, Double> db = new LinkedHashMap<>();
        for (Object[] s : liste("SELECT strftime('%Y-%m', tarih), COUNT(*) FROM muayeneler WHERE durum='TAMAMLANDI' GROUP BY 1",
                rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            db.put((String) s[0], (Double) s[1]);
        }
        Map<String, Double> sonuc = new LinkedHashMap<>();
        LocalDate ay = LocalDate.now().withDayOfMonth(1).minusMonths(aySayisi - 1L);
        for (int i = 0; i < aySayisi; i++, ay = ay.plusMonths(1)) {
            sonuc.put(ay.getMonth().getDisplayName(TextStyle.SHORT, TR),
                    db.getOrDefault(String.format("%d-%02d", ay.getYear(), ay.getMonthValue()), 0.0));
        }
        return sonuc;
    }

    public int bekleyenOnlineSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM muayeneler WHERE kaynak='ONLINE' AND durum='BEKLIYOR' "
                + "AND tarih >= date('now','localtime')");
    }

    /** Yüzde olarak iptal oranı */
    public double iptalOrani() throws SQLException {
        double toplam = sayi("SELECT COUNT(*) FROM muayeneler");
        return toplam == 0 ? 0 : sayi("SELECT COUNT(*) FROM muayeneler WHERE durum='IPTAL'") * 100 / toplam;
    }

    public int aktifPersonelSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM kullanicilar WHERE aktif=1");
    }
}
