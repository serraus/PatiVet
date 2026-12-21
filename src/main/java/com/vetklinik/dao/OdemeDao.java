package com.vetklinik.dao;

import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.OdemeKaydiDurumu;
import com.vetklinik.model.Enumlar.OdemeYontemi;
import com.vetklinik.model.Enumlar.RandevuKaynagi;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Odeme;
import com.vetklinik.util.Oturum;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Ödemeler (kasa): tahsilat, iade, borç listesi ve kasa raporları. */
public class OdemeDao extends TemelDao {

    private static final String SELECT = "SELECT * FROM v_odeme_detay ";
    private static final Locale TR = Locale.forLanguageTag("tr");

    /** Tahsilat kaydı. Tutar, muayenenin kalan borcunu aşamaz. */
    public void ekle(Odeme o) throws SQLException {
        o.setId(ekleVeIdAl("INSERT INTO odemeler(muayene_id, tutar, yontem, kanal, kart_son4, zaman, alan) "
                        + "VALUES (?,?,?,?,?,datetime('now','localtime'),?)",
                o.getMuayeneId(), o.getTutar(), o.getYontem(), o.getKanal(), o.getKartSon4(), Oturum.kimlik()));
    }

    /** Resepsiyonda tahsilat (nakit / kart / havale) */
    public Odeme tahsilEt(Muayene m, double tutar, OdemeYontemi yontem, String kartSon4)
            throws SQLException, GecersizVeriException {
        if (tutar <= 0) throw new GecersizVeriException("Tutar", "Tutar sıfırdan büyük olmalı.");
        if (tutar > m.getKalan() + 0.001) {
            throw new GecersizVeriException("Tutar", "Tutar kalan borçtan (" + m.getKalan() + " TL) fazla olamaz.");
        }
        if (kartSon4 != null && !kartSon4.matches("[0-9]{4}")) {
            throw new GecersizVeriException("Kart", "Kartın son 4 hanesini girin (isteğe bağlı).");
        }
        Odeme o = new Odeme(m.getId(), tutar, yontem, RandevuKaynagi.KLINIK, kartSon4);
        ekle(o);
        GunlukDao.yaz(m.getHayvanAdi() + " için " + tutar + " TL tahsilat (" + yontem + ")");
        return o;
    }

    /** İade (sadece yönetici) */
    public void iadeEt(int odemeId) throws SQLException {
        calistir("UPDATE odemeler SET durum='IADE' WHERE id=?", odemeId);
        GunlukDao.yaz("Ödeme iade edildi (#" + odemeId + ")");
    }

    // ---- Listeler (AŞIRI YÜKLEME) ----

    public List<Odeme> tumu() throws SQLException {
        return liste(SELECT + "ORDER BY zaman DESC", this::esle);
    }

    public List<Odeme> listele(LocalDate gun) throws SQLException {
        return liste(SELECT + "WHERE date(zaman)=? ORDER BY zaman DESC", this::esle, gun);
    }

    public List<Odeme> listele(RandevuKaynagi kanal) throws SQLException {
        return liste(SELECT + "WHERE kanal=? ORDER BY zaman DESC", this::esle, kanal);
    }

    public List<Odeme> listele(OdemeKaydiDurumu durum) throws SQLException {
        return liste(SELECT + "WHERE durum=? ORDER BY zaman DESC", this::esle, durum);
    }

    public List<Odeme> buAy() throws SQLException {
        return liste(SELECT + "WHERE strftime('%Y-%m', zaman) = strftime('%Y-%m','now','localtime') ORDER BY zaman DESC",
                this::esle);
    }

    public List<Odeme> muayeneninOdemeleri(int muayeneId) throws SQLException {
        return liste(SELECT + "WHERE muayene_id=? ORDER BY zaman", this::esle, muayeneId);
    }

    // ---- Kasa özetleri ----

    public double bugunTahsilat() throws SQLException {
        return sayi("SELECT IFNULL(SUM(tutar),0) FROM odemeler WHERE durum='ODENDI' AND date(zaman)=date('now','localtime')");
    }

    public double buAyTahsilat() throws SQLException {
        return sayi("SELECT IFNULL(SUM(tutar),0) FROM odemeler WHERE durum='ODENDI' "
                + "AND strftime('%Y-%m', zaman) = strftime('%Y-%m','now','localtime')");
    }

    public double buAyOnline() throws SQLException {
        return sayi("SELECT IFNULL(SUM(tutar),0) FROM odemeler WHERE durum='ODENDI' AND kanal='ONLINE' "
                + "AND strftime('%Y-%m', zaman) = strftime('%Y-%m','now','localtime')");
    }

    /** Muayenesi yapılmış ama ücreti tam ödenmemiş toplam (alacak) */
    public double bekleyenAlacak() throws SQLException {
        return sayi("SELECT IFNULL(SUM(ucret - odenen),0) FROM v_muayene_detay WHERE durum='TAMAMLANDI' AND ucret > odenen");
    }

    /** Ödeme yöntemlerine göre bu ayki tahsilat (GROUP BY) */
    public Map<String, Double> yontemDagilimi() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (OdemeYontemi y : OdemeYontemi.values()) m.put(y.toString(), 0.0);
        for (Object[] s : liste("SELECT yontem, SUM(tutar) FROM odemeler WHERE durum='ODENDI' GROUP BY yontem",
                rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            m.put(OdemeYontemi.valueOf((String) s[0]).toString(), (Double) s[1]);
        }
        return m;
    }

    /** Son N günün günlük tahsilatı (boş günler 0) */
    public Map<String, Double> gunlukTahsilat(int gunSayisi) throws SQLException {
        Map<String, Double> db = new LinkedHashMap<>();
        for (Object[] s : liste("SELECT date(zaman), SUM(tutar) FROM odemeler WHERE durum='ODENDI' "
                        + "AND date(zaman) >= date('now','localtime', ?) GROUP BY 1",
                rs -> new Object[]{rs.getString(1), rs.getDouble(2)}, "-" + (gunSayisi - 1) + " days")) {
            db.put((String) s[0], (Double) s[1]);
        }
        Map<String, Double> sonuc = new LinkedHashMap<>();
        LocalDate g = LocalDate.now().minusDays(gunSayisi - 1L);
        for (int i = 0; i < gunSayisi; i++, g = g.plusDays(1)) {
            String etiket = i == gunSayisi - 1 ? "Bugün" : g.getDayOfWeek().getDisplayName(TextStyle.SHORT, TR);
            sonuc.put(etiket, db.getOrDefault(g.toString(), 0.0));
        }
        return sonuc;
    }

    private Odeme esle(ResultSet rs) throws SQLException {
        Odeme o = new Odeme(rs.getInt("muayene_id"), rs.getDouble("tutar"), OdemeYontemi.valueOf(rs.getString("yontem")),
                RandevuKaynagi.valueOf(rs.getString("kanal")), rs.getString("kart_son4"));
        o.setId(rs.getInt("id"));
        o.setDurum(OdemeKaydiDurumu.valueOf(rs.getString("durum")));
        o.setZaman(rs.getString("zaman"));
        o.setAlan(rs.getString("alan"));
        o.setHayvanAdi(rs.getString("hayvan_adi"));
        o.setTurIkon(rs.getString("tur_ikon"));
        o.setIrkRenk(rs.getString("irk_renk"));
        o.setSahipAdi(rs.getString("sahip_adi"));
        o.setSahipTel(rs.getString("sahip_tel"));
        o.setVeterinerAdi(rs.getString("veteriner_adi"));
        o.setMuayeneTarihi(rs.getString("muayene_tarihi"));
        return o;
    }
}
