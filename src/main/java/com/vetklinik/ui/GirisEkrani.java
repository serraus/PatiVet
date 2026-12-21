package com.vetklinik.ui;

import com.vetklinik.dao.GunlukDao;
import com.vetklinik.dao.KullaniciDao;
import com.vetklinik.model.GirisSonucu;
import com.vetklinik.model.Kullanici;
import com.vetklinik.ui.ikon.Illustrasyon;
import com.vetklinik.ui.tema.Tema;
import com.vetklinik.ui.tema.YumusakButon;
import com.vetklinik.ui.tema.YuvarlakPanel;
import com.vetklinik.util.Oturum;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

/**
 * Açılış ekranı, iki kapı:
 *  - Solda: HAYVAN SAHİPLERİ için şifresiz online randevu portalı
 *  - Sağda: PERSONEL girişi (yönetici, sekreter, veteriner hekim)
 */
public class GirisEkrani extends JFrame {

    private final JTextField txtKullanici = new JTextField(16);
    private final JPasswordField txtSifre = new JPasswordField(16);
    private final KullaniciDao dao = new KullaniciDao();

    public GirisEkrani() {
        super("PatiVet - Hoş geldiniz");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 580);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        SahipKapisi sol = new SahipKapisi();
        sol.setPreferredSize(new Dimension(560, 0));
        add(sol, BorderLayout.WEST);
        add(formPaneli(), BorderLayout.CENTER);
    }

    private JPanel formPaneli() {
        JPanel dis = new JPanel(new GridBagLayout());
        dis.setBackground(Tema.ARKA_PLAN);

        YuvarlakPanel kart = new YuvarlakPanel(new BorderLayout(0, 14));
        kart.setBorder(BorderFactory.createEmptyBorder(24, 26, 22, 26));
        kart.setPreferredSize(new Dimension(340, 420));

        JLabel etiket = new JLabel("PERSONEL GİRİŞİ");
        etiket.setFont(Tema.KALIN.deriveFont(11f));
        etiket.setForeground(Tema.NANE_KOYU);
        JLabel baslik = new JLabel("Tekrar hoş geldin!");
        baslik.setFont(Tema.BASLIK);
        baslik.setForeground(Tema.METIN);
        JLabel alt = new JLabel("Patili dostlarımız seni bekliyor.");
        alt.setForeground(Tema.SOLUK);
        JPanel ust = new JPanel(new GridLayout(3, 1, 0, 2));
        ust.setOpaque(false);
        ust.add(etiket);
        ust.add(baslik);
        ust.add(alt);

        JPanel alanlar = new JPanel(new GridLayout(4, 1, 0, 4));
        alanlar.setOpaque(false);
        alanlar.add(new JLabel("Kullanıcı adı"));
        alanlar.add(txtKullanici);
        alanlar.add(new JLabel("Şifre"));
        alanlar.add(txtSifre);

        YumusakButon btn = new YumusakButon("Giriş Yap", Tema.NANE_KOYU);
        btn.addActionListener(e -> girisYap());
        getRootPane().setDefaultButton(btn);

        // GÜVENLİK: giriş bilgileri ekranda yazmaz. 5 hatalı denemede hesap 5 dk kilitlenir.
        JLabel ipucu = new JLabel("<html>Şifrenizi unuttuysanız klinik yöneticinize başvurun.<br>"
                + "Güvenliğiniz için " + KullaniciDao.MAKS_HATA + " hatalı denemede hesap "
                + KullaniciDao.KILIT_DAKIKA + " dakika kilitlenir.</html>");
        ipucu.setFont(Tema.KUCUK);
        ipucu.setForeground(Tema.SOLUK);

        JPanel altKisim = new JPanel(new BorderLayout(0, 10));
        altKisim.setOpaque(false);
        altKisim.add(btn, BorderLayout.NORTH);
        altKisim.add(ipucu, BorderLayout.SOUTH);

        kart.add(ust, BorderLayout.NORTH);
        kart.add(alanlar, BorderLayout.CENTER);
        kart.add(altKisim, BorderLayout.SOUTH);
        dis.add(kart);
        return dis;
    }

    private void girisYap() {
        String k = txtKullanici.getText().trim();
        String s = new String(txtSifre.getPassword());
        if (k.isEmpty() || s.isEmpty()) {
            UiYardimci.hata(this, "Kullanıcı adı ve şifre giriniz.");
            return;
        }
        try {
            GirisSonucu sonuc = dao.girisYap(k, s);
            txtSifre.setText("");
            switch (sonuc.durum()) {   // enum ile ok (->) yazımlı switch
                case BASARILI -> {
                    Kullanici kullanici = sonuc.kullanici();
                    Oturum.ac(kullanici);
                    GunlukDao.yaz("Sisteme giriş yaptı");
                    dispose();
                    new AnaPencere(kullanici).setVisible(true);
                }
                case PASIF -> UiYardimci.hata(this, "Bu hesap yönetici tarafından pasif yapılmış. Lütfen yöneticinize başvurun.");
                case KILITLI -> UiYardimci.hata(this, "Çok sayıda hatalı deneme yapıldığı için bu hesap geçici olarak kilitlendi.\n"
                        + "Kilit " + sonuc.kilitBitis().format(DateTimeFormatter.ofPattern("HH:mm")) + " itibarıyla açılır "
                        + "ya da yöneticiniz şifrenizi sıfırlayabilir.");
                case HATALI -> UiYardimci.hata(this, "Kullanıcı adı veya şifre hatalı."
                        + (sonuc.kalanHak() > 0 && sonuc.kalanHak() <= 2
                            ? "\nDikkat: " + sonuc.kalanHak() + " hatalı denemeden sonra hesap " + KullaniciDao.KILIT_DAKIKA + " dk kilitlenir."
                            : ""));
            }
        } catch (SQLException e) {
            UiYardimci.sqlHatasi(this, e);
        }
    }

    private void portaliAc() {
        Oturum.kapat();
        dispose();
        new RandevuPortali().setVisible(true);
    }

    /** Sol taraf: manzara + hayvan sahiplerine "şifresiz randevu" çağrısı */
    private class SahipKapisi extends JPanel {
        SahipKapisi() {
            super(null);   // serbest yerleşim: buton çizimin üzerine konur
            YumusakButon btn = new YumusakButon("Şifresiz Online Randevu Al  →", new Color(0xE987A8));
            btn.setFont(Tema.ALT_BASLIK);
            btn.setBounds(40, 470, 300, 46);
            btn.addActionListener(e -> portaliAc());
            add(btn);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Tema.antialias(g2);
            int w = getWidth(), h = getHeight();
            // üstte manzara (gökyüzü, klinik, hayvanlar), altta krem zemin
            Graphics2D m = (Graphics2D) g2.create();
            m.clipRect(0, 0, w, 300);
            Illustrasyon.portalManzarasi(m, w, 300);
            m.dispose();
            g2.setColor(new Color(0xFFF3E6));
            g2.fillRect(0, 300, w, h - 300);
            for (int i = 0; i < 6; i++) {
                Illustrasyon.patiIzi(g2, 470 + (i % 2) * 26, 520 - i * 34, 16, -20, new Color(246, 166, 193, 60 + i * 12));
            }
            g2.setColor(Tema.METIN);
            g2.setFont(Tema.DEV.deriveFont(32f));
            g2.drawString("PatiVet", 40, 352);
            g2.setFont(Tema.ALT_BASLIK.deriveFont(17f));
            g2.setColor(Tema.koyu(new Color(0xE987A8), 0.25));
            g2.drawString("Hayvan sahibi misiniz?", 42, 392);
            g2.setFont(Tema.NORMAL.deriveFont(14f));
            g2.setColor(Tema.METIN);
            g2.drawString("Üyelik ve şifre yok. TC Kimlik No ve telefonunuzla", 42, 420);
            g2.drawString("hekimlerimizin boş saatlerini görüp hemen randevu alın.", 42, 442);
            g2.dispose();
        }
    }
}
