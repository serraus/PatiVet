package com.vetklinik.dao;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * FONKSİYONEL ARAYÜZ: ResultSet'in bir satırını nesneye çevirir.
 * Lambda veya metot referansı (this::esle) olarak verilir.
 */
@FunctionalInterface
public interface SatirEsleyici<T> {
    T esle(ResultSet rs) throws SQLException;
}
