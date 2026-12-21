package com.vetklinik.dao;

import com.vetklinik.model.Basari;
import com.vetklinik.model.Enumlar.BasariTuru;
import com.vetklinik.model.Veteriner;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class VeterinerDao extends TemelDao implements Dao<Veteriner> {

    /** LAMBDA ile satır eşleyici (blok gövdeli) */
    private final SatirEsleyici<Veteriner> esleyici = rs -> {
        Veteriner v = new Veteriner(rs.getInt("id"), rs.getString("ad"), rs.getString("soyad"),
                rs.getString("telefon"), rs.getString("uzmanlik"), rs.getString("renk"));
        v.setMuayeneUcreti(rs.getDouble("muayene_ucreti"));
        v.setOzgecmis(rs.getString("ozgecmis"));
        v.setMezunOkul(rs.getString("mezun_okul"));
        int yil = rs.getInt("baslama_yili");
        v.setBaslamaYili(rs.wasNull() ? null : yil);
        return v;
    };

    @Override
    public void ekle(Veteriner v) throws SQLException {
        v.setId(ekleVeIdAl("INSERT INTO veterinerler(ad, soyad, telefon, uzmanlik, renk, muayene_ucreti) VALUES (?,?,?,?,?,?)",
                v.getAd(), v.getSoyad(), v.getTelefon(), v.getUzmanlik(), v.getRenk(), v.getMuayeneUcreti()));
    }

    @Override
    public void guncelle(Veteriner v) throws SQLException {
        calistir("UPDATE veterinerler SET ad=?, soyad=?, telefon=?, uzmanlik=?, renk=?, muayene_ucreti=? WHERE id=?",
                v.getAd(), v.getSoyad(), v.getTelefon(), v.getUzmanlik(), v.getRenk(), v.getMuayeneUcreti(), v.getId());
    }

    @Override
    public void sil(int id) throws SQLException {
        calistir("DELETE FROM veterinerler WHERE id=?", id);
    }

    @Override
    public Optional<Veteriner> bul(int id) throws SQLException {
        return tek("SELECT * FROM veterinerler WHERE id=?", esleyici, id);
    }

    @Override
    public List<Veteriner> tumu() throws SQLException {
        return liste("SELECT * FROM veterinerler ORDER BY ad", esleyici);
    }

    // ------------------------------------------------------------------ ÖZGEÇMİŞ VE BAŞARILAR

    /** Sadece profil alanları (ücret, çalışma saati gibi alanlara dokunmaz) */
    public void profilGuncelle(Veteriner v) throws SQLException {
        calistir("UPDATE veterinerler SET ozgecmis=?, mezun_okul=?, baslama_yili=? WHERE id=?",
                v.getOzgecmis(), v.getMezunOkul(), v.getBaslamaYili(), v.getId());
    }

    /** Hekimin başarıları, en yeni yıl önce */
    public List<Basari> basarilar(int veterinerId) throws SQLException {
        return liste("SELECT * FROM hekim_basarilari WHERE veteriner_id=? ORDER BY yil DESC, id DESC",
                rs -> new Basari(rs.getInt("id"), rs.getInt("veteriner_id"), rs.getInt("yil"),
                        BasariTuru.valueOf(rs.getString("tur")), rs.getString("baslik"), rs.getString("aciklama")),
                veterinerId);
    }

    /** Tüm hekimlerin başarı sayıları (portal kartlarındaki rozet sayısı) */
    public Map<Integer, Integer> basariSayilari() throws SQLException {
        Map<Integer, Integer> m = new HashMap<>();
        for (int[] r : liste("SELECT veteriner_id, COUNT(*) FROM hekim_basarilari GROUP BY veteriner_id",
                rs -> new int[]{rs.getInt(1), rs.getInt(2)})) {
            m.put(r[0], r[1]);
        }
        return m;
    }

    public int basariEkle(Basari b) throws SQLException {
        return ekleVeIdAl("INSERT INTO hekim_basarilari(veteriner_id, yil, tur, baslik, aciklama) VALUES (?,?,?,?,?)",
                b.veterinerId(), b.yil(), b.tur(), b.baslik(), b.aciklama());
    }

    public void basariSil(int id) throws SQLException {
        calistir("DELETE FROM hekim_basarilari WHERE id=?", id);
    }
}
