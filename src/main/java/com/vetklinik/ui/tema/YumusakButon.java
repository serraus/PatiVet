package com.vetklinik.ui.tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Yuvarlak köşeli, üzerine gelince renk değiştiren pastel buton. */
public class YumusakButon extends JButton {

    private final Color renk;
    private boolean uzerinde;

    public YumusakButon(String yazi, Color renk) {
        super(yazi);
        this.renk = renk;
        setFont(Tema.KALIN);
        setForeground(Color.WHITE);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { uzerinde = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { uzerinde = false; repaint(); }
        });
    }

    /** Açık renkli (beyaz zeminli) ikincil buton */
    public static YumusakButon ikincil(String yazi) {
        YumusakButon b = new YumusakButon(yazi, Tema.YAN_MENU);
        b.setForeground(Tema.METIN);
        return b;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Tema.antialias(g2);
        Color c = !isEnabled() ? new Color(0xDDD5CC) : (uzerinde ? Tema.koyu(renk, 0.08) : renk);
        if (getModel().isPressed()) c = Tema.koyu(renk, 0.15);
        g2.setColor(c);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
        g2.dispose();
        super.paintComponent(g);
    }
}
