package com.vetklinik.ui.tema;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.*;

/** Uygulamanın pastel renk paleti, yazı tipleri ve genel görünüm ayarları. */
public final class Tema {

    private Tema() { }

    // ---- Pastel palet ----
    public static final Color ARKA_PLAN  = new Color(0xFFF8F1);   // krem
    public static final Color KART       = Color.WHITE;
    public static final Color YAN_MENU   = new Color(0xFFEFE3);   // şeftali açık
    public static final Color NANE       = new Color(0x7FCDBB);   // ana renk
    public static final Color NANE_KOYU  = new Color(0x3E9E8A);
    public static final Color SEFTALI    = new Color(0xFFB39E);
    public static final Color LAVANTA    = new Color(0xB9A7E8);
    public static final Color LIMON      = new Color(0xFFD97D);
    public static final Color PEMBE      = new Color(0xF6A6C1);
    public static final Color GOK        = new Color(0x9CC9F0);
    public static final Color KIRMIZI    = new Color(0xE05A5A);
    public static final Color YESIL      = new Color(0x5CB85C);
    public static final Color TURUNCU    = new Color(0xF0A04B);
    public static final Color METIN      = new Color(0x4A3F35);   // sıcak kahverengi
    public static final Color SOLUK      = new Color(0x9A8C80);
    public static final Color CIZGI      = new Color(0xF0E2D6);

    /** Grafiklerde sırayla kullanılan renkler */
    public static final Color[] PALET = {NANE, SEFTALI, LAVANTA, LIMON, PEMBE, GOK, new Color(0xA8D58A)};

    public static final String YAZI_AILESI = yaziAilesiSec();
    public static final Font NORMAL = new Font(YAZI_AILESI, Font.PLAIN, 13);
    public static final Font KALIN = new Font(YAZI_AILESI, Font.BOLD, 13);
    public static final Font KUCUK = new Font(YAZI_AILESI, Font.PLAIN, 11);
    public static final Font ALT_BASLIK = new Font(YAZI_AILESI, Font.BOLD, 15);
    public static final Font BASLIK = new Font(YAZI_AILESI, Font.BOLD, 22);
    public static final Font DEV = new Font(YAZI_AILESI, Font.BOLD, 30);

    /** Sistemde varsa yumuşak görünümlü bir yazı tipi seçer. */
    private static String yaziAilesiSec() {
        String[] tercihler = {"Segoe UI", "Nunito", "Quicksand", "Ubuntu", "Helvetica Neue", "Arial"};
        try {
            java.util.Set<String> mevcut = new java.util.HashSet<>(java.util.Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String t : tercihler) if (mevcut.contains(t)) return t;
        } catch (Exception ignored) { }
        return Font.SANS_SERIF;
    }

    /** "#AABBCC" → Color (hatalıysa varsayılan) */
    public static Color renk(String hex, Color varsayilan) {
        try {
            return hex == null ? varsayilan : Color.decode(hex);
        } catch (NumberFormatException e) {
            return varsayilan;
        }
    }

    public static Color acik(Color c, double oran) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * oran),
                (int) (c.getGreen() + (255 - c.getGreen()) * oran),
                (int) (c.getBlue() + (255 - c.getBlue()) * oran));
    }

    public static Color koyu(Color c, double oran) {
        return new Color((int) (c.getRed() * (1 - oran)), (int) (c.getGreen() * (1 - oran)),
                (int) (c.getBlue() * (1 - oran)));
    }

    public static Border bosluk(int b) {
        return BorderFactory.createEmptyBorder(b, b, b, b);
    }

    public static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /** Swing'in varsayılan renk ve yazı tiplerini pastel temaya çevirir. */
    public static void uygula() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { }

        java.util.Enumeration<Object> anahtarlar = UIManager.getDefaults().keys();
        while (anahtarlar.hasMoreElements()) {
            Object k = anahtarlar.nextElement();
            if (UIManager.get(k) instanceof FontUIResource) UIManager.put(k, new FontUIResource(NORMAL));
        }
        UIManager.put("Panel.background", new ColorUIResource(ARKA_PLAN));
        UIManager.put("OptionPane.background", new ColorUIResource(ARKA_PLAN));
        UIManager.put("CheckBox.background", new ColorUIResource(KART));
        UIManager.put("Label.foreground", new ColorUIResource(METIN));
        UIManager.put("TextField.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CIZGI, 1, true), bosluk(5)));
        UIManager.put("TextArea.border", bosluk(5));
        UIManager.put("ComboBox.background", new ColorUIResource(KART));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(acik(NANE, 0.5)));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(METIN));
        UIManager.put("Table.selectionBackground", new ColorUIResource(acik(NANE, 0.55)));
        UIManager.put("Table.selectionForeground", new ColorUIResource(METIN));
        UIManager.put("Table.gridColor", new ColorUIResource(CIZGI));
        UIManager.put("List.selectionBackground", new ColorUIResource(acik(NANE, 0.55)));
        UIManager.put("List.selectionForeground", new ColorUIResource(METIN));
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(CIZGI));
        UIManager.put("TabbedPane.selected", new ColorUIResource(KART));
        UIManager.put("TabbedPane.contentAreaColor", new ColorUIResource(KART));
        UIManager.put("ToolTip.background", new ColorUIResource(acik(LIMON, 0.6)));
    }
}
