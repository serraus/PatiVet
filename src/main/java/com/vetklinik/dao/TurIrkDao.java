package com.vetklinik.dao;

import com.vetklinik.model.Irk;
import com.vetklinik.model.Tur;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Türler ve ırklar (rehber verisi) */
public class TurIrkDao extends TemelDao {

    private static final String IRK_SELECT =
            "SELECT i.*, t.ad AS tur_adi, t.ikon AS tur_ikon FROM irklar i JOIN turler t ON t.id = i.tur_id ";

    public List<Tur> turler() throws SQLException {
        return liste("SELECT * FROM turler ORDER BY id",
                rs -> new Tur(rs.getInt("id"), rs.getString("ad"), rs.getString("ikon")));
    }

    public List<Irk> irklar() throws SQLException {
        return liste(IRK_SELECT + "ORDER BY t.id, i.ad", this::esle);
    }

    /** Aşırı yükleme (overloading): türe göre ırklar */
    public List<Irk> irklar(int turId) throws SQLException {
        return liste(IRK_SELECT + "WHERE i.tur_id=? ORDER BY i.ad", this::esle, turId);
    }

    /** Aşırı yükleme: türe ve aranan kelimeye göre (turId = 0 → tüm türler) */
    public List<Irk> irklar(int turId, String kelime) throws SQLException {
        String k = "%" + kelime + "%";
        return liste(IRK_SELECT + "WHERE (?=0 OR i.tur_id=?) AND (i.ad LIKE ? OR i.aciklama LIKE ?) ORDER BY t.id, i.ad",
                this::esle, turId, turId, k, k);
    }

    public void irkEkle(int turId, String ad, String aciklama, String omur, String boyut, String renk)
            throws SQLException {
        calistir("INSERT INTO irklar(tur_id, ad, aciklama, omur, boyut, renk) VALUES (?,?,?,?,?,?)",
                turId, ad, aciklama, omur, boyut, renk);
    }

    public int irktakiHayvanSayisi(int irkId) throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM hayvanlar WHERE irk_id=?", irkId);
    }

    private Irk esle(ResultSet rs) throws SQLException {
        return new Irk(rs.getInt("id"), rs.getInt("tur_id"), rs.getString("tur_adi"), rs.getString("tur_ikon"),
                rs.getString("ad"), rs.getString("aciklama"), rs.getString("omur"),
                rs.getString("boyut"), rs.getString("renk"));
    }
}
