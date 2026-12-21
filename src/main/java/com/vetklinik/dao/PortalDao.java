package com.vetklinik.dao;

import com.vetklinik.exception.GecersizVeriException;
import com.vetklinik.model.Enumlar.RandevuKaynagi;
import com.vetklinik.model.Hayvan;
import com.vetklinik.model.Enumlar.OdemeYontemi;
import com.vetklinik.model.Muayene;
import com.vetklinik.model.Odeme;
import com.vetklinik.model.Sahip;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * ŞİFRESİZ ONLINE RANDEVU PORTALI işlemleri.
 * Hayvan sahibi şifre yerine TC Kimlik No + kayıtlı telefon numarasıyla tanınır:
 * ikisi birlikte eşleşmezse başkası adına randevu alınamaz.
 */
public class PortalDao extends TemelDao {

    /** Portalda giriş sonucu: kayıtlı sahip, yeni sahip veya eşleşmeyen bilgi */
    public enum KimlikSonucu { KAYITLI, YENI, ESLESMEDI }

    private final SahipDao sahipDao = new SahipDao();
    private final HayvanDao hayvanDao = new HayvanDao();
    private final MuayeneDao muayeneDao = new MuayeneDao();
    private final MusaitlikDao musaitlikDao = new MusaitlikDao();

    public KimlikSonucu kimlikKontrol(String tcNo, String telefon) throws SQLException {
        Optional<Sahip> s = sahipDao.tcIleBul(tcNo);
        if (s.isEmpty()) return KimlikSonucu.YENI;
        return telefonAyni(s.get().getTelefon(), telefon) ? KimlikSonucu.KAYITLI : KimlikSonucu.ESLESMEDI;
    }

    public Optional<Sahip> sahipGetir(String tcNo, String telefon) throws SQLException {
        return sahipDao.tcIleBul(tcNo).filter(s -> telefonAyni(s.getTelefon(), telefon));
    }

    /** Kayıtlı sahip portalda KVKK metnini onayladıysa zamanı yazılır */
    public void kvkkOnayla(int sahipId) throws SQLException {
        sahipDao.kvkkOnayla(sahipId);
    }

    /** "0505 111 22 33" ile "05051112233" aynı kabul edilir */
    private static boolean telefonAyni(String a, String b) {
        return a != null && b != null && a.replaceAll("\\D", "").equals(b.replaceAll("\\D", ""));
    }

    /**
     * TRANSACTION: Yeni sahip (gerekirse) + yeni hayvan (gerekirse) + randevu tek seferde kaydedilir.
     * Bu sırada başka biri aynı saati aldıysa hiçbir şey kaydedilmez (rollback).
     * @param sahip   id'si 0 ise yeni sahip olarak eklenir
     * @param hayvan  id'si 0 ise yeni hasta olarak eklenir
     * @return oluşan randevu
     */
    public Muayene randevuAl(Sahip sahip, Hayvan hayvan, int veterinerId, LocalDate tarih, LocalTime saat,
                             String sikayet) throws SQLException, GecersizVeriException {
        if (LocalDateTime.of(tarih, saat).isBefore(LocalDateTime.now())) {
            throw new GecersizVeriException("Saat", "Geçmiş bir saate randevu alınamaz.");
        }
        Connection c = con();
        c.setAutoCommit(false);
        boolean yeniSahip = sahip.getId() == 0, yeniHayvan = hayvan.getId() == 0;
        try {
            if (!musaitlikDao.uygunMu(veterinerId, tarih, saat)) {
                throw new GecersizVeriException("Saat", "Üzgünüz, bu saat az önce doldu. Lütfen başka bir saat seçin.");
            }
            if (sahip.getId() == 0) sahipDao.ekle(sahip);
            if (hayvan.getId() == 0) {
                hayvan.setSahipId(sahip.getId());
                hayvanDao.ekle(hayvan);
            }
            muayeneDao.iptalKaydiniTemizle(veterinerId, tarih, saat);
            Muayene m = new Muayene(hayvan.getId(), veterinerId, tarih, saat, sikayet);
            m.setKaynak(RandevuKaynagi.ONLINE);
            m.setUcret(new VeterinerDao().bul(veterinerId).map(v -> v.getMuayeneUcreti()).orElse(0.0));   // muayene ücreti
            muayeneDao.ekle(m);
            c.commit();
            GunlukDao.yaz(sahip.getAdSoyad() + " → " + hayvan.getAd() + " için online randevu aldı ("
                    + tarih + " " + saat + ")");
            return m;
        } catch (SQLException | GecersizVeriException e) {   // ÇOKLU CATCH
            c.rollback();
            if (yeniSahip) sahip.setId(0);      // geri alınan kayıtların id'leri de sıfırlanır
            if (yeniHayvan) hayvan.setId(0);
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    /** Sahibin bugünden sonraki randevuları */
    public List<Muayene> yaklasanRandevular(int sahipId) throws SQLException {
        return muayeneDao.sahibinYaklasanRandevulari(sahipId);
    }

    /** Muayene bu sahibin hayvanına mı ait ve hâlâ bekliyor mu? */
    private boolean sahibinBekleyenRandevusu(int muayeneId, int sahipId) throws SQLException {
        return sayi("SELECT COUNT(*) FROM muayeneler WHERE id=? AND durum='BEKLIYOR' "
                + "AND hayvan_id IN (SELECT id FROM hayvanlar WHERE sahip_id=?)", muayeneId, sahipId) > 0;
    }

    /**
     * Sahip sadece KENDİ hayvanının bekleyen randevusunu iptal edebilir. Ödenmişse otomatik iade edilir.
     * @return iade tutarı; iptal edilemediyse -1
     */
    public double iptalEt(int muayeneId, int sahipId) throws SQLException {
        if (!sahibinBekleyenRandevusu(muayeneId, sahipId)) return -1;
        double iade = muayeneDao.iptalEt(muayeneId);
        GunlukDao.yaz("Online portaldan randevu iptal edildi (#" + muayeneId + ")"
                + (iade > 0 ? ", " + iade + " TL karta iade" : ""));
        return iade;
    }

    /**
     * Online kartla ödeme (DEMO: gerçek tahsilat yapılmaz). Kart numarası saklanmaz, sadece son 4 hane.
     * Sahip sadece kendi hayvanının ödemesini yapabilir; tutar kalan borcu aşamaz.
     */
    public Odeme kartlaOde(int muayeneId, int sahipId, String kartNo) throws SQLException, GecersizVeriException {
        if (sayi("SELECT COUNT(*) FROM muayeneler WHERE id=? AND durum<>'IPTAL' "
                + "AND hayvan_id IN (SELECT id FROM hayvanlar WHERE sahip_id=?)", muayeneId, sahipId) == 0) {
            throw new GecersizVeriException("Ödeme", "Bu randevu için ödeme yapılamaz.");
        }
        Muayene m = muayeneDao.bul(muayeneId).orElseThrow();
        if (m.getKalan() <= 0) throw new GecersizVeriException("Ödeme", "Bu randevunun ödemesi zaten yapılmış.");
        Odeme o = new Odeme(muayeneId, m.getKalan(), OdemeYontemi.KART, RandevuKaynagi.ONLINE,
                kartNo.substring(kartNo.length() - 4));
        new OdemeDao().ekle(o);
        GunlukDao.yaz(m.getSahipAdi() + " → " + m.getHayvanAdi() + " için online kartla " + o.getTutar() + " TL ödedi");
        return o;
    }
}
