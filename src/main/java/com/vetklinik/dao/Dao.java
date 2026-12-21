package com.vetklinik.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** GENERIC ARAYÜZ: ortak CRUD sözleşmesi. */
public interface Dao<T> {

    void ekle(T nesne) throws SQLException;

    void guncelle(T nesne) throws SQLException;

    void sil(int id) throws SQLException;

    Optional<T> bul(int id) throws SQLException;

    List<T> tumu() throws SQLException;
}
