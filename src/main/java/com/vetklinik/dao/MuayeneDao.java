package com.vetklinik.dao;

import com.vetklinik.model.Enumlar.MuayeneDurum;
import com.vetklinik.model.Enumlar.RandevuKaynagi;
import com.vetklinik.model.Enumlar.SaglikDurumu;
import com.vetklinik.model.Muayene;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class MuayeneDao extends TemelDao implements Dao<Muayene> {

    private static final String SELECT = "SELECT * FROM v_muayene_detay ";

    /** Klinik açık saatleri: 09:00–17:00 arası 30 dk'lık randevu saatleri (12:00–13:00 öğle arası).
     *  Hekime özel saatler MusaitlikDao'da çalışma saatlerine göre üretilir. */
    public static final List<LocalTime> SAATLER;

    static {   // STATIC BLOK
        List<LocalTime> l = new ArrayList<>();
        for (LocalTime t = LocalTime.of(9, 0); t.isBefore(LocalTime.of(17, 0)); t = t.plusMinutes(30)) {
            if (t.getHour() != 12) l.add(t);
        }
        SAATLER = Collections.unmodifiableList(l);
    }

    @Override
    public void ekle(Muayene m) throws SQLException {
        m.setId(ekleVeIdAl("INSERT INTO muayeneler(hayvan_id, veteriner_id, tarih, saat, sikayet, ucret, durum, kaynak, olusturma) "
                + "VALUES (?,?,?,?,?,?,?,?,datetime('now','localtime'))", m.getHayvanId(), m.getVeterinerId(), m.getTarih(),
                m.getSaat(), m.getSikayet(), m.getUcret(), m.getDurum(), m.getKaynak()));
    }

    @Override
    public void guncelle(Muayene m) throws SQLException {
        calistir("UPDATE muayeneler SET hayvan_id=?, veteriner_id=?, tarih=?, saat=?, sikayet=?, teshis=?, tedavi=?, "
                        + "ates=?, kilo=?, ucret=?, durum=? WHERE id=?",
                m.getHayvanId(), m.getVeterinerId(), m.getTarih(), m.getSaat(), m.getSikayet(), m.getTeshis(),
                m.getTedavi(), m.getAtes(), m.getKilo(), m.getUcret(), m.getDurum(), m.getId());
    }

    @Override
    public void sil(int id) throws SQLException {
        calistir("DELETE FROM muayeneler WHERE id=?", id);
    }

    @Override
    public Optional<Muayene> bul(int id) throws SQLException {
        return tek(SELECT + "WHERE id=?", this::esle, id);
    }

    // ---- AŞIRI YÜKLEME (overloading) ----

    @Override
    public List<Muayene> tumu() throws SQLException {
        return liste(SELECT + "ORDER BY tarih DESC, saat", this::esle);
    }

    public List<Muayene> listele(LocalDate tarih) throws SQLException {
        return liste(SELECT + "WHERE tarih=? ORDER BY saat", this::esle, tarih);
    }

    public List<Muayene> listele(MuayeneDurum durum) throws SQLException {
        return liste(SELECT + "WHERE durum=? ORDER BY tarih DESC, saat", this::esle, durum);
    }

    /** Hekimin kendi muayeneleri (hekim girişinde "Benim hastalarım") */
    public List<Muayene> hekiminMuayeneleri(int veterinerId) throws SQLException {
        return liste(SELECT + "WHERE veteriner_id=? ORDER BY tarih DESC, saat", this::esle, veterinerId);
    }

    public List<Muayene> listele(LocalDate tarih, int veterinerId) throws SQLException {
        return liste(SELECT + "WHERE tarih=? AND veteriner_id=? ORDER BY saat", this::esle, tarih, veterinerId);
    }

    /** Ücreti tam ödenmemiş muayeneler (tahsilat ekranı). Tamamlananlar önce. */
    public List<Muayene> odemesiBekleyenler() throws SQLException {
        return liste(SELECT + "WHERE durum<>'IPTAL' AND ucret > odenen "
                + "ORDER BY CASE durum WHEN 'TAMAMLANDI' THEN 0 ELSE 1 END, tarih, saat", this::esle);
    }

    /** ALT SORGU: sahibin tüm hayvanlarının bekleyen randevuları */
    public List<Muayene> sahibinYaklasanRandevulari(int sahipId) throws SQLException {
        return liste(SELECT + "WHERE hayvan_id IN (SELECT id FROM hayvanlar WHERE sahip_id=?) "
                + "AND tarih >= date('now','localtime') AND durum='BEKLIYOR' ORDER BY tarih, saat", this::esle, sahipId);
    }

    /** Sahibin tamamlanmış ama henüz anketi doldurulmamış muayeneleri (NOT EXISTS alt sorgusu) */
    public List<Muayene> sahibinAnketBekleyenleri(int sahipId, int gun) throws SQLException {
        return liste(SELECT + "WHERE hayvan_id IN (SELECT id FROM hayvanlar WHERE sahip_id=?) AND durum='TAMAMLANDI' "
                + "AND tarih >= date('now','localtime',?) AND NOT EXISTS (SELECT 1 FROM anketler a WHERE a.muayene_id = v_muayene_detay.id) "
                + "ORDER BY tarih DESC, saat DESC", this::esle, sahipId, "-" + gun + " days");
    }

    /** Online portaldan gelen ve henüz gerçekleşmemiş randevular */
    public List<Muayene> onlineBekleyenler() throws SQLException {
        return liste(SELECT + "WHERE kaynak='ONLINE' AND durum='BEKLIYOR' AND tarih>=date('now','localtime') "
                + "ORDER BY tarih, saat", this::esle);
    }

    /** Hasta geçmişi */
    public List<Muayene> hayvaninGecmisi(int hayvanId) throws SQLException {
        return liste(SELECT + "WHERE hayvan_id=? ORDER BY tarih DESC, saat DESC", this::esle, hayvanId);
    }

    public boolean doluMu(int veterinerId, LocalDate tarih, LocalTime saat) throws SQLException {
        return sayi("SELECT COUNT(*) FROM muayeneler WHERE veteriner_id=? AND tarih=? AND saat=? AND durum<>'IPTAL'",
                veterinerId, tarih, saat) > 0;
    }

    /** İptal edilmiş bir saate yeniden randevu verilebilsin diye eski iptal kaydını siler. */
    public void iptalKaydiniTemizle(int veterinerId, LocalDate tarih, LocalTime saat) throws SQLException {
        calistir("DELETE FROM muayeneler WHERE veteriner_id=? AND tarih=? AND saat=? AND durum='IPTAL'",
                veterinerId, tarih, saat);
    }

    /** Veterinerin o gün (çalışma saatleri ve izinleri dikkate alınarak) boş olan ilk saati; yoksa null */
    public LocalTime ilkBosSaat(int veterinerId, LocalDate tarih) throws SQLException {
        return new MusaitlikDao().ilkBosSaat(veterinerId, tarih);
    }

    /**
     * TRANSACTION: Randevuyu iptal eder; önceden ödenmişse ödemeler otomatik İADE olarak işaretlenir.
     * @return iade edilen toplam tutar
     */
    public double iptalEt(int id) throws SQLException {
        Connection c = con();
        c.setAutoCommit(false);
        try {
            double iade = sayi("SELECT IFNULL(SUM(tutar),0) FROM odemeler WHERE muayene_id=? AND durum='ODENDI'", id);
            calistir("UPDATE muayeneler SET durum='IPTAL' WHERE id=?", id);
            calistir("UPDATE odemeler SET durum='IADE' WHERE muayene_id=? AND durum='ODENDI'", id);
            c.commit();
            return iade;
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    public void durumGuncelle(int id, MuayeneDurum durum) throws SQLException {
        calistir("UPDATE muayeneler SET durum=? WHERE id=?", durum, id);
    }

    /**
     * TRANSACTION: Muayene sonucu kaydedilirken
     * 1) muayene TAMAMLANDI yapılır, 2) hayvanın kilosu ve sağlık durumu güncellenir,
     * 3) istenirse kontrol randevusu açılır: istenen günden başlayarak hekimin ÇALIŞTIĞI ve boş saati
     *    olan ilk gün bulunur (en fazla 30 gün ileri). Biri hata verirse hepsi geri alınır (rollback).
     * @return oluşturulan kontrol randevusunun tarihi ve saati (yoksa null)
     */
    public java.time.LocalDateTime sonucKaydet(Muayene m, SaglikDurumu saglik, LocalDate kontrolTarihi) throws SQLException {
        Connection c = con();
        c.setAutoCommit(false);
        try {
            m.setDurum(MuayeneDurum.TAMAMLANDI);
            guncelle(m);
            if (m.getKilo() != null) {
                calistir("UPDATE hayvanlar SET kilo=?, saglik=? WHERE id=?", m.getKilo(), saglik, m.getHayvanId());
            } else {
                calistir("UPDATE hayvanlar SET saglik=? WHERE id=?", saglik, m.getHayvanId());
            }
            java.time.LocalDateTime kontrol = null;
            if (kontrolTarihi != null) {
                LocalDate gun = kontrolTarihi;
                LocalTime saat = ilkBosSaat(m.getVeterinerId(), gun);
                for (int i = 0; saat == null && i < 30; i++) {      // hekimin çalıştığı ilk boş güne kaydır
                    gun = gun.plusDays(1);
                    saat = ilkBosSaat(m.getVeterinerId(), gun);
                }
                if (saat == null) {
                    throw new SQLException("Hekimin önümüzdeki 30 günde kontrol için boş saati yok.");
                }
                iptalKaydiniTemizle(m.getVeterinerId(), gun, saat);
                Muayene k = new Muayene(m.getHayvanId(), m.getVeterinerId(), gun, saat,
                        "Kontrol: " + (m.getTeshis() == null ? "" : m.getTeshis()));
                k.setUcret(new VeterinerDao().bul(m.getVeterinerId()).map(v -> v.getMuayeneUcreti()).orElse(0.0));
                ekle(k);
                kontrol = java.time.LocalDateTime.of(gun, saat);
            }
            c.commit();
            return kontrol;
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    public int sayi(LocalDate tarih) throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM muayeneler WHERE tarih=? AND durum<>'IPTAL'", tarih);
    }

    private Muayene esle(ResultSet rs) throws SQLException {
        Muayene m = new Muayene(rs.getInt("hayvan_id"), rs.getInt("veteriner_id"), tarih(rs, "tarih"),
                LocalTime.parse(rs.getString("saat")), rs.getString("sikayet"));
        m.setId(rs.getInt("id"));
        m.setTeshis(rs.getString("teshis"));
        m.setTedavi(rs.getString("tedavi"));
        m.setAtes(ondalik(rs, "ates"));
        m.setKilo(ondalik(rs, "kilo"));
        m.setUcret(rs.getDouble("ucret"));
        m.setDurum(MuayeneDurum.valueOf(rs.getString("durum")));
        m.setHayvanAdi(rs.getString("hayvan_adi"));
        m.setTurAdi(rs.getString("tur_adi"));
        m.setTurIkon(rs.getString("tur_ikon"));
        m.setIrkRenk(rs.getString("irk_renk"));
        m.setSahipAdi(rs.getString("sahip_adi"));
        m.setVeterinerAdi(rs.getString("veteriner_adi"));
        m.setVeterinerRenk(rs.getString("veteriner_renk"));
        m.setSahipTel(rs.getString("sahip_tel"));
        m.setOdenen(rs.getDouble("odenen"));
        String k = rs.getString("kaynak");
        m.setKaynak(k == null ? RandevuKaynagi.KLINIK : RandevuKaynagi.valueOf(k));
        return m;
    }
}
