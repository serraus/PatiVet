package com.vetklinik.dao;

import com.vetklinik.model.Asi;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class AsiDao extends TemelDao {

    private static final String SELECT = "SELECT * FROM v_asi_detay ";

    public void ekle(Asi a) throws SQLException {
        a.setId(ekleVeIdAl("INSERT INTO asilar(hayvan_id, asi_adi, uygulama_tarihi, sonraki_tarih, notlar) "
                + "VALUES (?,?,?,?,?)", a.getHayvanId(), a.getAsiAdi(), a.getUygulamaTarihi(),
                a.getSonrakiTarih(), a.getNotlar()));
    }

    public void sil(int id) throws SQLException {
        calistir("DELETE FROM asilar WHERE id=?", id);
    }

    public List<Asi> tumu() throws SQLException {
        return liste(SELECT + "ORDER BY sonraki_tarih IS NULL, sonraki_tarih", this::esle);
    }

    public List<Asi> hayvaninAsilari(int hayvanId) throws SQLException {
        return liste(SELECT + "WHERE hayvan_id=? ORDER BY uygulama_tarihi DESC", this::esle, hayvanId);
    }

    /** BETWEEN: önümüzdeki N gün içinde yapılması gereken aşılar */
    public List<Asi> yaklasanlar(int gun) throws SQLException {
        LocalDate b = LocalDate.now();
        return liste(SELECT + "WHERE sonraki_tarih BETWEEN ? AND ? ORDER BY sonraki_tarih",
                this::esle, b, b.plusDays(gun));
    }

    public List<Asi> gecikmisler() throws SQLException {
        return liste(SELECT + "WHERE sonraki_tarih < ? ORDER BY sonraki_tarih", this::esle, LocalDate.now());
    }

    private Asi esle(ResultSet rs) throws SQLException {
        Asi a = new Asi();
        a.setId(rs.getInt("id"));
        a.setHayvanId(rs.getInt("hayvan_id"));
        a.setAsiAdi(rs.getString("asi_adi"));
        a.setUygulamaTarihi(tarih(rs, "uygulama_tarihi"));
        a.setSonrakiTarih(tarih(rs, "sonraki_tarih"));
        a.setNotlar(rs.getString("notlar"));
        a.setHayvanAdi(rs.getString("hayvan_adi"));
        a.setTurIkon(rs.getString("tur_ikon"));
        a.setIrkRenk(rs.getString("irk_renk"));
        a.setSahipAdi(rs.getString("sahip_adi"));
        a.setSahipTelefon(rs.getString("sahip_tel"));
        return a;
    }
}
