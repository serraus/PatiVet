package com.vetklinik;

import com.vetklinik.db.Veritabani;
import com.vetklinik.ui.GirisEkrani;
import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import java.sql.SQLException;

/**
 * PatiVet - Veteriner Klinik Otomasyonu
 * 1) Pastel temayı uygular  2) Veritabanını hazırlar  3) Giriş ekranını açar
 */
public class Main {

    public static void main(String[] args) {
        Tema.uygula();
        try {
            Veritabani.getInstance().hazirla();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Veritabanı açılamadı:\n" + e.getMessage()
                    + "\n\nSQLite JDBC sürücüsünün projeye eklendiğinden emin olun (README).",
                    "Hata", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new GirisEkrani().setVisible(true));
    }
}
