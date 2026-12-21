package com.vetklinik.db;

import com.vetklinik.util.SifreUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/**
 * SINGLETON: tek veritabanı bağlantısı.
 * SQLite kullanılır → kurulum gerekmez, proje klasöründe "pativet.db" oluşur.
 */
public final class Veritabani {

    private static final String URL = "jdbc:sqlite:pativet.db";
    private static Veritabani ornek;
    private Connection baglanti;

    private Veritabani() { }

    public static synchronized Veritabani getInstance() {
        if (ornek == null) ornek = new Veritabani();
        return ornek;
    }

    public Connection getBaglanti() throws SQLException {
        if (baglanti == null || baglanti.isClosed()) {
            baglanti = DriverManager.getConnection(URL);
            try (Statement st = baglanti.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
        }
        return baglanti;
    }

    /** Yedeklerin tutulduğu klasör (programın çalıştığı klasörde) */
    public static final Path YEDEK_KLASORU = Paths.get("yedekler");

    /**
     * YEDEKLEME: SQLite'ın "VACUUM INTO" komutu veritabanının tutarlı bir kopyasını tek dosya olarak yazar.
     * Program açıkken bile güvenlidir (dosyayı elle kopyalamaktan farkı: yarım kalmış yazma kopyalanmaz).
     * @return oluşan yedek dosyası
     */
    public Path yedekAl() throws SQLException, IOException {
        Files.createDirectories(YEDEK_KLASORU);
        String ad = "pativet-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".db";
        Path hedef = YEDEK_KLASORU.resolve(ad).toAbsolutePath();
        try (PreparedStatement ps = getBaglanti().prepareStatement("VACUUM INTO ?")) {
            ps.setString(1, hedef.toString());
            ps.executeUpdate();
        }
        return hedef;
    }

    /** Var olan yedekler, en yeni önce (NIO + Stream) */
    public List<Path> yedekler() throws IOException {
        if (!Files.isDirectory(YEDEK_KLASORU)) return List.of();
        try (Stream<Path> s = Files.list(YEDEK_KLASORU)) {
            return s.filter(p -> p.getFileName().toString().endsWith(".db"))
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                    .toList();
        }
    }

    public void kapat() {
        try {
            if (baglanti != null) baglanti.close();
        } catch (SQLException ignored) { }
    }

    /**
     * Tablolar yoksa oluşturur, eski sürümden kalan veritabanını günceller (ALTER TABLE),
     * görünümleri yeniden kurar; veritabanı boşsa örnek verileri yükler.
     */
    public void hazirla() throws SQLException {
        Connection c = getBaglanti();
        try (Statement st = c.createStatement()) {
            for (String sql : Sema.TABLOLAR) st.execute(sql);
            eskiSemayiGuncelle(c);
            for (String v : new String[]{"v_hayvan_detay", "v_muayene_detay", "v_asi_detay", "v_odeme_detay", "v_anket_detay"}) {
                st.execute("DROP VIEW IF EXISTS " + v);
            }
            for (String sql : Sema.GORUNUMLER) st.execute(sql);
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM kullanicilar")) {
                if (rs.next() && rs.getInt(1) == 0) ornekVeriler(c);
            }
        }
    }

    /**
     * GEÇİŞ (migration): PatiVet'in ilk sürümüyle oluşmuş pativet.db silinmeden yeni sürüme uyarlanır.
     * Eksik sütunlar ALTER TABLE ile eklenir, hekimlere varsayılan çalışma saati verilir.
     */
    private void eskiSemayiGuncelle(Connection c) throws SQLException {
        sutunEkle(c, "kullanicilar", "veteriner_id", "INTEGER REFERENCES veterinerler(id) ON DELETE SET NULL");
        sutunEkle(c, "kullanicilar", "aktif", "INTEGER NOT NULL DEFAULT 1");
        sutunEkle(c, "veterinerler", "renk", "TEXT NOT NULL DEFAULT '#7FCDBB'");
        sutunEkle(c, "muayeneler", "kaynak", "TEXT NOT NULL DEFAULT 'KLINIK'");
        sutunEkle(c, "muayeneler", "olusturma", "TEXT");
        sutunEkle(c, "veterinerler", "muayene_ucreti", "REAL NOT NULL DEFAULT 500");
        // Güvenlik, hekim profili ve KVKK sürümü
        sutunEkle(c, "kullanicilar", "hatali_deneme", "INTEGER NOT NULL DEFAULT 0");
        sutunEkle(c, "kullanicilar", "kilit_bitis", "TEXT");
        sutunEkle(c, "kullanicilar", "son_giris", "TEXT");
        sutunEkle(c, "sahipler", "kvkk_onay", "TEXT");
        sutunEkle(c, "veterinerler", "ozgecmis", "TEXT");
        sutunEkle(c, "veterinerler", "mezun_okul", "TEXT");
        sutunEkle(c, "veterinerler", "baslama_yili", "INTEGER");
        // Sahip değerlendirme sekmesi sürümü: düzenleme zamanı ve yönetici moderasyonu
        sutunEkle(c, "anketler", "duzenleme", "TEXT");
        sutunEkle(c, "anketler", "gizli", "INTEGER NOT NULL DEFAULT 0 CHECK (gizli IN (0,1))");
        try (Statement st = c.createStatement()) {
            boolean saatYok;
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM calisma_saatleri")) {
                saatYok = rs.next() && rs.getInt(1) == 0;
            }
            if (saatYok) {   // eski hekimler: Pzt-Cuma 09-17, Cumartesi 09-13
                for (int gun = 1; gun <= 6; gun++) {
                    st.executeUpdate("INSERT INTO calisma_saatleri(veteriner_id, gun, baslangic, bitis) "
                            + "SELECT id, " + gun + ", '09:00', '" + (gun == 6 ? "13:00" : "17:00") + "' FROM veterinerler");
                }
            }
            st.executeUpdate("UPDATE kullanicilar SET veteriner_id = (SELECT MIN(id) FROM veterinerler) "
                    + "WHERE rol='VETERINER' AND veteriner_id IS NULL");
        }
    }

    /** Sütun yoksa ekler (PRAGMA table_info ile kontrol) */
    private static void sutunEkle(Connection c, String tablo, String sutun, String tanim) throws SQLException {
        try (Statement st = c.createStatement()) {
            try (ResultSet rs = st.executeQuery("PRAGMA table_info(" + tablo + ")")) {
                while (rs.next()) {
                    if (sutun.equalsIgnoreCase(rs.getString("name"))) return;
                }
            }
            st.execute("ALTER TABLE " + tablo + " ADD COLUMN " + sutun + " " + tanim);
        }
    }

    /** VARARGS + PreparedStatement ile tek satırlık ekleme yardımcısı */
    private static void ekle(Connection c, String sql, Object... p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            ps.executeUpdate();
        }
    }

    /** TRANSACTION: Örnek verilerin hepsi eklenir ya da hiçbiri eklenmez. */
    private void ornekVeriler(Connection c) throws SQLException {
        c.setAutoCommit(false);
        try {

            // ---- Türler ----
            String tur = "INSERT INTO turler(ad, ikon) VALUES (?,?)";
            ekle(c, tur, "Kedi", "KEDI");
            ekle(c, tur, "Köpek", "KOPEK");
            ekle(c, tur, "Kuş", "KUS");
            ekle(c, tur, "Tavşan", "TAVSAN");
            ekle(c, tur, "Hamster", "HAMSTER");
            ekle(c, tur, "Kaplumbağa", "KAPLUMBAGA");

            // ---- Irklar: (tür, ad, açıklama, ömür, boyut, renk) ----
            String irk = "INSERT INTO irklar(tur_id, ad, aciklama, omur, boyut, renk) VALUES (?,?,?,?,?,?)";
            ekle(c, irk, 1, "Van Kedisi", "Türkiye'ye özgü. Çoğunlukla bembeyaz tüylü, sıklıkla iki farklı göz rengine sahip ve suyu seven nadir kedilerden.", "12-17 yıl", "Orta", "#FFFFFF");
            ekle(c, irk, 1, "Ankara Kedisi", "Uzun ipeksi tüylü, zarif ve oyuncu bir Türk ırkı. Sahibine çok bağlıdır.", "12-18 yıl", "Küçük", "#FFF3DC");
            ekle(c, irk, 1, "Tekir", "Alnında 'M' deseni olan çizgili tüyleriyle tanınır. Dayanıklı ve uyumludur.", "12-18 yıl", "Orta", "#A3A3A3");
            ekle(c, irk, 1, "British Shorthair", "Yuvarlak yüzlü, tıknaz ve sakin. Mavi-gri tüyleriyle bilinir.", "12-20 yıl", "Orta", "#8C9DAD");
            ekle(c, irk, 1, "Scottish Fold", "Öne katlanmış kulakları ile baykuşa benzeyen sevimli yüzü vardır.", "11-15 yıl", "Orta", "#D9B994");
            ekle(c, irk, 1, "İran Kedisi", "Basık yüzlü, uzun ve gür tüylü. Düzenli tüy bakımı ister.", "12-17 yıl", "Orta", "#F2E2CC");
            ekle(c, irk, 1, "Sfenks", "Tüysüz görünümlü, sıcakkanlı ve ilgi seven bir ırk. Cilt bakımı önemlidir.", "13-15 yıl", "Orta", "#F2C4B3");
            ekle(c, irk, 2, "Golden Retriever", "Altın sarısı tüylü, çok uysal ve aile dostu. Rehber köpeği olarak da kullanılır.", "10-12 yıl", "Büyük", "#E8B54D");
            ekle(c, irk, 2, "Kangal", "Sivas kökenli Türk çoban köpeği. Güçlü, sadık ve koruyucu; siyah maskesiyle tanınır.", "12-15 yıl", "Çok Büyük", "#DCC39C");
            ekle(c, irk, 2, "Labrador Retriever", "Enerjik, zeki ve suyu seven bir ırk. Kilo kontrolüne dikkat edilmelidir.", "10-12 yıl", "Büyük", "#F0D49B");
            ekle(c, irk, 2, "Alman Kurdu", "Zeki, çalışkan ve eğitilebilir. Polis ve arama-kurtarma köpeği olarak bilinir.", "9-13 yıl", "Büyük", "#9A6534");
            ekle(c, irk, 2, "Pomeranian", "Pamuk gibi tüylü, minik ve enerjik bir oyuncak ırk.", "12-16 yıl", "Küçük", "#F3A35C");
            ekle(c, irk, 2, "Pug", "Kırışık yüzlü, basık burunlu, neşeli bir arkadaş. Sıcak havada nefes takibi önemli.", "12-15 yıl", "Küçük", "#E5C9A2");
            ekle(c, irk, 2, "Melez (Sokak Köpeği)", "Karışık ırk; genellikle sağlıklı ve uyumlu. Sahiplenmenin en güzel hâli.", "10-15 yıl", "Orta", "#B78B63");
            ekle(c, irk, 3, "Muhabbet Kuşu", "Küçük, renkli ve sosyal. Konuşmayı öğrenebilir.", "5-10 yıl", "Küçük", "#7FD18B");
            ekle(c, irk, 3, "Kanarya", "Güzel ötüşüyle bilinen sarı renkli küçük kuş.", "10-15 yıl", "Küçük", "#FFE066");
            ekle(c, irk, 3, "Sultan Papağanı", "Başındaki tepeliği ve turuncu yanaklarıyla tanınır, çok sevecendir.", "15-20 yıl", "Küçük", "#D6D6D6");
            ekle(c, irk, 3, "Jako Papağanı", "Çok zeki, kelime dağarcığı geniş gri papağan.", "40-60 yıl", "Orta", "#9AA6B2");
            ekle(c, irk, 4, "Hollanda Lop", "Sarkık kulaklı, küçük ve uysal bir tavşan ırkı.", "7-12 yıl", "Küçük", "#C9A27E");
            ekle(c, irk, 4, "Aslan Baş", "Başının etrafındaki yele benzeri tüyleriyle tanınır.", "7-9 yıl", "Küçük", "#F3E4D2");
            ekle(c, irk, 4, "Rex Tavşanı", "Kadife gibi yumuşak, kısa tüylü tavşan.", "6-8 yıl", "Orta", "#7D7D7D");
            ekle(c, irk, 5, "Suriye Hamsterı", "En yaygın hamster türü; yalnız yaşamayı sever.", "2-3 yıl", "Küçük", "#E8B872");
            ekle(c, irk, 5, "Rus Cüce Hamsterı", "Minik, gri-beyaz tüylü ve sosyal.", "1.5-2 yıl", "Çok Küçük", "#C2C8CF");
            ekle(c, irk, 6, "Kırmızı Yanaklı Su Kaplumbağası", "Gözlerinin arkasındaki kırmızı lekeyle tanınır. Temiz su ve UVB ışık ister.", "20-30 yıl", "Küçük", "#6EA34E");
            ekle(c, irk, 6, "Kara Kaplumbağası", "Karada yaşar, otçuldur. Kış uykusuna yatar.", "50+ yıl", "Orta", "#B08050");

            // ---- Veterinerler (avatar rengiyle) ----
            String vet = "INSERT INTO veterinerler(ad, soyad, telefon, uzmanlik, renk, muayene_ucreti, ozgecmis, mezun_okul, baslama_yili) "
                       + "VALUES (?,?,?,?,?,?,?,?,?)";
            ekle(c, vet, "Deniz", "Aksoy", "05321234567", "Küçük Hayvan Hekimliği", "#7FCDBB", 600.0,
                    "Kedi ve köpeklerde koruyucu hekimlik, aşı programları ve yavru bakımı üzerine çalışıyorum. "
                    + "Her hastaya acele etmeden, sahibiyle birlikte karar vererek yaklaşırım. Korkan dostlarımız için "
                    + "'korkusuz muayene' tekniklerini uyguluyorum.", "Ankara Üniversitesi Veteriner Fakültesi", 2012);
            ekle(c, vet, "Burak", "Tan", "05331234567", "Cerrahi", "#9CC9F0", 900.0,
                    "Yumuşak doku ve ortopedi cerrahisi yapıyorum. Kalça displazisi, kırık tedavisi ve kısırlaştırma "
                    + "operasyonlarında 10 yılı aşkın deneyimim var. Ameliyat sonrası ağrı yönetimine özel önem veririm.",
                    "İstanbul Üniversitesi-Cerrahpaşa Veteriner Fakültesi", 2010);
            ekle(c, vet, "Melis", "Er", "05341234567", "Egzotik Hayvanlar", "#F6A6C1", 700.0,
                    "Kuş, tavşan, hamster ve sürüngenlerin sağlığıyla ilgileniyorum. Egzotik hayvanların beslenme ve "
                    + "barınma koşullarının hastalıkların çoğunu önlediğine inanıyorum; sahiplere ev ortamı rehberi hazırlarım.",
                    "Ankara Üniversitesi Veteriner Fakültesi", 2016);
            ekle(c, vet, "Can", "Öztürk", "05351234567", "Dahiliye", "#FFD97D", 650.0,
                    "İç hastalıkları, sindirim sistemi ve böbrek hastalıkları alanında çalışıyorum. Kan tahlili ve "
                    + "ultrason sonuçlarını sahiplerine anlaşılır bir dille anlatmayı önemserim.",
                    "Bursa Uludağ Üniversitesi Veteriner Fakültesi", 2018);

            // ---- Hekim başarıları (özgeçmiş) ----
            String bas = "INSERT INTO hekim_basarilari(veteriner_id, yil, tur, baslik, aciklama) VALUES (?,?,?,?,?)";
            ekle(c, bas, 1, 2012, "EGITIM", "Veteriner Hekimlik Lisansı", "Ankara Üniversitesi, bölüm ikincisi");
            ekle(c, bas, 1, 2017, "SERTIFIKA", "Korkusuz Muayene (Fear Free) Sertifikası", "Stresiz muayene teknikleri");
            ekle(c, bas, 1, 2021, "KONGRE", "Ulusal Küçük Hayvan Kongresi konuşmacısı", "Yavru kedilerde aşı takvimi");
            ekle(c, bas, 1, 2024, "ODUL", "Yılın Hasta Dostu Hekimi", "Bolu Veteriner Hekimler Odası");
            ekle(c, bas, 2, 2010, "EGITIM", "Veteriner Hekimlik Lisansı", "İstanbul Üniversitesi-Cerrahpaşa");
            ekle(c, bas, 2, 2015, "EGITIM", "Cerrahi Doktorası", "Ortopedik cerrahi");
            ekle(c, bas, 2, 2019, "YAYIN", "Köpeklerde kalça displazisinde erken tanı", "Hakemli dergi makalesi");
            ekle(c, bas, 2, 2023, "ODUL", "En İyi Vaka Sunumu Ödülü", "Veteriner Cerrahi Kongresi");
            ekle(c, bas, 3, 2016, "EGITIM", "Veteriner Hekimlik Lisansı", "Ankara Üniversitesi");
            ekle(c, bas, 3, 2019, "SERTIFIKA", "Egzotik Hayvan Hekimliği Sertifikası", "Kuş ve sürüngen hekimliği");
            ekle(c, bas, 3, 2022, "YAYIN", "Kaplumbağalarda UVB ışık ve kalsiyum", "Sahipler için rehber kitapçık");
            ekle(c, bas, 4, 2018, "EGITIM", "Veteriner Hekimlik Lisansı", "Bursa Uludağ Üniversitesi");
            ekle(c, bas, 4, 2022, "SERTIFIKA", "Küçük Hayvan Ultrasonografisi", "İleri düzey eğitim");
            ekle(c, bas, 4, 2025, "KONGRE", "Kedilerde kronik böbrek hastalığı paneli", "Panelist");

            // ---- Kullanıcılar: her hekimin kendi hesabı var (veteriner_id) ----
            String kul = "INSERT INTO kullanicilar(kullanici_adi, sifre_hash, gorunen_ad, rol, veteriner_id) VALUES (?,?,?,?,?)";
            ekle(c, kul, "admin", SifreUtil.hashle("admin123"), "Klinik Yöneticisi", "ADMIN", null);
            ekle(c, kul, "sekreter", SifreUtil.hashle("1234"), "Ece Yılmaz", "SEKRETER", null);
            ekle(c, kul, "veteriner", SifreUtil.hashle("1234"), "Dr. Deniz Aksoy", "VETERINER", 1);
            ekle(c, kul, "burak", SifreUtil.hashle("1234"), "Dr. Burak Tan", "VETERINER", 2);
            ekle(c, kul, "melis", SifreUtil.hashle("1234"), "Dr. Melis Er", "VETERINER", 3);
            ekle(c, kul, "can", SifreUtil.hashle("1234"), "Dr. Can Öztürk", "VETERINER", 4);

            // ---- Çalışma saatleri (gün: 1=Pzt ... 7=Paz) ----
            String cs = "INSERT INTO calisma_saatleri(veteriner_id, gun, baslangic, bitis) VALUES (?,?,?,?)";
            for (int g = 1; g <= 5; g++) ekle(c, cs, 1, g, "09:00", "17:00");     // Deniz: hafta içi tam gün
            ekle(c, cs, 1, 6, "09:00", "13:00");                                  //        cumartesi yarım gün
            for (int g : new int[]{1, 3, 5}) ekle(c, cs, 2, g, "09:00", "17:00"); // Burak: Pzt-Çar-Cum
            for (int g : new int[]{2, 4}) ekle(c, cs, 2, g, "13:00", "17:00");    //        Sal-Per sabah ameliyatta
            for (int g = 2; g <= 6; g++) ekle(c, cs, 3, g, "10:00", "17:00");     // Melis: Sal-Cmt
            for (int g = 1; g <= 5; g++) ekle(c, cs, 4, g, "13:00", "17:00");     // Can: hafta içi öğleden sonra

            // ---- Sahipler ----
            String sah = "INSERT INTO sahipler(tc_no, ad, soyad, telefon, email, adres) VALUES (?,?,?,?,?,?)";
            ekle(c, sah, "45181909322", "Ayşe", "Kara", "05051112233", "ayse@ornek.com", "Merkez, Bolu");
            ekle(c, sah, "88657975476", "Mert", "Yıldız", "05062223344", "mert@ornek.com", "Gölköy, Bolu");
            ekle(c, sah, "42319487592", "Zehra", "Polat", "05073334455", null, "Tabaklar, Bolu");
            ekle(c, sah, "84911862582", "Okan", "Demir", "05084445566", "okan@ornek.com", "Karaçayır, Bolu");
            // KVKK onayı: Okan Demir'in onayı henüz alınmamış (güvenlik ekranında uyarı olarak görünür)
            for (int id = 1; id <= 3; id++) {
                ekle(c, "UPDATE sahipler SET kvkk_onay = datetime('now','localtime','-' || ? || ' days') WHERE id=?", 30 * id, id);
            }

            // ---- Hayvanlar: (sahip, ırk, ad, cinsiyet, doğum, kilo, renk, çip, kısır, sağlık, not) ----
            LocalDate b = LocalDate.now();
            String hay = "INSERT INTO hayvanlar(sahip_id, irk_id, ad, cinsiyet, dogum_tarihi, kilo, renk, cip_no, kisir, saglik, notlar) "
                       + "VALUES (?,?,?,?,?,?,?,?,?,?,?)";
            ekle(c, hay, 1, 1, "Pamuk", "DISI", b.minusYears(3).minusMonths(2).toString(), 4.2, "Beyaz", "900123456789012", 1, "SAGLIKLI", "Bir gözü mavi bir gözü yeşil.");
            ekle(c, hay, 1, 8, "Karamel", "ERKEK", b.minusYears(5).toString(), 31.5, "Altın sarısı", "900123456789013", 1, "KONTROL", "Kalça displazisi takibi.");
            ekle(c, hay, 2, 3, "Duman", "ERKEK", b.minusMonths(7).toString(), 3.1, "Gri tekir", null, 0, "TEDAVIDE", "Mama değişiminden sonra ishal.");
            ekle(c, hay, 2, 15, "Limon", "DISI", b.minusYears(1).toString(), 0.04, "Yeşil-sarı", null, 0, "SAGLIKLI", null);
            ekle(c, hay, 3, 9, "Zeytin", "ERKEK", b.minusYears(2).minusMonths(6).toString(), 48.0, "Krem, siyah maske", "900123456789014", 0, "SAGLIKLI", "Çok uysal.");
            ekle(c, hay, 3, 19, "Fındık", "DISI", b.minusYears(1).minusMonths(3).toString(), 1.6, "Kahverengi", null, 1, "KRITIK", "Diş uzaması, iştahsızlık.");
            ekle(c, hay, 4, 22, "Minnoş", "DISI", b.minusMonths(10).toString(), 0.15, "Altın", null, 0, "SAGLIKLI", null);
            ekle(c, hay, 4, 24, "Tosbi", "ERKEK", b.minusYears(4).toString(), 0.9, "Yeşil", null, 0, "SAGLIKLI", "UVB lamba önerildi.");
            ekle(c, hay, 4, 13, "Paşa", "ERKEK", b.minusYears(6).toString(), 8.4, "Açık bej", "900123456789015", 1, "KONTROL", "Nefes darlığı takibi.");

            // ---- Muayeneler (geçmiş ve bugün) ----
            String mua = "INSERT INTO muayeneler(hayvan_id, veteriner_id, tarih, saat, sikayet, teshis, tedavi, ates, kilo, ucret, durum, olusturma) "
                       + "VALUES (?,?,?,?,?,?,?,?,?,?,?,datetime('now','localtime'))";
            ekle(c, mua, 1, 1, b.minusMonths(5).toString(), "10:00", "Genel kontrol", "Rutin kontrol (sağlıklı)", "Karma aşı yapıldı", 38.5, 4.0, 650.0, "TAMAMLANDI");
            ekle(c, mua, 2, 2, b.minusMonths(4).toString(), "11:30", "Topallama", "Kalça displazisi (hafif)", "Eklem desteği, kilo kontrolü", 38.8, 32.0, 1200.0, "TAMAMLANDI");
            ekle(c, mua, 5, 1, b.minusMonths(3).toString(), "14:00", "Kulak kaşıntısı", "Dış kulak iltihabı", "Kulak damlası 7 gün", 39.0, 47.0, 800.0, "TAMAMLANDI");
            ekle(c, mua, 9, 1, b.minusMonths(2).toString(), "09:30", "Hırıltılı solunum", "Brakisefalik sendrom", "Kilo verme, sıcaktan koruma", 38.9, 8.6, 950.0, "TAMAMLANDI");
            ekle(c, mua, 8, 3, b.minusMonths(1).toString(), "15:00", "Kabukta yumuşama", "Kalsiyum eksikliği", "Kalsiyum takviyesi + UVB", null, 0.9, 700.0, "TAMAMLANDI");
            ekle(c, mua, 3, 1, b.minusDays(3).toString(), "10:30", "İshal, halsizlik", "Gastroenterit", "Probiyotik, diyet mama", 39.4, 3.1, 900.0, "TAMAMLANDI");
            ekle(c, mua, 6, 3, b.minusDays(1).toString(), "13:00", "Yemek yemiyor", "Kesici diş uzaması", "Diş törpüleme, kontrol önerildi", 38.6, 1.6, 1100.0, "TAMAMLANDI");
            ekle(c, mua, 3, 1, b.toString(), "09:00", "Tedavi kontrolü", null, null, null, null, 600.0, "BEKLIYOR");
            ekle(c, mua, 6, 3, b.toString(), "11:00", "Diş kontrolü", null, null, null, null, 700.0, "BEKLIYOR");
            ekle(c, mua, 2, 2, b.toString(), "14:30", "Kalça kontrolü", null, null, null, null, 900.0, "BEKLIYOR");
            ekle(c, mua, 4, 3, b.minusMonths(5).plusDays(9).toString(), "11:00", "Tüy dökümü", "Mevsimsel tüy değişimi", "Vitamin takviyesi", null, 0.04, 450.0, "TAMAMLANDI");
            ekle(c, mua, 5, 2, b.minusMonths(4).plusDays(6).toString(), "15:30", "Pati yarası", "Yüzeysel kesik", "Pansuman, antiseptik", 38.7, 46.5, 600.0, "TAMAMLANDI");
            ekle(c, mua, 1, 4, b.minusMonths(2).plusDays(4).toString(), "14:00", "Kusma", "Tüy yumağı", "Malt macunu", 38.6, 4.1, 550.0, "TAMAMLANDI");
            ekle(c, mua, 7, 3, b.minusMonths(1).plusDays(3).toString(), "10:30", "Genel kontrol", "Rutin kontrol (sağlıklı)", null, null, 0.15, 400.0, "TAMAMLANDI");
            ekle(c, mua, 2, 4, b.minusDays(8).toString(), "15:00", "İştahsızlık", "Hafif mide hassasiyeti", "Hassas mide maması", 38.9, 31.5, 750.0, "TAMAMLANDI");
            ekle(c, mua, 7, 3, b.plusDays(2).toString(), "10:00", "İlk muayene", null, null, null, null, 700.0, "BEKLIYOR");

            // Online portaldan gelen randevular (şifresiz giriş)
            String onl = "INSERT INTO muayeneler(hayvan_id, veteriner_id, tarih, saat, sikayet, ucret, durum, kaynak, olusturma) "
                       + "VALUES (?,?,?,?,?,?,'BEKLIYOR','ONLINE',datetime('now','localtime'))";
            ekle(c, onl, 1, 1, b.toString(), "15:30", "Aşı zamanı geldi", 600.0);       // id 17
            ekle(c, onl, 8, 3, b.plusDays(1).toString(), "11:30", "Kabuk kontrolü", 700.0); // id 18
            ekle(c, onl, 9, 2, b.plusDays(3).toString(), "10:00", "Nefes kontrolü", 900.0); // id 19

            // ---- Ödemeler: tamamlananların çoğu ödenmiş; #6 Duman ödenmemiş, #7 Fındık kısmi (borç listesi için) ----
            String ode = "INSERT INTO odemeler(muayene_id, tutar, yontem, kanal, kart_son4, zaman, alan) "
                       + "VALUES (?,?,?,?,?,datetime(?, '+11 hours'),?)";
            ekle(c, ode, 1, 650.0, "KART", "KLINIK", "1881", b.minusMonths(5).toString(), "Ece Yılmaz");
            ekle(c, ode, 2, 1200.0, "NAKIT", "KLINIK", null, b.minusMonths(4).toString(), "Ece Yılmaz");
            ekle(c, ode, 3, 800.0, "KART", "KLINIK", "5512", b.minusMonths(3).toString(), "Ece Yılmaz");
            ekle(c, ode, 4, 950.0, "HAVALE", "KLINIK", null, b.minusMonths(2).toString(), "Ece Yılmaz");
            ekle(c, ode, 5, 700.0, "NAKIT", "KLINIK", null, b.minusMonths(1).toString(), "Ece Yılmaz");
            ekle(c, ode, 7, 500.0, "NAKIT", "KLINIK", null, b.minusDays(1).toString(), "Ece Yılmaz");
            ekle(c, ode, 11, 450.0, "KART", "KLINIK", "3020", b.minusMonths(5).plusDays(9).toString(), "Ece Yılmaz");
            ekle(c, ode, 12, 600.0, "NAKIT", "KLINIK", null, b.minusMonths(4).plusDays(6).toString(), "Ece Yılmaz");
            ekle(c, ode, 13, 550.0, "KART", "KLINIK", "7741", b.minusMonths(2).plusDays(4).toString(), "Ece Yılmaz");
            ekle(c, ode, 14, 400.0, "KART", "ONLINE", "4242", b.minusMonths(1).plusDays(3).toString(), "Online Portal");
            ekle(c, ode, 15, 750.0, "KART", "KLINIK", "9013", b.minusDays(8).toString(), "Ece Yılmaz");
            ekle(c, ode, 17, 600.0, "KART", "ONLINE", "4242", b.toString(), "Online Portal");     // Pamuk: önceden online ödendi

            // ---- İzinler ----
            ekle(c, "INSERT INTO izinler(veteriner_id, tarih, aciklama) VALUES (?,?,?)", 1, b.plusDays(4).toString(), "Veteriner kongresi");
            ekle(c, "INSERT INTO izinler(veteriner_id, tarih, aciklama) VALUES (?,?,?)", 3, b.plusDays(6).toString(), "Yıllık izin");

            // ---- İşlem günlüğü ----
            String gun = "INSERT INTO islem_gunlugu(zaman, kullanici, islem) VALUES (datetime('now','localtime',?),?,?)";
            ekle(c, gun, "-2 hours", "Ece Yılmaz", "Okan Demir için yeni hasta kaydı: Paşa");
            ekle(c, gun, "-90 minutes", "Online Portal", "Ayşe Kara → Pamuk için online randevu aldı");
            ekle(c, gun, "-1 hours", "Dr. Melis Er", "Fındık muayenesi tamamlandı (Kesici diş uzaması)");
            ekle(c, gun, "-30 minutes", "Klinik Yöneticisi", "Dr. Melis Er için izin eklendi");

            // ---- Memnuniyet anketleri (muayeneden 1 gün sonra) ----
            // (muayene, hekim, genel, hekim, temizlik, bekleme, tavsiye, yorum, yayın izni, kaç gün önce)
            String ank = "INSERT INTO anketler(muayene_id, veteriner_id, puan_genel, puan_hekim, puan_temizlik, puan_bekleme, "
                       + "tavsiye, yorum, yayin_izni, tarih) "
                       + "SELECT id, veteriner_id, ?,?,?,?,?,?,?, datetime(tarih, '+1 day', '+18 hours') FROM muayeneler WHERE id=?";
            ekle(c, ank, 5, 5, 5, 4, 10, "Pamuk çok korkuyordu ama Deniz Hanım öyle sakin yaklaştı ki muayene oyun gibi geçti.", 1, 1);
            ekle(c, ank, 5, 5, 4, 3, 9, "Karamel'in kalçası için çok detaylı bilgi verildi. Biraz bekledik ama değdi.", 1, 2);
            ekle(c, ank, 4, 5, 5, 4, 9, "Kulak damlasının nasıl damlatılacağını tek tek gösterdiler, teşekkürler.", 1, 3);
            ekle(c, ank, 4, 4, 4, 2, 7, "Hekim çok ilgiliydi fakat randevu saatinde yaklaşık 25 dakika bekledik.", 0, 4);
            ekle(c, ank, 5, 5, 5, 5, 10, "Tosbi için UVB lamba önerisi harika oldu, kabuğu düzeldi!", 1, 5);
            ekle(c, ank, 5, 5, 4, 5, 10, "Limon gibi minik bir kuşa bu kadar özen gösterilmesi beni çok mutlu etti.", 1, 11);
            ekle(c, ank, 3, 4, 3, 2, 6, "Tedavi iyiydi ama bekleme salonu kalabalıktı ve uzun sürdü.", 0, 12);
            ekle(c, ank, 5, 4, 5, 4, 9, null, 0, 13);
            ekle(c, ank, 5, 5, 5, 5, 10, "Minnoş'un ilk kontrolüydü, her şey çok güzel anlatıldı.", 1, 14);

            // ---- Hasta kaydı erişim günlüğü (denetim izi) ----
            String eri = "INSERT INTO erisim_kayitlari(zaman, kullanici_id, kullanici, rol, islem, kayit_turu, kayit_id, aciklama) "
                       + "VALUES (datetime('now','localtime',?),?,?,?,?,?,?,?)";
            ekle(c, eri, "-3 hours", 2, "Ece Yılmaz", "SEKRETER", "GORUNTULEME", "SAHIP", 4, "Okan Demir");
            ekle(c, eri, "-2 hours", 2, "Ece Yılmaz", "SEKRETER", "DUZENLEME", "HASTA", 9, "Paşa");
            ekle(c, eri, "-80 minutes", 5, "Dr. Melis Er", "VETERINER", "GORUNTULEME", "HASTA", 6, "Fındık");
            ekle(c, eri, "-75 minutes", 5, "Dr. Melis Er", "VETERINER", "DUZENLEME", "MUAYENE", 7, "Fındık · muayene sonucu");
            ekle(c, eri, "-40 minutes", 3, "Dr. Deniz Aksoy", "VETERINER", "GORUNTULEME", "HASTA", 3, "Duman");
            ekle(c, eri, "-20 minutes", 1, "Klinik Yöneticisi", "ADMIN", "DISA_AKTARMA", "MUAYENE", 0, "muayeneler.csv (16 kayıt)");

            // ---- Aşılar ----
            String asi = "INSERT INTO asilar(hayvan_id, asi_adi, uygulama_tarihi, sonraki_tarih, notlar) VALUES (?,?,?,?,?)";
            ekle(c, asi, 1, "Karma Aşı", b.minusMonths(5).toString(), b.plusMonths(7).toString(), null);
            ekle(c, asi, 1, "Kuduz Aşısı", b.minusMonths(11).minusDays(25).toString(), b.plusDays(5).toString(), "Yıllık tekrar");
            ekle(c, asi, 2, "Kuduz Aşısı", b.minusYears(1).minusDays(10).toString(), b.minusDays(10).toString(), "Gecikti, sahibi aranacak");
            ekle(c, asi, 2, "İç Parazit", b.minusMonths(2).toString(), b.plusMonths(1).toString(), null);
            ekle(c, asi, 3, "Karma Aşı", b.minusMonths(4).toString(), b.plusDays(12).toString(), "2. doz");
            ekle(c, asi, 5, "Karma Aşı", b.minusMonths(6).toString(), b.plusMonths(6).toString(), null);
            ekle(c, asi, 9, "Dış Parazit", b.minusMonths(1).toString(), b.plusDays(2).toString(), null);

            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }
}
