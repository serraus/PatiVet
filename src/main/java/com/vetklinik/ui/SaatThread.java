package com.vetklinik.ui;

import javax.swing.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * THREAD örneği: Yan menüdeki saati her saniye günceller.
 * Swing bileşenleri sadece Event Dispatch Thread'de değiştirilir → invokeLater.
 */
public class SaatThread extends Thread {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("d MMMM EEEE  HH:mm:ss", Locale.forLanguageTag("tr"));
    private final JLabel etiket;
    private volatile boolean calisiyor = true;

    public SaatThread(JLabel etiket) {
        super("saat-thread");
        this.etiket = etiket;
        setDaemon(true);
    }

    @Override
    public void run() {
        while (calisiyor) {
            String zaman = LocalDateTime.now().format(FORMAT);
            SwingUtilities.invokeLater(() -> etiket.setText(zaman));
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public void durdur() {
        calisiyor = false;
        interrupt();
    }
}
