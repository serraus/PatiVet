package com.vetklinik.util;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * Fotoğraf işlemleri (DOSYA I/O):
 * - Seçilen fotoğrafı proje içindeki "fotograflar" klasörüne kopyalar
 * - Fotoğrafı yuvarlak kırpıp istenen boyuta küçültür (önbellekli)
 */
public final class FotoUtil {

    public static final String FOTO_KLASORU = "fotograflar";
    public static final String IRK_KLASORU = "resimler/irklar";

    private static final Map<String, BufferedImage> ONBELLEK = new HashMap<>();

    private FotoUtil() { }

    /** Fotoğrafı kopyalar ve veritabanına yazılacak göreli yolu döndürür. */
    public static String kopyala(File kaynak, String onEk) throws IOException {
        String ad = kaynak.getName();
        String uzanti = ad.contains(".") ? ad.substring(ad.lastIndexOf('.')).toLowerCase() : ".jpg";
        Path klasor = Paths.get(FOTO_KLASORU);
        Files.createDirectories(klasor);
        Path hedef = klasor.resolve(onEk + "_" + System.currentTimeMillis() + uzanti);
        Files.copy(kaynak.toPath(), hedef, StandardCopyOption.REPLACE_EXISTING);
        return hedef.toString().replace('\\', '/');
    }

    /** Irk için gerçek fotoğraf varsa yolunu döndürür (jpg/png/jpeg). */
    public static String irkFotografi(String dosyaAdi) {
        for (String uz : new String[]{".jpg", ".png", ".jpeg"}) {
            File f = new File(IRK_KLASORU, dosyaAdi + uz);
            if (f.exists()) return f.getPath();
        }
        return null;
    }

    /** Resmi kare kırpıp yuvarlak maske uygular. Dosya yoksa/bozuksa null döner. */
    public static BufferedImage yuvarlakResim(String yol, int boyut) {
        if (yol == null) return null;
        String anahtar = yol + "@" + boyut;
        if (ONBELLEK.containsKey(anahtar)) return ONBELLEK.get(anahtar);
        try {
            File f = new File(yol);
            if (!f.exists()) return null;
            BufferedImage kaynak = ImageIO.read(f);
            if (kaynak == null) return null;
            int kenar = Math.min(kaynak.getWidth(), kaynak.getHeight());
            int x = (kaynak.getWidth() - kenar) / 2;
            int y = (kaynak.getHeight() - kenar) / 2;

            BufferedImage sonuc = new BufferedImage(boyut, boyut, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = sonuc.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setClip(new Ellipse2D.Double(0, 0, boyut, boyut));
            g.drawImage(kaynak, 0, 0, boyut, boyut, x, y, x + kenar, y + kenar, null);
            g.dispose();
            ONBELLEK.put(anahtar, sonuc);
            return sonuc;
        } catch (IOException e) {
            return null;
        }
    }
}
