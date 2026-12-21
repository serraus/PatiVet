package com.vetklinik.ui.bilesen;

import javax.swing.*;
import java.awt.*;

/** Scrollable ARAYÜZÜ: kaydırma alanına konunca genişliği pencereye uyar, sadece dikey kayar. */
public class GenislikTakipPaneli extends JPanel implements Scrollable {

    public GenislikTakipPaneli(LayoutManager l) {
        super(l);
        setOpaque(false);
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }
}
