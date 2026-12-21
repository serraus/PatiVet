package com.vetklinik.ui.grafik;

import com.vetklinik.dao.RaporDao.Doluluk;
import com.vetklinik.model.Veteriner;
import com.vetklinik.ui.ikon.HekimAvatari;
import com.vetklinik.ui.tema.Tema;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** KALITIM: Hekimlerin bugünkü doluluk çubukları (avatar + kapsül çubuk + "3/14") */
public class DolulukGrafik extends GrafikPaneli {

    private List<Doluluk> satirlar = new ArrayList<>();

    public DolulukGrafik(String baslik) {
        super(baslik);
        vurguRengi(Tema.LAVANTA);
    }

    public void setSatirlar(List<Doluluk> s) {
        this.satirlar = s;
        repaint();
    }

    @Override
    protected boolean veriYok() {
        return satirlar.isEmpty();
    }

    @Override
    protected void grafikCiz(Graphics2D g, Rectangle alan) {
        int n = satirlar.size();
        int satir = Math.min(56, alan.height / n);
        int av = Math.min(40, satir - 10);
        int y = alan.y + 4;
        for (int i = 0; i < n; i++) {
            Doluluk d = satirlar.get(i);
            Veteriner v = d.veteriner();
            Color renk = Tema.renk(v.getRenk(), Tema.NANE);
            if (i == vurgulu) {
                g.setColor(Tema.acik(renk, 0.82));
                g.fillRoundRect(alan.x, y, alan.width, satir - 4, 16, 16);
            }
            g.drawImage(HekimAvatari.resim(v.getId(), v.getRenk(), av), alan.x + 6, y + (satir - 4 - av) / 2, null);
            int tx = alan.x + av + 16;
            g.setFont(Tema.KALIN);
            g.setColor(Tema.METIN);
            g.drawString(v.getKisaAd(), tx, y + satir / 2 - 6);
            g.setFont(Tema.KUCUK);
            g.setColor(Tema.SOLUK);
            g.drawString(v.getUzmanlik() == null ? "" : v.getUzmanlik(), tx, y + satir / 2 + 9);

            int bx = alan.x + (int) (alan.width * 0.48), bw = alan.x + alan.width - bx - 74, by = y + satir / 2 - 10;
            RoundRectangle2D zemin = new RoundRectangle2D.Double(bx, by, bw, 16, 16, 16);
            g.setColor(new Color(0xF6EEE6));
            g.fill(zemin);
            String sag;
            if (d.izinli()) {
                g.setColor(Tema.acik(Tema.LAVANTA, 0.45));
                g.fill(zemin);
                g.setFont(Tema.KALIN.deriveFont(11f));
                g.setColor(Tema.koyu(Tema.LAVANTA, 0.35));
                g.drawString("İzinde  z z Z", bx + 10, by + 12);
                sag = "izinli";
            } else if (d.calismiyor()) {
                g.setFont(Tema.KUCUK);
                g.setColor(Tema.SOLUK);
                g.drawString("Bugün çalışmıyor", bx + 10, by + 12);
                sag = "—";
            } else {
                int dw = (int) Math.round(bw * d.oran());
                if (dw > 0) {
                    g.setPaint(new GradientPaint(bx, 0, Tema.acik(renk, 0.2), bx + bw, 0, Tema.koyu(renk, 0.12)));
                    g.fill(new RoundRectangle2D.Double(bx, by, Math.max(dw, 16), 16, 16, 16));
                    g.setColor(new Color(255, 255, 255, 90));
                    g.fillRoundRect(bx + 4, by + 3, Math.max(dw - 8, 4), 4, 4, 4);
                }
                sag = d.dolu() + " / " + d.toplam();
            }
            g.setFont(Tema.KALIN);
            g.setColor(Tema.METIN);
            g.drawString(sag, alan.x + alan.width - 8 - g.getFontMetrics().stringWidth(sag), by + 13);
            String ipucu = "<b>" + v.getKisaAd() + "</b><br>" + (d.izinli() ? "Bugün izinli"
                    : d.calismiyor() ? "Bugün çalışma saati yok"
                    : d.dolu() + " dolu, " + (d.toplam() - d.dolu()) + " boş saat (%" + Math.round(d.oran() * 100) + ")");
            bolgeEkle(new Rectangle(alan.x, y, alan.width, satir - 4), ipucu);
            y += satir;
        }
    }
}
