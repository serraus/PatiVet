package com.vetklinik.dao;

import com.vetklinik.model.Sahip;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SahipDao extends TemelDao implements Dao<Sahip> {

    /** ALT SORGU (subquery) ile her sahibin hayvan sayısı */
    private static final String SELECT =
            "SELECT s.*, (SELECT COUNT(*) FROM hayvanlar h WHERE h.sahip_id = s.id) AS hayvan_sayisi FROM sahipler s ";

    @Override
    public void ekle(Sahip s) throws SQLException {
        s.setId(ekleVeIdAl("INSERT INTO sahipler(tc_no, ad, soyad, telefon, email, adres, kvkk_onay) VALUES (?,?,?,?,?,?,?)",
                s.getTcNo(), s.getAd(), s.getSoyad(), s.getTelefon(), s.getEmail(), s.getAdres(), s.getKvkkOnay()));
    }

    @Override
    public void guncelle(Sahip s) throws SQLException {
        calistir("UPDATE sahipler SET tc_no=?, ad=?, soyad=?, telefon=?, email=?, adres=? WHERE id=?",
                s.getTcNo(), s.getAd(), s.getSoyad(), s.getTelefon(), s.getEmail(), s.getAdres(), s.getId());
    }

    @Override
    public void sil(int id) throws SQLException {
        calistir("DELETE FROM sahipler WHERE id=?", id);
    }

    @Override
    public Optional<Sahip> bul(int id) throws SQLException {
        return tek(SELECT + "WHERE s.id=?", this::esle, id);
    }

    @Override
    public List<Sahip> tumu() throws SQLException {
        return ara("");
    }

    public List<Sahip> ara(String kelime) throws SQLException {
        String k = "%" + kelime + "%";
        return liste(SELECT + "WHERE s.ad LIKE ? OR s.soyad LIKE ? OR s.tc_no LIKE ? OR s.telefon LIKE ? "
                + "ORDER BY s.ad, s.soyad", this::esle, k, k, k, k);
    }

    /** KVKK aydınlatma onayını şu anki zamanla kaydeder (zaten varsa değiştirmez) */
    public void kvkkOnayla(int id) throws SQLException {
        calistir("UPDATE sahipler SET kvkk_onay = datetime('now','localtime') WHERE id=? AND kvkk_onay IS NULL", id);
    }

    public int kvkkOnayliSayisi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM sahipler WHERE kvkk_onay IS NOT NULL");
    }

    /** TC ile arama (online portal) */
    public Optional<Sahip> tcIleBul(String tcNo) throws SQLException {
        return tek(SELECT + "WHERE s.tc_no=?", this::esle, tcNo);
    }

    private Sahip esle(ResultSet rs) throws SQLException {
        Sahip s = new Sahip(rs.getInt("id"), rs.getString("tc_no"), rs.getString("ad"), rs.getString("soyad"),
                rs.getString("telefon"), rs.getString("email"), rs.getString("adres"));
        s.setHayvanSayisi(rs.getInt("hayvan_sayisi"));
        s.setKvkkOnay(rs.getString("kvkk_onay"));
        return s;
    }
}
