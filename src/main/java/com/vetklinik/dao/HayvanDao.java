package com.vetklinik.dao;

import com.vetklinik.model.Enumlar.Cinsiyet;
import com.vetklinik.model.Enumlar.SaglikDurumu;
import com.vetklinik.model.Hayvan;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class HayvanDao extends TemelDao implements Dao<Hayvan> {

    private static final String SELECT = "SELECT * FROM v_hayvan_detay ";

    @Override
    public void ekle(Hayvan h) throws SQLException {
        h.setId(ekleVeIdAl("INSERT INTO hayvanlar(sahip_id, irk_id, ad, cinsiyet, dogum_tarihi, kilo, renk, cip_no, "
                        + "kisir, saglik, foto_yolu, notlar) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                h.getSahipId(), h.getIrkId(), h.getAd(), h.getCinsiyet(), h.getDogumTarihi(), h.getKilo(),
                h.getRenk(), h.getCipNo(), h.isKisir(), h.getSaglik(), h.getFotoYolu(), h.getNotlar()));
    }

    @Override
    public void guncelle(Hayvan h) throws SQLException {
        calistir("UPDATE hayvanlar SET sahip_id=?, irk_id=?, ad=?, cinsiyet=?, dogum_tarihi=?, kilo=?, renk=?, "
                        + "cip_no=?, kisir=?, saglik=?, foto_yolu=?, notlar=? WHERE id=?",
                h.getSahipId(), h.getIrkId(), h.getAd(), h.getCinsiyet(), h.getDogumTarihi(), h.getKilo(),
                h.getRenk(), h.getCipNo(), h.isKisir(), h.getSaglik(), h.getFotoYolu(), h.getNotlar(), h.getId());
    }

    @Override
    public void sil(int id) throws SQLException {
        calistir("DELETE FROM hayvanlar WHERE id=?", id);
    }

    @Override
    public Optional<Hayvan> bul(int id) throws SQLException {
        return tek(SELECT + "WHERE id=?", this::esle, id);
    }

    @Override
    public List<Hayvan> tumu() throws SQLException {
        return ara("", 0);
    }

    /** Ad, sahip adı, ırk veya çip no'da arama; turId=0 ise tüm türler */
    public List<Hayvan> ara(String kelime, int turId) throws SQLException {
        String k = "%" + kelime + "%";
        return liste(SELECT + "WHERE (ad LIKE ? OR sahip_adi LIKE ? OR irk_adi LIKE ? OR IFNULL(cip_no,'') LIKE ?) "
                + "AND (? = 0 OR irk_id IN (SELECT id FROM irklar WHERE tur_id = ?)) ORDER BY ad",
                this::esle, k, k, k, k, turId, turId);
    }

    public List<Hayvan> sahibinHayvanlari(int sahipId) throws SQLException {
        return liste(SELECT + "WHERE sahip_id=? ORDER BY ad", this::esle, sahipId);
    }

    /** Hekimin daha önce muayene ettiği ve hâlâ takipte olan (sağlıklı olmayan) hastalar */
    public List<Hayvan> hekiminTakiptekileri(int veterinerId) throws SQLException {
        return liste(SELECT + "WHERE saglik<>'SAGLIKLI' AND id IN (SELECT hayvan_id FROM muayeneler WHERE veteriner_id=?) "
                + "ORDER BY CASE saglik WHEN 'KRITIK' THEN 0 WHEN 'TEDAVIDE' THEN 1 ELSE 2 END, ad", this::esle, veterinerId);
    }

    public int sayi() throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM hayvanlar");
    }

    public int sayi(SaglikDurumu durum) throws SQLException {
        return (int) sayi("SELECT COUNT(*) FROM hayvanlar WHERE saglik=?", durum);
    }

    /** GROUP BY: türlere göre hasta sayısı (pasta grafik için) */
    public Map<String, Double> turDagilimi() throws SQLException {
        Map<String, Double> m = new LinkedHashMap<>();
        for (Object[] satir : liste("SELECT tur_adi, COUNT(*) AS adet FROM v_hayvan_detay "
                + "GROUP BY tur_adi ORDER BY adet DESC", rs -> new Object[]{rs.getString(1), rs.getDouble(2)})) {
            m.put((String) satir[0], (Double) satir[1]);
        }
        return m;
    }

    private Hayvan esle(ResultSet rs) throws SQLException {
        Hayvan h = new Hayvan();
        h.setId(rs.getInt("id"));
        h.setAd(rs.getString("ad"));
        h.setSahipId(rs.getInt("sahip_id"));
        h.setIrkId(rs.getInt("irk_id"));
        h.setCinsiyet(Cinsiyet.valueOf(rs.getString("cinsiyet")));
        h.setDogumTarihi(tarih(rs, "dogum_tarihi"));
        h.setKilo(rs.getDouble("kilo"));
        h.setRenk(rs.getString("renk"));
        h.setCipNo(rs.getString("cip_no"));
        h.setKisir(rs.getInt("kisir") == 1);
        h.setSaglik(SaglikDurumu.valueOf(rs.getString("saglik")));
        h.setFotoYolu(rs.getString("foto_yolu"));
        h.setNotlar(rs.getString("notlar"));
        h.setSahipAdi(rs.getString("sahip_adi"));
        h.setSahipTelefon(rs.getString("sahip_tel"));
        h.setIrkAdi(rs.getString("irk_adi"));
        h.setIrkRenk(rs.getString("irk_renk"));
        h.setTurAdi(rs.getString("tur_adi"));
        h.setTurIkon(rs.getString("tur_ikon"));
        return h;
    }
}
