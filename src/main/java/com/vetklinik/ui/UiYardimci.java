package com.vetklinik.ui;

import com.vetklinik.ui.tema.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;

/** Ekranlarda ortak kullanılan yardımcı metotlar. */
public final class UiYardimci {

    private UiYardimci() { }

    /** Etiket + bileşen çiftlerinden iki sütunlu form */
    public static JPanel form(String[] etiketler, JComponent[] bilesenler) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < etiketler.length; i++) {
            g.gridx = 0; g.gridy = i; g.weightx = 0; g.anchor = GridBagConstraints.WEST;
            JLabel l = new JLabel(etiketler[i]);
            l.setForeground(Tema.SOLUK);
            l.setFont(Tema.KALIN.deriveFont(12f));
            p.add(l, g);
            g.gridx = 1; g.weightx = 1;
            p.add(bilesenler[i], g);
        }
        // boş dolgu satırı: alanlar formun üstünde toplanır
        g.gridx = 0; g.gridy = etiketler.length; g.weighty = 1; g.gridwidth = 2;
        JPanel dolgu = new JPanel();
        dolgu.setOpaque(false);
        p.add(dolgu, g);
        return p;
    }

    public static JLabel baslik(String yazi) {
        JLabel l = new JLabel(yazi);
        l.setFont(Tema.BASLIK);
        l.setForeground(Tema.METIN);
        return l;
    }

    public static JLabel altBaslik(String yazi) {
        JLabel l = new JLabel(yazi);
        l.setFont(Tema.ALT_BASLIK);
        l.setForeground(Tema.METIN);
        return l;
    }

    /** Düzenlenemeyen tablo modeli (ANONİM İÇ SINIF). Sütun türleri sıralama için korunur. */
    public static DefaultTableModel model(String... sutunlar) {
        return new DefaultTableModel(sutunlar, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }

            @Override
            public Class<?> getColumnClass(int c) {
                for (int r = 0; r < getRowCount(); r++) {
                    Object v = getValueAt(r, c);
                    if (v != null) return v.getClass();
                }
                return Object.class;
            }
        };
    }

    /** Pastel başlıklı, ferah satırlı tablo */
    public static JTable tablo(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(34);
        t.setShowVerticalLines(false);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        t.setBackground(Tema.KART);
        t.setForeground(Tema.METIN);

        DefaultTableCellRenderer baslikCizici = new DefaultTableCellRenderer();
        baslikCizici.setBackground(Tema.YAN_MENU);
        baslikCizici.setForeground(Tema.METIN);
        baslikCizici.setFont(Tema.KALIN);
        baslikCizici.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        t.getTableHeader().setDefaultRenderer(baslikCizici);
        t.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer hucre = new DefaultTableCellRenderer();
        hucre.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        t.setDefaultRenderer(Object.class, hucre);

        // LocalDate sütunları gg.aa.yyyy biçiminde (sıralama yine tarih olarak çalışır)
        DefaultTableCellRenderer tarihCizici = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object v) {
                setText(v instanceof java.time.LocalDate
                        ? ((java.time.LocalDate) v).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        : v == null ? "-" : v.toString());
            }
        };
        tarihCizici.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        t.setDefaultRenderer(java.time.LocalDate.class, tarihCizici);
        return t;
    }

    public static JScrollPane kaydir(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(Tema.CIZGI));
        sp.getViewport().setBackground(Tema.KART);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /** ID sütununu gizler (ID modelde kalır, ekranda görünmez) */
    public static void idGizle(JTable t) {
        t.getColumnModel().getColumn(0).setMinWidth(0);
        t.getColumnModel().getColumn(0).setMaxWidth(0);
        t.getColumnModel().getColumn(0).setPreferredWidth(0);
    }

    /** Seçili satırın ID'si (sıralama yapılmış olsa bile doğru satır) */
    /** Sütun genişliklerini sırayla ayarlar */
    public static void genislikler(JTable t, int... w) {
        for (int i = 0; i < w.length && i < t.getColumnCount(); i++) {
            if (w[i] > 0) t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
    }

    public static int seciliId(JTable t) {
        int s = t.getSelectedRow();
        return s < 0 ? -1 : (int) t.getModel().getValueAt(t.convertRowIndexToModel(s), 0);
    }

    public static void hata(Component c, String mesaj) {
        JOptionPane.showMessageDialog(c, mesaj, "Ups!", JOptionPane.WARNING_MESSAGE);
    }

    public static void bilgi(Component c, String mesaj) {
        JOptionPane.showMessageDialog(c, mesaj, "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean onay(Component c, String mesaj) {
        return JOptionPane.showConfirmDialog(c, mesaj, "Onay", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** SQL hatalarını anlaşılır mesaja çevirir */
    public static void sqlHatasi(Component c, SQLException e) {
        String m = String.valueOf(e.getMessage());
        if (m.contains("UNIQUE") && m.contains("tc_no")) hata(c, "Bu TC Kimlik No ile kayıtlı bir sahip zaten var.");
        else if (m.contains("UNIQUE") && m.contains("cip_no")) hata(c, "Bu mikroçip numarası başka bir hayvana kayıtlı.");
        else if (m.contains("UNIQUE")) hata(c, "Bu kayıt zaten mevcut (aynı saatte randevu olabilir).");
        else if (m.contains("FOREIGN KEY")) hata(c, "Bu kayda bağlı başka kayıtlar olduğu için işlem yapılamadı.");
        else hata(c, "Veritabanı hatası:\n" + m);
    }

    public static String para(double tutar) {
        return String.format(java.util.Locale.forLanguageTag("tr"), "%,.0f TL", tutar);
    }
}
