# PatiVet: Veteriner Klinik Otomasyonu

Bu dosya iki bölümden oluşuyor:

1. **Neler lazım?** Projeye başlamadan önce hazır olması gerekenler ve hocanın büyük ihtimalle bakacağı konular.
2. **Yapay zekâya verilecek prompt.** Kopyalayıp ChatGPT, Claude, Gemini gibi bir yapay zekâya yapıştırın.

---

## 1. Bölüm: Bu otomasyon için neler lazım?

### 1.1 Yazılım ve araçlar

| Ne | Neden | Not |
|---|---|---|
| **JDK 17 veya üstü** | Java derleyicisi | Temurin / Oracle JDK |
| **IDE** | Kod yazmak ve çalıştırmak için | IntelliJ IDEA (önerilen), NetBeans, Eclipse |
| **Maven** | Kütüphaneleri otomatik indirmek için | IntelliJ ve NetBeans içinde zaten var |
| **SQLite JDBC sürücüsü** (`org.xerial:sqlite-jdbc`) | Java ile veritabanı arasında köprü | `pom.xml` sayesinde kendiliğinden iner |
| **DB Browser for SQLite** (isteğe bağlı) | Tabloları gözle görmek ve sunumda göstermek için | Ücretsiz |
| *(Alternatif)* MySQL + Workbench | Hoca "MySQL olacak" derse | README'de geçiş adımları var |

### 1.2 Veritabanı (15 tablo + 5 görünüm)

| Tablo | Ne tutar | İlişki |
|---|---|---|
| `kullanicilar` | Personel hesapları (şifre **tuzlu PBKDF2** özeti, rol, **aktif/pasif**, hekim hesabıysa **bağlı hekim**, hatalı deneme sayısı, kilit bitişi, son giriş) | Rol: ADMIN / VETERINER / SEKRETER |
| `sahipler` | Hayvan sahipleri (TC, telefon, e-posta, adres, **KVKK onay zamanı**) | 1 sahip → N hayvan |
| `veterinerler` | Hekimler, uzmanlıkları, **avatar rengi**, muayene ücreti ve **özgeçmiş** (okul, başlama yılı, tanıtım) | 1 hekim → N muayene, N çalışma saati, N izin, N başarı |
| `calisma_saatleri` | Hekimin haftalık planı (gün 1-7, başlangıç, bitiş) | Online randevu buna göre açılır |
| `izinler` | Hekim izin günleri | İzinli günde randevu verilmez |
| `turler` | Kedi, Köpek, Kuş, Tavşan, Hamster, Kaplumbağa | 1 tür → N ırk |
| `irklar` | Van Kedisi, Kangal, Golden ... (açıklama, ömür, boyut, **tüy rengi**) | 1 ırk → N hayvan |
| `hayvanlar` | Hastalar (ad, cinsiyet, doğum, kilo, çip no, kısır mı, **sağlık durumu**, **fotoğraf yolu**) | Sahip ve ırka bağlı |
| `muayeneler` | Randevu ve muayene kaydı (şikayet, teşhis, tedavi, ateş, kilo, ücret, durum, **kaynak: KLINIK/ONLINE**) | Hayvan ve hekime bağlı |
| `asilar` | Aşı kartı (aşı adı, uygulama tarihi, sonraki doz) | Hayvana bağlı |
| `odemeler` | Tahsilatlar (tutar, yöntem: kart/nakit/havale, kanal: online/klinik, durum: ödendi/iade, **sadece kartın son 4 hanesi**, kim aldı) | 1 muayene → N ödeme |
| `hekim_basarilari` | Ödül, sertifika, eğitim, yayın, kongre (yıl, tür, başlık, açıklama) | 1 hekim → N başarı |
| `anketler` | Memnuniyet anketi (4 kategori 1-5 pati, 0-10 tavsiye, yorum, yayın izni, düzenleme zamanı, yönetici gizleme) | 1 muayene → en fazla 1 anket (UNIQUE); sahip 7 gün içinde düzenler |
| `erisim_kayitlari` | Denetim izi: kim, hangi hasta/sahip/muayene kaydını görüntüledi, düzenledi, sildi, dışa aktardı | `kayit_id` bilerek FK değil (silinse de iz kalsın) |
| `islem_gunlugu` | Kim, ne zaman, ne yaptı (yönetici için) | |
| `v_hayvan_detay`, `v_muayene_detay` (+ödenen tutar), `v_asi_detay`, `v_odeme_detay`, `v_anket_detay` | JOIN'li hazır görünümler | VIEW |

Kullanılan SQL konuları: PRIMARY KEY, FOREIGN KEY, UNIQUE, CHECK, DEFAULT, ON DELETE CASCADE, VIEW, INNER/LEFT JOIN, GROUP BY, HAVING, COUNT/SUM/AVG, LIKE, BETWEEN, alt sorgu, TRANSACTION (commit/rollback), ALTER TABLE ile eski veritabanını güncelleme.

### 1.3 İş bölümü (kim neyi görür?)

| Ekran / iş | Yönetici | Sekreter | Veteriner hekim | Hayvan sahibi (şifresiz) |
|---|:-:|:-:|:-:|:-:|
| Ana sayfa | Klinik geneli | Resepsiyon masası | Sıradaki hasta, takipteki hastalar | |
| Hayvan sahipleri, yeni hasta kaydı | ✓ | ✓ | | |
| Hastalarımız (hasta kartı, geçmiş) | ✓ | ✓ | ✓ (takip) | |
| Muayeneler: randevu verme / iptal | ✓ | ✓ | | |
| Muayene, teşhis, tedavi, aşı uygulama | | | ✓ (sadece kendi hastaları) | |
| Aşı takvimi | ✓ | ✓ (arama listesi) | ✓ | |
| Irk rehberi | ✓ | | ✓ | |
| Klinik yönetimi (personel, hekim saatleri, hekim profilleri, izinler, güvenlik, işlem günlüğü) | ✓ | | | |
| Teşhis / tedavi bilgisini görme | ✓ | | ✓ | |
| Memnuniyet sayfası (tüm anketler, yorum gizleme) | ✓ | | kendi puanı | |
| Portal "Memnuniyet Anketi" sekmesi: hekimleri değerlendirme, yorum yazma, 7 gün içinde düzenleme, herkese açık yorumları süzme | | | | ✓ |
| Hekim profillerini görme | | | | ✓ |
| Ödemeler (online + klinik), tahsilat alma | ✓ | ✓ | | |
| Ödeme iadesi | ✓ | | | |
| Genel durum raporları | ✓ | | | |
| Kayıt silme | ✓ | | | |
| Online randevu al / kartla öde / randevularım / iptal | | | | ✓ (TC + telefon) |

### 1.4 Ekranlar

1. **Açılış:** Solda "Hayvan sahibi misiniz? Şifresiz online randevu al", sağda personel girişi
2. **Online randevu portalı (web sitesi görünümü):** 5 adım: bilgiler → patili dost → hekim, gün, boş saat → onay (randevu bileti) → kartla ödeme (ya da "klinikte öderim") → konfetili "Randevunuz alındı". Ayrıca "Randevularım" (iptal) ve "Hekimlerimiz" (haftalık çizelge)
3. **Ana sayfalar:** Yönetici (hekim doluluğu, klinik doluluk göstergesi, son işlemler), Sekreter (bugünün randevuları, online talepler, aranacaklar), Hekim (sıradaki hasta kartı + "Muayeneye başla", takipteki hastalar, haftalık planım)
4. **Hayvan sahipleri, Hastalarımız, Irk rehberi, Aşı takvimi**
5. **Muayeneler:** Hekim seçilince 14 günlük tarih şeridi ve sadece BOŞ saatler; hekim kendi hastalarını görür
6. **Klinik yönetimi:** Personel (hesap aç, pasif yap, şifre sıfırla, rol yetki tablosu), Hekimler ve çalışma saatleri, İzinler, İşlem günlüğü
7. **Ödemeler (sekreter + yönetici):** Tahsilat kartları, ödeme yöntemleri ve son 7 gün grafikleri, tahsilat alma formu, ödemesi bekleyenler, tüm ödemeler tablosu, iade (yönetici)
8. **Hekim profili:** avatar, deneyim, okul, ücret, pati puanı ve kategori çubukları, başarı zaman çizelgesi, yayın izinli yorumlar
9. **Memnuniyet (yönetici):** ortalama puan, NPS, yanıt oranı, 6 grafik ve tüm yorumlar
10. **Güvenlik sekmesi (yönetici):** erişim günlüğü, olağandışı erişim uyarısı, koruma önlemleri listesi, kilitli hesaplar, yedekleme
11. **Raporlar:** 5 kart + 10 grafik (gelir, aylık muayene, yoğun saatler ısı haritası, hekim doluluğu, türler, sağlık durumu, hekim başına muayene, randevu kaynağı, tür bazında gelir, en sık teşhisler)

### 1.5 Hocanın arayacağı Java konuları

Sınıf ve nesne, kapsülleme, kalıtım, soyut sınıf, arayüz, çok biçimlilik (override), aşırı yükleme (overload), enum, record, switch ifadesi, instanceof ile desen eşleme, generics, koleksiyonlar (List, Map), lambda, Stream API (groupingBy), Optional, fonksiyonel arayüzler (Predicate, Supplier, Consumer, Function, Runnable), EnumMap, varargs, iç ve anonim sınıflar, static blok, istisna yönetimi (kendi exception sınıfı, try-with-resources), dosya işlemleri, thread, JDBC (PreparedStatement), tasarım desenleri (Singleton, Factory, Template Method, DAO), Swing GUI (layout'lar, JTable, JList, JComboBox, JDialog, JFileChooser, JColorChooser, özel çizim).

---

## 2. Bölüm: Yapay zekâya verilecek prompt

> Aşağıdaki metnin tamamını kopyalayıp yapıştırın. Yapay zekâ cevabı yarıda keserse **"devam et, kaldığın dosyadan sürdür"** yazın.

```text
Sen deneyimli bir Java masaüstü yazılım geliştiricisi ve öğretmenisin. Üniversite "Nesne Yönelimli
Programlama" dersi için, hocanın istediği TÜM konuları kapsayan, görsel olarak tatlı ve düzenli bir
VETERİNER KLİNİK OTOMASYONU yazmanı istiyorum. Uygulamanın adı "PatiVet".

=== TEKNİK ZORUNLULUKLAR ===
- Dil: Java 17. Arayüz: Java Swing (JavaFX DEĞİL). Veritabanı: SQLite (JDBC, org.xerial:sqlite-jdbc).
- Proje Maven olsun (pom.xml), IntelliJ/NetBeans/Eclipse'te doğrudan açılsın. Ana sınıf: com.vetklinik.Main.
- Harici UI kütüphanesi KULLANMA (FlatLaf vb. yok). Görsellik tamamen Java2D ile çizilecek.
- Kod, sınıf, metot ve değişken adları TÜRKÇE olsun (ör. HayvanDao, sahibinHayvanlari()). Her sınıfın
  başında, hangi OOP konusunu gösterdiğini anlatan kısa bir Türkçe Javadoc yorumu olsun.
- Program ilk açılışta tabloları kendisi oluştursun ve veritabanı boşsa ÖRNEK VERİ eklesin.
- Tüm SQL sorgularında PreparedStatement kullan (SQL Injection'a karşı). Asla string birleştirme yapma.
- Şifreler veritabanında SHA-256 özeti olarak saklansın.

=== PAKET YAPISI (katmanlı mimari) ===
com.vetklinik
 ├─ Main
 ├─ model       → Kisi (abstract), Sahip, Veteriner, Hayvan, Tur, Irk, Muayene, Asi, Kullanici,
 │                record'lar: CalismaSaati, Izin, Slot, IslemKaydi,
 │                Enumlar (Cinsiyet, SaglikDurumu, MuayeneDurum, Rol, RandevuKaynagi, SlotDurumu),
 │                Raporlanabilir, Renkli (arayüzler)
 ├─ db          → Veritabani (Singleton bağlantı + örnek veri), Sema (CREATE TABLE/VIEW metinleri)
 ├─ dao         → Dao<T> (generic arayüz), SatirEsleyici<T> (@FunctionalInterface), TemelDao (soyut taban),
 │                SahipDao, VeterinerDao, TurIrkDao, HayvanDao, MuayeneDao, AsiDao, RaporDao, KullaniciDao,
 │                MusaitlikDao (çalışma saati + izin + dolu randevu → boş saatler), PortalDao, GunlukDao, OdemeDao
 ├─ exception   → GecersizVeriException (kendi checked exception'ımız)
 ├─ util        → Dogrulayici (TC algoritması, telefon, e-posta, tarih, ondalık, çip no), SifreUtil,
 │                CsvAktarici (generic metot), FotoUtil (fotoğraf kopyalama + yuvarlak kırpma), Oturum
 └─ ui
     ├─ tema    → Tema (pastel palet + UIManager ayarları), YuvarlakPanel, YumusakButon, Rozet
     ├─ ikon    → HayvanIkonu (abstract, Template Method), KediIkonu, KopekIkonu, KusIkonu, TavsanIkonu,
     │            HamsterIkonu, KaplumbagaIkonu, PatiIkonu, IkonFabrikasi (Factory + HashMap önbellek), MiniIkon,
     │            HekimAvatari (4 saç modeli, önlük, steteskop), Illustrasyon (manzara, uyuyan kedi, konfeti...)
     ├─ grafik  → GrafikPaneli (abstract, fareyle vurgulama + ipucu), PastaGrafik, CubukGrafik, CizgiGrafik,
     │            IsiHaritasi, DolulukGrafik, HaftalikPlanGrafik, YarimHalkaGrafik
     ├─ bilesen → TarihSeridi, SaatIzgarasi, BosDurum, GenislikTakipPaneli
     └─ GirisEkrani, RandevuPortali, AnaPencere (role göre menü), Sayfa (abstract), PanoPanel (abstract +
        fabrika metodu) → YoneticiPanosu / ResepsiyonPanosu / HekimPanosu, SahipPanel, HayvanPanel,
        IrkRehberiPanel, MuayenePanel, MuayeneDialog, AsiPanel, OdemePanel, KartOdemeFormu, YonetimPanel, RaporPanel,
        Hucreler (özel tablo/liste hücre çizicileri), HayvanResmi, IstatistikKarti, SaatThread

=== VERİTABANI ŞEMASI ===
kullanicilar(id PK, kullanici_adi UNIQUE, sifre_hash, gorunen_ad, rol CHECK IN ('ADMIN','VETERINER','SEKRETER'),
             veteriner_id FK→veterinerler ON DELETE SET NULL, aktif INTEGER DEFAULT 1 CHECK(0/1))
sahipler(id PK, tc_no UNIQUE, ad, soyad, telefon NOT NULL, email, adres, kayit_tarihi DEFAULT date('now'))
veterinerler(id PK, ad, soyad, telefon, uzmanlik, renk '#RRGGBB', muayene_ucreti REAL DEFAULT 500)
odemeler(id PK, muayene_id FK ON DELETE CASCADE, tutar REAL CHECK(tutar>0), yontem CHECK('KART','NAKIT','HAVALE'),
         kanal CHECK('KLINIK','ONLINE'), durum CHECK('ODENDI','IADE'), kart_son4 (sadece 4 hane!), zaman, alan)
calisma_saatleri(id PK, veteriner_id FK ON DELETE CASCADE, gun 1-7, baslangic, bitis, CHECK(baslangic<bitis),
                 UNIQUE(veteriner_id, gun))
izinler(id PK, veteriner_id FK ON DELETE CASCADE, tarih, aciklama, UNIQUE(veteriner_id, tarih))
islem_gunlugu(id PK, zaman, kullanici, islem)
turler(id PK, ad UNIQUE, ikon)            -- ikon: KEDI/KOPEK/KUS/TAVSAN/HAMSTER/KAPLUMBAGA
irklar(id PK, tur_id FK→turler, ad, aciklama, omur, boyut, renk '#RRGGBB', UNIQUE(tur_id, ad))
hayvanlar(id PK, sahip_id FK→sahipler ON DELETE CASCADE, irk_id FK→irklar, ad, cinsiyet CHECK('DISI','ERKEK'),
          dogum_tarihi, kilo REAL CHECK(kilo>=0), renk, cip_no UNIQUE, kisir INTEGER CHECK(0/1),
          saglik DEFAULT 'SAGLIKLI', foto_yolu, notlar)
muayeneler(id PK, hayvan_id FK ON DELETE CASCADE, veteriner_id FK, tarih, saat, sikayet, teshis, tedavi,
           ates REAL, kilo REAL, ucret REAL DEFAULT 0, durum CHECK('BEKLIYOR','TAMAMLANDI','IPTAL'),
           kaynak CHECK('KLINIK','ONLINE') DEFAULT 'KLINIK', olusturma,
           UNIQUE(veteriner_id, tarih, saat))
asilar(id PK, hayvan_id FK ON DELETE CASCADE, asi_adi, uygulama_tarihi, sonraki_tarih, notlar)
VIEW'ler: v_hayvan_detay (hayvan+ırk+tür+sahip), v_muayene_detay (+veteriner, +ödenen), v_asi_detay (+sahip telefonu),
v_odeme_detay (ödeme + hayvan + sahip + hekim)
Tarihler 'YYYY-MM-DD', saatler 'HH:MM' metni olarak saklansın. PRAGMA foreign_keys = ON unutulmasın.
Eski sürümle oluşmuş veritabanı silinmeden açılabilsin: PRAGMA table_info ile eksik sütun varsa ALTER TABLE
ADD COLUMN ile eklensin, VIEW'ler her açılışta DROP + CREATE ile yenilensin.

=== ÖRNEK VERİLER (seed) ===
- Kullanıcılar: admin/admin123 (ADMIN), sekreter/1234 (SEKRETER), her hekimin kendi hesabı:
  veteriner/1234 (Dr. Deniz Aksoy), burak/1234, melis/1234, can/1234 (VETERINER, veteriner_id dolu)
- 4 hekim, farklı çalışma planlarıyla: biri hafta içi tam gün + cumartesi yarım gün, biri Sal/Per sadece
  öğleden sonra (sabah ameliyat), egzotik hayvan uzmanı Sal-Cmt, dahiliyeci hafta içi öğleden sonra.
  Önümüzdeki günlerde 2 izin, bugün ve sonrası için 3 ONLINE randevu, 4 işlem günlüğü kaydı.
- 6 tür ve en az 25 ırk. Her ırkın Türkçe açıklaması, ortalama ömrü, boyutu ve gerçekçi TÜY RENGİ olsun:
  Van Kedisi #FFFFFF, Ankara Kedisi #FFF3DC, Tekir #A3A3A3, British Shorthair #8C9DAD, Scottish Fold #D9B994,
  İran Kedisi #F2E2CC, Sfenks #F2C4B3, Golden Retriever #E8B54D, Kangal #DCC39C, Labrador #F0D49B,
  Alman Kurdu #9A6534, Pomeranian #F3A35C, Pug #E5C9A2, Melez #B78B63, Muhabbet Kuşu #7FD18B,
  Kanarya #FFE066, Sultan Papağanı #D6D6D6, Jako #9AA6B2, Hollanda Lop #C9A27E, Aslan Baş #F3E4D2,
  Rex #7D7D7D, Suriye Hamsterı #E8B872, Rus Cüce Hamsterı #C2C8CF, Kırmızı Yanaklı Su Kaplumbağası #6EA34E,
  Kara Kaplumbağası #B08050
- 4 sahip (algoritmaya uygun GEÇERLİ TC numaralarıyla), farklı türlerden 9 hayvan
  (farklı sağlık durumlarında), son 6 aya yayılmış tamamlanmış muayeneler (ücretli),
  bugün için 3 bekleyen randevu, biri gecikmiş biri yaklaşan olmak üzere 7 aşı kaydı.
  Tarihleri LocalDate.now() üzerinden hesapla ki demo her zaman güncel görünsün.
- Örnek veriler TRANSACTION içinde eklensin (hata olursa rollback).

=== GÖRSEL TASARIM (çok önemli: "tatlı" ve pastel olacak) ===
- Palet: arka plan krem #FFF8F1, kartlar beyaz, yan menü şeftali #FFEFE3, ana renk nane #7FCDBB /
  koyu nane #3E9E8A, şeftali #FFB39E, lavanta #B9A7E8, limon #FFD97D, pembe #F6A6C1, gök mavisi #9CC9F0,
  metin sıcak kahve #4A3F35, soluk metin #9A8C80, kırmızı #E05A5A, yeşil #5CB85C, turuncu #F0A04B.
- Yazı tipi: sistemde varsa "Segoe UI", yoksa sırayla Nunito/Ubuntu/Arial (GraphicsEnvironment ile kontrol).
- Köşeleri yuvarlak, hafif gölgeli kart paneller (YuvarlakPanel). Yuvarlak, üzerine gelince koyulaşan
  butonlar (YumusakButon). Durumlar için hap şeklinde renkli rozetler (Rozet).
- HAYVAN İKONLARI: Java2D ile çizilmiş, kawaii tarzı sevimli yüzler. Her tür ayrı sınıf, HayvanIkonu soyut
  sınıfından türesin. ciz(Graphics2D, x, y, boyut, govdeRengi) final şablon metodu ölçekleme ve kenar
  yumuşatmayı yapsın; alt sınıflar 100x100 sanal tuvalde cizim() metodunu yazsın. Ortak yardımcılar:
  parlak noktalı göz, pembe yanaklar, "w" gülümseme, kahverengi kontur (#5A4636).
  * Kedi: üçgen kulaklar (içi pembe), alında tekir çizgileri, bıyıklar
  * Köpek: sarkık koyu tonlu kulaklar, açık renk ağız çevresi, parlak siyah burun, pembe dil
  * Kuş: tombul yuvarlak gövde, tepelik, kanatlar, turuncu gaga ve ayaklar
  * Tavşan: uzun kulaklar, ön dişler
  * Hamster: yuvarlak kulaklar, açık renk tombul yanaklar, minik patiler
  * Kaplumbağa: desenli kubbe kabuk (ırk rengi), açık yeşil kafa ve bacaklar
  * Pati izi: logo için
  Hayvan, IRKININ TÜY RENGİNDE çizilsin (Van kedisi beyaz, Golden sarı, Alman kurdu kahve...).
  İkon, türe özel pastel bir dairenin içinde dursun. IkonFabrikasi üretilen resimleri HashMap'te önbelleğe alsın.
- FOTOĞRAF: Hasta kartında "Fotoğraf seç" (JFileChooser, jpg/png) olsun. Seçilen dosya "fotograflar/"
  klasörüne kopyalansın, yolu veritabanına yazılsın, yuvarlak kırpılarak gösterilsin. Fotoğraf yoksa
  ırk renginde çizim görünsün. Irk rehberinde "resimler/irklar/<ırk-adı-slug>.jpg" (ör. van-kedisi.jpg)
  dosyası varsa gerçek fotoğraf, yoksa çizim gösterilsin.
- HEKİM AVATARLARI: Her hekim için Java2D ile çizilmiş sevimli avatar: ten rengi yüz, parlak gözler,
  pembe yanaklar, 4 farklı saç modeli (topuz, kısa, uzun + toka, kıvırcık; id'ye göre), beyaz önlük,
  hekimin renginde forma, gri steteskop, cepte minik pati rozeti. Hekimin pastel renginde daire içinde.
- İLLÜSTRASYONLAR: Online portal üstünde manzara: gökyüzü degrade, gülen güneş, bulutlar, iki kat tepe,
  pati tabelalı klinik binası, tepenin arkasından bakan köpek/kedi/tavşan (patileri tepeye dayalı),
  çiçekler, uçuşan kalpler. Boş listelerde minderinde kıvrılmış UYUYAN KEDİ + "z z Z". Başarı ekranında
  konfeti + büyük onay işareti.
- Grafikler Java2D ile çizilsin (harici kütüphane yok). GrafikPaneli soyut sınıf (Template Method):
  başlıkta minik pati, veri yoksa uyuyan kedi + "Henüz veri yok". FAREYLE ÜZERİNE GELİNCE parça
  vurgulansın ve ipucu (tooltip) görünsün. Grafik türleri:
  * Çubuk: üstü yuvarlak, renk geçişli, kesikli yardımcı çizgiler, eksen değerleri, en yüksek çubukta pati,
    üzerine gelince değer balonu
  * Halka (donut): dilimler arası boşluk, üzerine gelince dilim dışarı kayar ve ortada yüzde yazar,
    açıklamada tür adıysa hayvan ikonu + ince yüzde çubuğu
  * Çizgi: Catmull-Rom yumuşak eğri, degrade dolgu
  * Isı haritası: Pzt-Cmt × 09-18 saat, krem→mercan renk skalası, en yoğun hücrede pati
  * Hekim doluluğu: avatar + kapsül çubuk + "3 / 14", izinliyse "İzinde z z Z"
  * Haftalık çalışma çizelgesi: gün sütunları, saat ekseni, her hekim kendi renginde kapsül, öğle arası
    şeridi, bugünün sütunu vurgulu, izinli gün kesikli kapsül
  * Yarım halka gösterge: klinik doluluk yüzdesi, ucunda pati
- Emoji KULLANMA (Windows'ta kutucuk olarak görünür). Bunun yerine çizilmiş ikonlar kullan.

=== İŞ BÖLÜMÜ (ROLLER) ===
Yetkiler Rol enum'unda metot olarak tanımlansın (yonetimGorebilir, raporGorebilir, silebilir,
sahipYonetebilir, randevuVerebilir, muayeneEdebilir, asiUygulayabilir, irkRehberiGorebilir) ve menü
bunlara Predicate<Rol> (metot referansı) ile baksın:
- YÖNETİCİ: her sayfa + Ödemeler + Klinik Yönetimi + Raporlar; silme ve ödeme iadesi sadece onda.
- SEKRETER: Ana Sayfa, Hayvan Sahipleri, Hastalarımız, Muayeneler (randevu ver/iptal), Aşı Takvimi, Ödemeler.
  Muayene sonucu giremez, aşı uygulayamaz, raporları ve yönetimi görmez.
- VETERİNER HEKİM: Ana Sayfa, Hastalarımız, Muayeneler (sadece KENDİ hastaları), Aşı Takvimi, Irk Rehberi.
  Muayene sonucu ve aşı sadece hekim girer; randevu vermez, sahip ekranını görmez.
- HAYVAN SAHİBİ: şifresiz online portal.
Her önemli işlem (giriş, randevu, iptal, muayene, aşı, personel, izin) islem_gunlugu tablosuna yazılsın.

=== EKRANLAR VE ÖZELLİKLER ===
1) AÇILIŞ (980x580): Solda manzara çizimi + "Hayvan sahibi misiniz? Üyelik ve şifre yok..." +
   pembe "Şifresiz Online Randevu Al →" butonu. Sağda "PERSONEL GİRİŞİ" kartı (kullanıcı adı, şifre,
   giriş bilgileri EKRANDA YAZMASIN). 5 hatalı denemede hesap 5 dk kilitlensin (sayaç veritabanında);
   olmayan kullanıcı ile yanlış şifre aynı mesajı versin; pasif hesaba "yöneticinize başvurun" desin.
2) ONLINE RANDEVU PORTALI (1200x820, web sitesi gibi): Üstte beyaz menü çubuğu (logo, "Online Randevu"
   rozeti, Randevu Al / Randevularım / Hekimlerimiz bağlantıları, sağda "Personel Girişi"). Altında
   manzara ve slogan. Randevu Al 4 adımlı sihirbaz; üstte pati izleriyle bağlı adım göstergesi:
   a) Bilgileriniz: TC + telefon. Kayıtlıysa ve İKİSİ BİRLİKTE eşleşirse "Tekrar hoş geldiniz, Ayşe!";
      TC kayıtlı ama telefon farklıysa reddet (başkası adına randevu alınamasın); yeni ise ad, soyad,
      e-posta alanları açılsın.
   b) Patili dostunuz: sahibin hayvanları büyük seçilebilir kartlar (fotoğraf/ikon, ad, ırk, yaş) +
      kesikli çerçeveli "Yeni dost ekle" kartı (ad, tür, türe göre ırk, cinsiyet, doğum tarihi).
   c) Hekim ve saat: solda hekim kartları (avatar, uzmanlık, "7 günde N boş saat"; egzotik hayvanlarda
      egzotik uzmanı "önerilen" ve en üstte). Sağda 14 günlük TARİH ŞERİDİ (2 satır × 7; boş saat sayısı
      noktalarla, çalışılmayan gün "kapalı") ve SAAT IZGARASI (Sabah / Öğleden sonra; boş = nane hap,
      dolu = üstü çizili, geçmiş = soluk). Hekim izinliyse uyuyan kedi + "Dr. Deniz bu tarihte izinli" +
      "İlk müsait güne git →". Şikayet alanı.
   d) Onay: RANDEVU BİLETİ çizimi (solda nane renkli koçanda hayvan, delikli kesik çizgi, sağda büyük gün
      numarası, ay, gün adı, saat rozeti, hekim avatarı, not).
   Onaylayınca TEK TRANSACTION: yeni sahip (gerekirse) + yeni hayvan (gerekirse) + ONLINE randevu (ücreti =
   hekimin muayene ücreti); bu arada saat dolmuşsa hiçbiri kaydedilmesin (rollback).
   e) Ödeme: "Ödenecek tutar 600 TL" + solda yazdıkça güncellenen pastel "PatiKart" çizimi (çip, temassız
      simgesi, maskeli numara, isim, SKT; CVV alanına geçince kartın arkası), sağda form (isim, kart no,
      AA/YY, CVV). DEMO ödeme: kart no Luhn ile, SKT ve CVV biçimce kontrol edilsin; kart numarası ve CVV
      ASLA kaydedilmesin, sadece son 4 hane. "Klinikte öderim" seçeneği de olsun.
   Sonra konfetili "Randevunuz alındı! #23" + "Ödeme alındı: 600 TL · •••• 4242" hapı.
   Randevularım'da ödeme rozeti (Ödendi / Ödenmedi / Kısmi) ve "600 TL öde" butonu (aynı kart formu
   pencerede açılır). Ödenmiş randevu iptal edilirse ödeme otomatik İADE olsun (transaction).
   Randevularım: TC + telefon → yaklaşan randevular (pembe tarih kutusu, hayvan, hekim) + "İptal et"
   (sadece kendi hayvanının bekleyen randevusu) + "Değerlendirmenizi bekleyen muayeneler" (son 90 günde
   tamamlanmış, anketi olmayan) ve "Değerlendir" butonu → ANKET penceresi: 4 kategori × 5 pati (genel,
   hekimin ilgisi, temizlik, bekleme), 0-10 tavsiye düğmeleri (kırmızıdan yeşile), 500 karakter yorum,
   "profilde kısaltılmış adımla yayınlanabilir" kutusu. Anket sadece kendi hayvanının TAMAMLANMIŞ muayenesi
   için ve bir kez kaydedilsin. Bilgileriniz adımında KVKK aydınlatma metni onay kutusu zorunlu.
   Hekimlerimiz: avatarlı kartlar (uzmanlık, günler, pati puanı, deneyim, başarı sayısı, "Profili gör") +
   haftalık çizelge. Profil penceresi: özgeçmiş, başarılar zaman çizelgesi (yıl balonu, türüne göre renkli
   rozet: madalya, sertifika, kep, kitap, mikrofon), puan ve yayın izinli yorumlar ("Ayşe K." gibi).
3) ANA PENCERE (1340x840): Solda yan menü (role göre sayfalar), altta kullanıcı kartı (hekimse kendi
   avatarı, değilse rol renginde pati + rol rozeti), Thread ile her saniye güncellenen tarih-saat,
   "Oturumu kapat". Sağda CardLayout. PanoPanel.olustur(kullanici) FABRİKA metodu role göre panoyu versin.
4) YÖNETİCİ PANOSU: 4 kart (kayıtlı hasta, bugünkü randevu, bu ayın cirosu, online bekleyen),
   hekimlerin bugünkü doluluğu, klinik doluluk yarım halkası, son işlemler (işlem günlüğü), türler halkası.
5) RESEPSİYON PANOSU (sekreter): bugünün randevuları (sahip telefonuyla, Online rozeti), online randevu
   talepleri, aşı hatırlatması için aranacaklar listesi.
6) HEKİM PANOSU: "SIRADAKİ HASTA" büyük kartı (hayvan resmi, ırk·yaş·kilo, şikayet, sahibi,
   "Muayeneye başla" → muayene penceresi), bugünkü hastalarım, takipteki hastalarım (sağlıklı olmayan ve
   bu hekimin baktığı), bu haftaki çalışma saatlerim. Sırada kimse yoksa uyuyan kedi.
7) HAYVAN SAHİPLERİ: Sol form + Yeni/Sil/Kaydet, sağ tablo (alt sorgu ile hayvan sayısı), canlı arama,
   CSV, seçili sahibin hayvanları şeridi.
8) HASTALARIMIZ: Arama + tür filtresi + kart görünümlü liste, profil kartı (fotoğraf seç), türe göre
   süzülen ırk, sağlık durumu; sekmeler: muayene geçmişi, aşı kartı, kilo takibi grafiği.
9) IRK REHBERİ: 4 sütunlu kart ızgarası (Scrollable), detay penceresi, ADMIN için "+ Irk ekle".
10) MUAYENELER: Sekreter/yönetici için solda "Yeni randevu": hasta, hekim (avatarlı), tarih şeridi ve
    saat ızgarası (SADECE hekimin boş saatleri seçilebilir; kaydetmeden önce saat hâlâ boş mu tekrar
    kontrol). Sağ tablo: hasta ikonlu, Kaynak (Klinik/Online) ve Durum rozetleri; filtre (Bugün, Bekleyenler,
    Online gelenler, Tamamlananlar, İptaller, Tümü). Hekim girişinde başlık "Muayenelerim", sadece kendi
    hastaları, "Muayene et / sonuç gir".
11) MUAYENE PENCERESİ: ateş, kilo, teşhis, tedavi, sağlık durumu, ücret, kontrol randevusu. TEK
    TRANSACTION: muayene TAMAMLANDI, hayvanın kilosu/sağlık durumu güncellenir, kontrol randevusu istenen
    günden itibaren hekimin ÇALIŞTIĞI ilk boş saate açılır.
12) AŞI TAKVİMİ: hekimde aşı kayıt formu; sekreterde sadece trafik ışığı renkli arama listesi + CSV.
12b) ÖDEMELER (sekreter + yönetici): 4 kart (bugünkü tahsilat, bu ay, bu ay online, bekleyen alacak),
    ödeme yöntemleri halkası, son 7 gün tahsilat çubukları, "Tahsilat al" formu (ödemesi bekleyen
    muayene, tutar kalan borcu aşamaz, nakit/kart/havale, kart son 4 isteğe bağlı), "Ödemesi bekleyenler"
    listesi (muayenesi yapılmış borçlar kırmızı, gelecek randevular turuncu, telefonla), tüm ödemeler
    tablosu (kanal ve yöntem rozetli, kim tahsil etti), filtre, CSV, "İade et" (sadece yönetici).
    Muayeneler tablosunda da "Ödeme" rozeti sütunu olsun (hekim görmez).
13) KLİNİK YÖNETİMİ (sadece yönetici), hap şeklinde 6 sekme:
    a) Personel: avatarlı liste (rol + Aktif/Pasif rozeti, "(siz)"), form (ad, kullanıcı adı, rol, bağlı
       hekim, şifre), Yeni / Kaydet / Pasif-Aktif yap / Şifreyi sıfırla. Kendini pasif yapamaz, son aktif
       yönetici kilitlenemez. Altta İŞ BÖLÜMÜ yetki matrisi (satırlar yetki, sütunlar rol; nane tik / çizgi).
    b) Hekimler ve çalışma saatleri: avatarlı hekim listesi, bilgi formu + avatar rengi seçici (pastel
       daireler), 7 günlük plan (gün kutusu + başlangıç/bitiş), tüm hekimlerin haftalık çizelge grafiği.
       Plan kaydı TRANSACTION (eski plan silinir, yenisi eklenir).
    c) İzinler: hekim, tarih (+ Yarın / +1 hafta / +1 ay), açıklama; o gün bekleyen randevu varsa uyarı.
       Tablo: tarih, gün, hekim (avatar), açıklama, "N randevu (aranmalı)".
    d) Hekim profilleri: okul, başlama yılı, tanıtım yazısı; başarı ekle/sil; zaman çizelgesi önizlemesi.
    e) Güvenlik: kartlar (bugünkü kayıt erişimi, 24 saatte hatalı giriş, kilitli hesap, son yedek),
       koruma önlemleri listesi (yeşil tik / turuncu uyarı), "bugün kim kaç kayıt açtı" grafiği,
       olağandışı erişim uyarısı (1 saatte 15'ten fazla farklı kayıt), erişim günlüğü tablosu (filtre),
       "Kilitli hesapları aç", "Veritabanını yedekle" (VACUUM INTO ile yedekler/ klasörüne).
    f) İşlem günlüğü: aranabilir liste.
15) GÜVENLİK KURALLARI: şifreler PBKDF2-HMAC-SHA256 + rastgele tuz (eski SHA-256 kaydı girişte
    yükseltilsin); 5 dk hareketsizlikte ekran kilidi (AWTEventListener + javax.swing.Timer; içerik
    setContentPane ile gizlensin; 3 yanlış şifrede oturum kapansın); sekreter teşhis/tedavi/ateşi göremesin
    ("Gizli" + kilit simgesi, CSV'de "gizli"); hasta/sahip/muayene kaydının her görüntüleme, düzenleme,
    silme ve dışa aktarması erisim_kayitlari tablosuna yazılsın; listelerde TC maskeli (451******22).
16) MEMNUNİYET (sadece yönetici): kartlar (ortalama puan, değerlendirme sayısı, NPS, yanıt oranı) +
    kategori ortalamaları, hekimlere göre puan, aylık eğilim, tavsiye grupları halkası, puan dağılımı,
    tavsiye edenler yarım halkası + tüm yorumlar ("Profilde yayında" / "Sadece yönetici" rozeti).
    Hekim panosunda kendi pati puanı ve "Profilim ve yorumlar" butonu.
14) RAPORLAR (sadece yönetici): 5 kart (ciro, bu ay muayene, ortalama ücret, online bekleyen, iptal oranı)
    + kaydırılabilir 2 sütunlu 10 grafik: son 6 ayın geliri, aylık tamamlanan muayene, yoğun saatler ısı
    haritası, hekim doluluğu, türler, sağlık durumu, hekim başına muayene, randevu kaynağı (klinik/online),
    tür bazında gelir, en sık teşhisler.

=== DOĞRULAMA KURALLARI (GecersizVeriException fırlatılsın, kullanıcıya anlaşılır mesaj) ===
- TC Kimlik No: boşluk/tire/nokta temizlensin; 11 hane, sadece rakam, 0 ile başlamaz (her hata için ayrı,
  anlaşılır mesaj). 10. ve 11. hane algoritma kontrolü ayrı bir metotta dursun ve bir ayarla açılıp
  kapatılabilsin (demo için varsayılan kapalı; aksi halde rastgele denenen numaralar "geçersiz" olur).
- Kart: 16 hane + Luhn, son kullanma AA/YY ve geçmemiş, CVV 3 hane.
- Telefon: 05XXXXXXXXX (boşluk, parantez, tire temizlensin).
- E-posta: isteğe bağlı, girilirse biçim kontrolü. Mikroçip: isteğe bağlı, girilirse 15 hane.
- Kilo: 0,005-150 arası, virgül veya nokta kabul edilsin. Doğum tarihi gelecekte olamaz.
- Sonraki aşı tarihi uygulama tarihinden sonra olmalı.
- SQL hataları (UNIQUE tc_no / cip_no, FOREIGN KEY) Türkçe ve anlaşılır mesaja çevrilsin.

=== KAPSANMASI ZORUNLU JAVA KONULARI (her biri kodda gerçekten kullanılsın) ===
sınıf/nesne, record (kompakt kurucu ile doğrulama), switch ifadesi (->), instanceof desen eşleme,
kurucu ve kurucu aşırı yükleme, kapsülleme, kalıtım (extends/super), soyut sınıf, arayüz
(default ve static metot), enum'un arayüz uygulaması, çok biçimlilik (override + instanceof), metot aşırı
yükleme, generics (Dao<T>, <T extends Raporlanabilir>), koleksiyonlar (ArrayList, HashMap,
LinkedHashMap), Comparable + Collections.sort/reverse, lambda, metot referansı (this::esle), Stream API,
Optional, @FunctionalInterface, java.util.function (Function, Predicate, Supplier, Consumer) + Runnable,
EnumMap, Collectors.groupingBy, Map.computeIfAbsent, varargs, iç sınıf, statik iç sınıf, anonim
sınıf, static blok, final şablon metodu, kendi checked exception'ı, try-with-resources, dosya
kopyalama/yazma (NIO Files), Thread (daemon, volatile, interrupt, SwingUtilities.invokeLater),
Singleton, Factory (IkonFabrikasi + PanoPanel.olustur), Template Method, DAO deseni, JDBC transaction,
ALTER TABLE ile şema geçişi, PBKDF2 (javax.crypto), AWTEventListener + javax.swing.Timer,
SQL: NOT EXISTS, COUNT(DISTINCT), HAVING, VACUUM INTO.

=== TESLİM BİÇİMİ ===
1. Önce klasör/dosya ağacını göster.
2. Sonra pom.xml'i ver.
3. Ardından HER DOSYAYI EKSİKSİZ ver (yer tutucu, "..." veya "burayı sen doldur" OLMASIN). Dosyaları
   paket sırasıyla ver: model → exception → util → db → dao → ui.tema → ui.ikon → ui.grafik → ui → Main.
4. En sonda: README (çalıştırma adımları, demo hesaplar), "hangi konu hangi dosyada" tablosu ve
   sunumda gösterilebilecek 6 örnek SQL sorgusu.
Cevap uzun olacak; mesaj sınırına gelirsen dur, ben "devam et" yazınca kaldığın dosyadan sürdür.
```

---

### Prompt kullanım ipuçları

- **Parça parça istemek daha sağlam olur.** Önce promptu verin, ilk cevapta sadece dosya ağacını ve `pom.xml`'i isteyin. Sonra her seferinde *"şimdi model paketini ver"*, *"şimdi dao paketini ver"* diye ilerleyin.
- **Hata alırsanız** hata mesajını olduğu gibi yapıştırıp *"bu hatayı düzelt, sadece değişen dosyayı ver"* deyin.
- **Görüntü beğenilmezse** ekran görüntüsünü yükleyip *"kartlar arasındaki boşluk fazla, ikonlar küçük"* gibi somut tarif verin.
- **Gerçek ırk fotoğrafları için** telifsiz kaynaklardan (Pexels, Unsplash, Wikimedia Commons) fotoğraf indirip `resimler/irklar/` klasörüne `van-kedisi.jpg`, `golden-retriever.jpg` gibi adlarla koyun. Program onları otomatik gösterir.
