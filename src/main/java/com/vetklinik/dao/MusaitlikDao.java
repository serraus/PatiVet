package com.vetklinik.dao;

import com.vetklinik.model.CalismaSaati;
import com.vetklinik.model.Enumlar.SlotDurumu;
import com.vetklinik.model.Izin;
import com.vetklinik.model.Slot;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Hekim müsaitliği: haftalık çalışma saatleri + izinler + dolu randevular → boş saat kutucukları.
 * Online randevu portalı ve sekreterin randevu ekranı bu sınıfı kullanır.
 */
public class MusaitlikDao extends TemelDao {

    public static final int RANDEVU_SURESI_DK = 30;
    private static final LocalTime OGLE_BASI = LocalTime.of(12, 0);
    private static final LocalTime OGLE_SONU = LocalTime.of(13, 0);

    private final SatirEsleyici<CalismaSaati> saatEsleyici = rs -> new CalismaSaati(rs.getInt("veteriner_id"),
            DayOfWeek.of(rs.getInt("gun")), LocalTime.parse(rs.getString("baslangic")),
            LocalTime.parse(rs.getString("bitis")));

    // ------------------- ÇALIŞMA SAATLERİ -------------------

    public List<CalismaSaati> calismaSaatleri(int veterinerId) throws SQLException {
        return liste("SELECT * FROM calisma_saatleri WHERE veteriner_id=? ORDER BY gun", saatEsleyici, veterinerId);
    }

    /** EnumMap: haftanın günü → çalışma aralığı (çalışmadığı gün haritada yok) */
    public Map<DayOfWeek, CalismaSaati> haftalikPlan(int veterinerId) throws SQLException {
        Map<DayOfWeek, CalismaSaati> plan = new EnumMap<>(DayOfWeek.class);
        for (CalismaSaati c : calismaSaatleri(veterinerId)) plan.put(c.gun(), c);
        return plan;
    }

    public Optional<CalismaSaati> gununSaati(int veterinerId, DayOfWeek gun) throws SQLException {
        return tek("SELECT * FROM calisma_saatleri WHERE veteriner_id=? AND gun=?", saatEsleyici,
                veterinerId, gun.getValue());
    }

    /** TRANSACTION: Hekimin haftalık planını tümden değiştirir (eskiler silinir, yeniler eklenir). */
    public void planKaydet(int veterinerId, List<CalismaSaati> plan) throws SQLException {
        Connection c = con();
        c.setAutoCommit(false);
        try {
            calistir("DELETE FROM calisma_saatleri WHERE veteriner_id=?", veterinerId);
            for (CalismaSaati s : plan) {
                calistir("INSERT INTO calisma_saatleri(veteriner_id, gun, baslangic, bitis) VALUES (?,?,?,?)",
                        veterinerId, s.gun().getValue(), s.baslangic(), s.bitis());
            }
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    // ------------------- İZİNLER -------------------

    public List<Izin> izinler() throws SQLException {
        return liste("SELECT i.*, v.ad || ' ' || v.soyad AS vet FROM izinler i JOIN veterinerler v ON v.id = i.veteriner_id "
                        + "WHERE i.tarih >= date('now','localtime','-30 days') ORDER BY i.tarih",
                rs -> new Izin(rs.getInt("id"), rs.getInt("veteriner_id"), rs.getString("vet"),
                        LocalDate.parse(rs.getString("tarih")), rs.getString("aciklama")));
    }

    public void izinEkle(int veterinerId, LocalDate tarih, String aciklama) throws SQLException {
        calistir("INSERT INTO izinler(veteriner_id, tarih, aciklama) VALUES (?,?,?)", veterinerId, tarih, aciklama);
    }

    public void izinSil(int id) throws SQLException {
        calistir("DELETE FROM izinler WHERE id=?", id);
    }

    public boolean izinliMi(int veterinerId, LocalDate tarih) throws SQLException {
        return sayi("SELECT COUNT(*) FROM izinler WHERE veteriner_id=? AND tarih=?", veterinerId, tarih) > 0;
    }

    /** O gün izinli hekim sayısı olan randevular (izin eklemeden önce uyarı için) */
    public int izinGunuRandevuSayisi(int veterinerId, LocalDate tarih) throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM muayeneler WHERE veteriner_id=? AND tarih=? AND durum='BEKLIYOR'",
                veterinerId, tarih);
    }

    // ------------------- SAAT KUTUCUKLARI -------------------

    /** Çalışma aralığını 30'ar dakikalık saatlere böler (öğle arası hariç). */
    public static List<LocalTime> saatleriUret(LocalTime bas, LocalTime bit) {
        List<LocalTime> l = new ArrayList<>();
        LocalTime t = bas;
        while (true) {
            LocalTime son = t.plusMinutes(RANDEVU_SURESI_DK);
            if (son.isBefore(t) || son.isAfter(bit)) break;          // gün sonu ya da gece yarısı taşması
            boolean ogleArasi = !t.isBefore(OGLE_BASI) && t.isBefore(OGLE_SONU);
            if (!ogleArasi) l.add(t);
            t = son;
        }
        return l;
    }

    /**
     * Hekimin o günkü tüm saat kutucukları ve durumları.
     * İzinliyse veya o gün çalışmıyorsa boş liste döner.
     */
    public List<Slot> slotlar(int veterinerId, LocalDate tarih) throws SQLException {
        List<Slot> sonuc = new ArrayList<>();
        if (izinliMi(veterinerId, tarih)) return sonuc;
        Optional<CalismaSaati> cs = gununSaati(veterinerId, tarih.getDayOfWeek());
        if (cs.isEmpty()) return sonuc;

        Set<LocalTime> dolu = new HashSet<>(liste(
                "SELECT saat FROM muayeneler WHERE veteriner_id=? AND tarih=? AND durum<>'IPTAL'",
                rs -> LocalTime.parse(rs.getString(1)), veterinerId, tarih));
        LocalDateTime simdi = LocalDateTime.now();
        for (LocalTime t : saatleriUret(cs.get().baslangic(), cs.get().bitis())) {
            SlotDurumu d = LocalDateTime.of(tarih, t).isBefore(simdi) ? SlotDurumu.GECMIS
                    : dolu.contains(t) ? SlotDurumu.DOLU : SlotDurumu.BOS;
            sonuc.add(new Slot(t, d));
        }
        return sonuc;
    }

    public List<LocalTime> bosSaatler(int veterinerId, LocalDate tarih) throws SQLException {
        return slotlar(veterinerId, tarih).stream().filter(Slot::bosMu).map(Slot::saat).toList();
    }

    public int bosSaatSayisi(int veterinerId, LocalDate tarih) throws SQLException {
        return (int) slotlar(veterinerId, tarih).stream().filter(Slot::bosMu).count();
    }

    public LocalTime ilkBosSaat(int veterinerId, LocalDate tarih) throws SQLException {
        return slotlar(veterinerId, tarih).stream().filter(Slot::bosMu).map(Slot::saat).findFirst().orElse(null);
    }

    /** Bu saat hekim için randevuya uygun mu? (çalışıyor, izinli değil, boş, geçmemiş) */
    public boolean uygunMu(int veterinerId, LocalDate tarih, LocalTime saat) throws SQLException {
        return slotlar(veterinerId, tarih).stream().anyMatch(s -> s.saat().equals(saat) && s.bosMu());
    }

    /** Neden randevu verilemediğini anlatan kısa açıklama (yoksa null) */
    public String uygunsuzlukNedeni(int veterinerId, LocalDate tarih) throws SQLException {
        if (izinliMi(veterinerId, tarih)) return "Hekim bu tarihte izinli.";
        if (gununSaati(veterinerId, tarih.getDayOfWeek()).isEmpty()) return "Hekim bu gün çalışmıyor.";
        if (bosSaatSayisi(veterinerId, tarih) == 0) return "Bu tarihte boş saat kalmadı.";
        return null;
    }
}
