package com.vetklinik.dao;

import com.vetklinik.db.Veritabani;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SOYUT TABAN SINIF: Tüm DAO'ların tekrar eden JDBC kodunu tek yerde toplar.
 * Alt sınıflar sadece SQL ve eşleme kodunu yazar (kod tekrarını önleme).
 */
public abstract class TemelDao {

    protected Connection con() throws SQLException {
        return Veritabani.getInstance().getBaglanti();
    }

    /** SELECT → liste. Parametreler PreparedStatement ile güvenli biçimde bağlanır. */
    protected <T> List<T> liste(String sql, SatirEsleyici<T> esleyici, Object... p) throws SQLException {
        List<T> sonuc = new ArrayList<>();
        try (PreparedStatement ps = hazirla(sql, p); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) sonuc.add(esleyici.esle(rs));
        }
        return sonuc;
    }

    protected <T> Optional<T> tek(String sql, SatirEsleyici<T> esleyici, Object... p) throws SQLException {
        List<T> l = liste(sql, esleyici, p);
        return l.isEmpty() ? Optional.empty() : Optional.of(l.get(0));
    }

    /** INSERT / UPDATE / DELETE → etkilenen satır sayısı */
    protected int calistir(String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = hazirla(sql, p)) {
            return ps.executeUpdate();
        }
    }

    /** INSERT → oluşan id */
    protected int ekleVeIdAl(String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = con().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bagla(ps, p);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Tek sayı döndüren sorgular (COUNT, SUM ...) */
    protected double sayi(String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = hazirla(sql, p); ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    private PreparedStatement hazirla(String sql, Object... p) throws SQLException {
        PreparedStatement ps = con().prepareStatement(sql);
        bagla(ps, p);
        return ps;
    }

    private static void bagla(PreparedStatement ps, Object... p) throws SQLException {
        for (int i = 0; i < p.length; i++) {
            Object o = p[i];
            // Tarih/saat ve enum'lar metin olarak saklanır
            if (o instanceof LocalDate || o instanceof LocalTime) o = o.toString();
            else if (o instanceof Enum) o = ((Enum<?>) o).name();
            else if (o instanceof Boolean) o = ((Boolean) o) ? 1 : 0;
            ps.setObject(i + 1, o);
        }
    }

    // ---- ResultSet yardımcıları (null güvenli) ----

    protected static LocalDate tarih(ResultSet rs, String sutun) throws SQLException {
        String s = rs.getString(sutun);
        return s == null || s.isEmpty() ? null : LocalDate.parse(s);
    }

    protected static Double ondalik(ResultSet rs, String sutun) throws SQLException {
        double d = rs.getDouble(sutun);
        return rs.wasNull() ? null : d;
    }
}
