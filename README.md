# PatiVet: Veteriner Klinik Otomasyonu

Java Swing, JDBC ve SQLite ile yazılmış, pastel temalı, sevimli hayvan ve hekim çizimli bir masaüstü uygulaması.

- **Rollere göre iş bölümü:** Yönetici, sekreter ve veteriner hekim yalnızca kendi işiyle ilgili ekranları görür.
- **Şifresiz online randevu portalı:** Hayvan sahipleri web sitesi görünümündeki portalda TC Kimlik No ve telefonla tanınır. Hekimin çalışma saatlerine, izinlerine ve dolu saatlerine göre sadece **boş saatler** gösterilir.
- **Ödeme:** Hayvan sahibi randevuyu aldıktan hemen sonra (ya da "Randevularım"dan) kartla öder (demo ödeme, kart numarası saklanmaz). Sekreter ve yönetici **Ödemeler** sayfasında online ve klinikte alınan tüm ödemeleri görür, resepsiyonda tahsilat alır; iadeyi sadece yönetici yapar.
- **Klinik yönetimi:** Personel hesapları, hekimlerin haftalık çalışma saatleri, izinler ve işlem günlüğü.
- **Detaylı, sevimli grafikler:** Isı haritası, hekim doluluğu, haftalık çalışma çizelgesi, halka ve çubuk grafikler. Grafiklerin üzerine gelince ayrıntı görünür.

![Online randevu](docs/ekranlar/04-portal-hekim-saat.png)

## Çalıştırma

### IntelliJ IDEA (önerilen)
1. `File → Open` ile `PatiVet` klasörünü seçin. Proje `pom.xml` sayesinde Maven projesi olarak açılır.
2. Sağ alttaki **Load Maven project** bildirimine tıklayın. SQLite sürücüsü otomatik iner.
3. `src/main/java/com/vetklinik/Main.java` dosyasını açıp yeşil ▶ ile çalıştırın.

### NetBeans
`File → Open Project` ile klasörü seçin. Sağ tık → **Build with Dependencies**, ardından **Run**.

### Eclipse
`File → Import → Maven → Existing Maven Projects` ile klasörü seçin. `Main.java` → **Run As → Java Application**.

### Maven kullanmadan
`sqlite-jdbc-3.46.x.jar` dosyasını https://github.com/xerial/sqlite-jdbc/releases adresinden indirip IDE'de projeye kütüphane olarak ekleyin.

### Çift tıklanabilir tek jar
```
mvn package
java -jar target/PatiVet-1.0-jar-with-dependencies.jar
```

İlk açılışta proje klasöründe `pativet.db` oluşur, tablolar ve örnek veriler (4 hekim ve çalışma saatleri, 9 hasta, 25 ırk, muayeneler, online randevular, izinler, aşılar) eklenir. Veritabanını sıfırlamak için `pativet.db` dosyasını silin.

> **Önceki sürümü çalıştırdıysanız:** Eski `pativet.db` silinmeden açılır. Program eksik sütunları `ALTER TABLE` ile ekler ve hekimlere varsayılan çalışma saati verir. Yeni örnek hekimleri ve hesapları (burak, melis, can) görmek için programı kapatıp `pativet.db` dosyasını silin.

## Kimler ne yapar? (iş bölümü)

Açılış ekranının solunda **"Şifresiz Online Randevu Al"** (hayvan sahipleri), sağında **personel girişi** var.

| Kullanıcı | Şifre | Rol | Gördüğü sayfalar ve yaptığı işler |
|---|---|---|---|
| admin | admin123 | Yönetici | Her sayfa + **Ödemeler** (iade dahil) + **Klinik Yönetimi** (personel, hekim çalışma saatleri, **hekim profilleri**, izinler, **güvenlik**, işlem günlüğü) + **Raporlar** + **Memnuniyet**. Kayıt silme sadece yönetici. |
| sekreter | 1234 | Sekreter | Ana Sayfa (resepsiyon), Hayvan Sahipleri, Hastalarımız, Muayeneler (hekimin boş saatlerinden randevu verir, iptal eder), Aşı Takvimi (arama listesi), **Ödemeler** (online ödemeleri görür, tahsilat alır). Muayene sonucu giremez, raporları görmez, **teşhis ve tedaviyi göremez** (hasta mahremiyeti). |
| veteriner | 1234 | Veteriner hekim (Dr. Deniz Aksoy) | Ana Sayfa (sıradaki hasta, takipteki hastalar, **memnuniyet puanı ve profili**), Hastalarımız, Muayeneler (**sadece kendi hastaları**, sonuç girer), Aşı Takvimi (aşı uygular), Irk Rehberi |
| burak / melis / can | 1234 | Diğer hekimler | Veteriner ile aynı, kendi hastalarıyla |
| *(şifre yok)* | | Hayvan sahibi | Online portal: randevu alma (KVKK onayıyla), kartla ödeme, randevularım (öde / iptal / **değerlendir**), hekimlerimiz (**profil, başarılar, yorumlar**) |

Giriş bilgileri güvenlik gereği **giriş ekranında yazmaz**; bu tablo sadece geliştirici/sunum içindir. Yetkiler `Enumlar.Rol` içinde metot olarak tek yerde tanımlı. Klinik Yönetimi → Personel sekmesindeki yetki tablosu da buradan çizilir.

### Online randevu nasıl çalışır?
1. **Bilgileriniz:** TC + telefon. Kayıtlı sahip için ikisi **birlikte** eşleşmeli (başkası adınıza randevu alamaz). Yeni sahipten ad ve soyad istenir.
2. **Patili dostunuz:** Kayıtlı hayvanlardan biri seçilir ya da "Yeni dost ekle" ile tür ve ırk girilir.
3. **Hekim ve saat:** 14 günlük tarih şeridinde her günün boş saat yoğunluğu noktalarla gösterilir. Saat ızgarasında sadece boş saatler seçilebilir. Dolu saatlerin üstü çizilidir, hekim izinliyse uyuyan kedi çıkar.
4. **Onay:** Randevu bileti gösterilir. Onaylanınca yeni sahip, yeni hayvan ve randevu **tek transaction** ile kaydedilir. O sırada saat dolduysa hiçbir şey kaydedilmez.
5. **Ödeme:** Hekimin muayene ücreti gösterilir. Kartla hemen ödenebilir ya da "Klinikte öderim" seçilir. Yazdıkça güncellenen sevimli bir kart çizimi var.
   - **Demo ödemedir:** gerçek para çekilmez. Kart numarası Luhn algoritmasıyla, son kullanma tarihi ve CVV biçimce kontrol edilir; **kart numarası ve CVV kaydedilmez**, sadece son 4 hane saklanır.
   - Deneme kartı: `4242 4242 4242 4242`, `12/29`, `123` (ya da "Deneme kartını doldur" düğmesi). Alanlar yazarken kendiliğinden biçimlenir: kart no 4'lü gruplar, son kullanma `12/29` (eğik çizgi otomatik), CVV en çok 3 rakam.
   - Ödenmiş bir randevu iptal edilirse ödeme otomatik **iade** olarak işaretlenir (transaction).

### Ödemeler sayfası (sekreter + yönetici)
- Bugünkü / bu ayki tahsilat, bu ayki online ödemeler ve bekleyen alacak kartları
- Ödeme yöntemleri halka grafiği, son 7 günün tahsilatı
- **Tahsilat al:** ödemesi bekleyen muayeneyi seç, tutar (kalan borcu aşamaz), nakit / kart / havale
- **Ödemesi bekleyenler:** muayenesi yapılıp ödenmeyenler kırmızı, gelecek randevular turuncu, sahibin telefonuyla
- Tüm ödemeler tablosu (Online / Klinik, kim tahsil etti), CSV; **İade et** sadece yönetici
- Her hekimin muayene ücreti Klinik Yönetimi → Hekimler'den ayarlanır; randevu açılınca bu ücret yazılır, hekim muayene sonunda tedaviyle birlikte günceller.

### TC Kimlik No kontrolü
Boşluk, tire ve nokta otomatik temizlenir; 11 hane, sadece rakam ve 0 ile başlamama her zaman kontrol edilir. Resmi algoritma kontrolü (son iki kontrol hanesi) demo sırasında rastgele numaralar kabul edilsin diye **kapalıdır**. Açmak için `util/Dogrulayici.java` içinde `tcAlgoritmaKontrolu = true` yapın. Örnek verilerdeki TC'ler algoritmaya uygundur.

### Hekim özgeçmişi ve başarıları
- Her hekimin **mezun olduğu okul, mesleğe başlama yılı** (deneyim yılı buradan hesaplanır) ve **tanıtım yazısı** var.
- **Başarılar:** ödül, sertifika, eğitim, yayın, kongre/konuşma (`hekim_basarilari` tablosu, bir hekim → çok başarı).
- Yönetici: Klinik Yönetimi → **Hekim Profilleri** sekmesinden düzenler, sağda zaman çizelgesi canlı önizlenir.
- **Profil penceresi** (`HekimProfilDialog`): avatar, deneyim, ücret, pati puanı ve kategori çubukları, başarıların renkli rozetli zaman çizelgesi ve sahiplerin yorumları. Portalda "Hekimlerimiz → Profili gör", hekim panosunda "Profilim ve yorumlar" ile açılır.

### Hasta kayıtlarının güvenliği
| Önlem | Nasıl? | Nerede? |
|---|---|---|
| Tuzlu, yavaş şifre özeti | PBKDF2-HMAC-SHA256, 65.536 tur, her şifreye rastgele 16 bayt tuz. Eski SHA-256 kayıtları ilk girişte otomatik yükseltilir | `util/SifreUtil`, `KullaniciDao.girisYap` |
| Kaba kuvvet koruması | 5 hatalı şifrede hesap 5 dk kilitlenir; yönetici şifre sıfırlayınca ya da Güvenlik sekmesinden kilit kalkar. Olmayan kullanıcıyla yanlış şifre aynı mesajı verir | `KullaniciDao`, `GirisEkrani` |
| Ekran kilidi | 5 dk fare/klavye hareketi yoksa ekran içeriği tamamen gizlenir, şifre sorulur (3 yanlışta oturum kapanır). Sol alttaki kilit simgesiyle elle de kilitlenir | `ui/OturumKilidi` |
| Hasta mahremiyeti | Sekreter teşhis, tedavi ve ateşi göremez (kilit simgeli "Gizli"); tamamlanmış muayeneyi açamaz; CSV'de bu sütunlar "gizli" yazılır | `Rol.tibbiKayitGorebilir()`, `HayvanPanel`, `MuayenePanel` |
| Denetim izi (erişim günlüğü) | Hasta kartı, sahip ve muayene kaydını her **görüntüleme, düzenleme, silme, dışa aktarma** `erisim_kayitlari` tablosuna yazılır. Kayıt silinse de günlük kalır (bilerek FK yok) | `dao/ErisimDao` |
| Olağandışı erişim uyarısı | 1 saatte 15'ten fazla farklı kayıt açan kullanıcı Güvenlik sekmesinde kırmızı uyarıyla gösterilir | `ErisimDao.olagandisiErisimler` |
| Maskeleme | Listelerde TC `451******22`; yorumlarda sahip adı `Ayşe K.`; yönetici dışındakilerin CSV'sinde TC maskeli | `Dogrulayici.tcMaskele / isimMaskele` |
| KVKK onayı | Portalda aydınlatma metni onaylanmadan devam edilemez; klinikte yeni sahip kaydında KVKK kutusu zorunlu; onay zamanı `sahipler.kvkk_onay` | `RandevuPortali`, `SahipPanel` |
| Yedekleme | Güvenlik sekmesi → "Veritabanını yedekle": `VACUUM INTO` ile tutarlı kopya `yedekler/` klasörüne | `Veritabani.yedekAl` |
| Ödeme ve SQL | Kart numarası/CVV saklanmaz; tüm sorgular PreparedStatement | `PortalDao`, `TemelDao` |

Yönetici, hasta kartında **"Kimler baktı?"** sekmesinden o hastanın kaydına kimin ne zaman eriştiğini görür.

### Memnuniyet anketi
- Muayene **tamamlandıktan sonra 90 gün** içinde, hayvan sahibi portaldaki **Randevularım** sayfasında "Değerlendirmenizi bekleyen muayeneler" altında **Değerlendir** düğmesini görür.
- Anket: 4 kategori × 5 **pati** (genel, hekimin ilgisi, temizlik, bekleme süresi), 0-10 **tavsiye** puanı (Net Tavsiye Skoru), en fazla 500 karakter yorum ve "profilde yayınlanabilir" izni.
- Kurallar: sadece **kendi hayvanının, tamamlanmış** muayenesi; her muayene için **bir kez** (`anketler.muayene_id UNIQUE`); puan aralıkları hem `Anket` record'unda hem SQL `CHECK` ile denetlenir.
- Yönetici: **Memnuniyet** sayfası: ortalama puan, NPS, yanıt oranı, kategori ve hekim bazında puan, aylık eğilim, tavsiye grupları, puan dağılımı ve tüm yorumlar.
- Hekim: panosunda kendi pati puanını görür. Portalda yalnızca **yayın izni verilen** yorumlar, **kısaltılmış isimle** görünür.

### Portal → Memnuniyet Anketi sekmesi (hayvan sahipleri)
Portalın üst menüsünde **Memnuniyet Anketi**. Sahip TC + telefonla (şifresiz) giriş yapar; randevu sihirbazında ya da Randevularım'da kimliği doğrulanmışsa zaten girişli gelir.
- **Hekimleri değerlendir:** her hekim için kart. Klinik puanı, uzmanlık ve sahibin durumu (`HekimDurumu.Durum`: *Değerlendirmenizi bekliyor / Değerlendirdiniz / Süresi doldu / Henüz muayeneniz yok*). Bekleyen muayene varsa **Değerlendir**; birden çoksa hangi muayene olduğu menüden seçilir. Sekmedeki pembe sayaç bekleyen muayene sayısıdır.
- **Değerlendirmelerim:** bekleyen muayeneler + gönderilen değerlendirmeler (4 kategori, tavsiye grubu, yorum, yayın durumu). Gönderdikten sonra **7 gün içinde düzenlenebilir** (`AnketDao.guncelle`, `anketler.duzenleme`).
- **Sahiplerimizin yorumları** (giriş gerekmez): hekime, puana (5 / 4+ / 3 ve altı) göre süzme, en yeni / en yüksek / en düşük sıralama. Solda seçilen hekimin puanı, tavsiye oranı, 5→1 pati dağılımı ve kategori ortalamaları.
- **Kişisel veri koruması:** yorumda 10+ haneli numara (telefon, TC, kart) ya da e-posta varsa reddedilir (`Dogrulayici.yorum`). İsimler "Ayşe K." biçiminde gösterilir.
- **Moderasyon:** yönetici Memnuniyet sayfasında uygunsuz yorumu **Gizle** ile portaldan ve hekim profilinden kaldırır (`anketler.gizli`). Yorum silinmez, puanı ortalamada kalır; sahip kendi sayfasında "Klinik tarafından gizlendi" görür ve artık düzenleyemez.

Müsait saatler `MusaitlikDao` içinde hesaplanır: hekimin o günkü çalışma saati, öğle arası (12:00–13:00), izin günleri ve dolu randevular.

## Görseller

- **Hayvan ikonları** Java2D ile çizilir: kedi, köpek, kuş, tavşan, hamster, kaplumbağa. Her hayvan **ırkının tüy renginde** görünür (Van kedisi beyaz, Golden sarı...).
- **Hekim avatarları:** Önlüklü, steteskoplu, 4 farklı saç modelli sevimli hekimler. Her hekimin kendi pastel rengi var (Klinik Yönetimi'nden değiştirilebilir).
- **İllüstrasyonlar:** Portal manzarası (güneş, bulutlar, klinik binası, tepenin arkasından bakan hayvanlar), boş listelerde minderinde uyuyan kedi, randevu bileti, konfetili başarı ekranı.
- **Grafikler:** Çubuk, halka, çizgi, ısı haritası, hekim doluluğu, haftalık çalışma çizelgesi, yarım halka gösterge. Fareyle üzerine gelince parça vurgulanır ve ipucu çıkar.
- **Hasta fotoğrafı:** Hasta kartında "Fotoğraf seç" ile jpg/png seçin. Dosya `fotograflar/` klasörüne kopyalanır, yuvarlak kırpılarak gösterilir.
- **Irk fotoğrafları (isteğe bağlı):** `resimler/irklar/` klasörüne `van-kedisi.jpg`, `golden-retriever.jpg` gibi adlarla fotoğraf koyarsanız Irk Rehberi'nde çizim yerine gerçek fotoğraf görünür. Dosya adlarının tam listesi `resimler/irklar/BENIOKU.txt` içinde.
- Tüm ekran görüntüleri `docs/ekranlar/` klasöründe.

| | |
|---|---|
| ![Giriş](docs/ekranlar/01-giris.png) | ![Yönetici](docs/ekranlar/10-yonetici-ana-sayfa.png) |
| ![Sekreter](docs/ekranlar/20-sekreter-ana-sayfa.png) | ![Hekim](docs/ekranlar/30-hekim-ana-sayfa.png) |

## Veritabanı şeması

Tarayıcıda açılan renkli hâli `docs/er-diyagrami.html` dosyasında. SQL dosyası `sql/schema.sql`.

```mermaid
erDiagram
  SAHIPLER ||--o{ HAYVANLAR : "sahibidir"
  TURLER ||--o{ IRKLAR : "içerir"
  IRKLAR ||--o{ HAYVANLAR : "cinsidir"
  HAYVANLAR ||--o{ MUAYENELER : "muayene olur"
  VETERINERLER ||--o{ MUAYENELER : "yapar"
  HAYVANLAR ||--o{ ASILAR : "aşılanır"
  VETERINERLER ||--o{ CALISMA_SAATLERI : "çalışır"
  VETERINERLER ||--o{ IZINLER : "izin alır"
  VETERINERLER |o--o| KULLANICILAR : "hesabı"
  MUAYENELER ||--o{ ODEMELER : "ödenir"
  VETERINERLER ||--o{ HEKIM_BASARILARI : "kazanır"
  MUAYENELER ||--o| ANKETLER : "değerlendirilir"
  KULLANICILAR |o--o{ ERISIM_KAYITLARI : "erişir"
```
15 tablo + 5 görünüm. `islem_gunlugu` bağımsızdır (kim, ne zaman, ne yaptı). `erisim_kayitlari.kayit_id` bilerek yabancı anahtar değildir: hasta silinse bile "kimin sildiği" kaydı kalmalıdır.

## Hangi konu nerede? (sunum için)

| Konu | Nerede |
|---|---|
| Sınıf, nesne, kurucu | `model/*` |
| Kurucu aşırı yükleme | `ui/grafik/CubukGrafik`, `Kullanici`, `Veteriner`, `Hucreler.MuayeneHucresi` |
| **Record** (kompakt kurucu ile doğrulama) | `model/CalismaSaati`, `Izin`, `Slot`, `IslemKaydi`, `RaporDao.Doluluk`, `AnaPencere.MenuOgesi` |
| **switch ifadesi** (`->`), `instanceof` desen eşleme | `PanoPanel.olustur`, `MuayenePanel.tabloyuYenile`, `RandevuPortali.devam`; `PanoPanel.sade`, `RandevuPortali.hayvanlariGoster` |
| Kapsülleme | `model/Kisi`, `model/Hayvan` (private alanlar + getter/setter) |
| Kalıtım (`extends`, `super`) | `Sahip`/`Veteriner` → `Kisi`; 6 hayvan ikonu → `HayvanIkonu`; tüm sayfalar → `Sayfa`; DAO'lar → `TemelDao` |
| Soyut sınıf | `Kisi`, `HayvanIkonu`, `GrafikPaneli`, `Sayfa`, `PanoPanel`, `TemelDao`, `RandevuPortali.SecimKarti` |
| Arayüz (default + static metot) | `Raporlanabilir`, `Renkli`, `Dao<T>`, `Yenilenebilir`, `SatirEsleyici<T>` |
| Enum'un arayüz uygulaması | `SaglikDurumu`, `MuayeneDurum`, `RandevuKaynagi`, `Rol` → `Renkli` (`Hucreler.RozetHucre` hepsini tek kodla boyar) |
| Enum'da davranış (yetki metotları) | `Rol.muayeneEdebilir()`, `randevuVerebilir()`, `raporGorebilir()` ... |
| Çok biçimlilik (override, `instanceof`) | `HayvanIkonu.cizim()`, `GrafikPaneli.grafikCiz()`, `Veteriner.getAdSoyad()`, `AnaPencere.sayfaGoster()` |
| Metot aşırı yükleme | `MuayeneDao.listele(LocalDate)` / `listele(MuayeneDurum)`, `TurIrkDao.irklar(...)` (3 imza), `HayvanDao.sayi(...)` |
| Generics | `Dao<T>`, `TemelDao.liste(...)`, `CsvAktarici.aktar(List<T extends Raporlanabilir>)` |
| Koleksiyonlar | `ArrayList`, `HashMap` (`IkonFabrikasi` önbelleği), `LinkedHashMap` (rapor verileri), `HashSet`, **`EnumMap`** (`MusaitlikDao.haftalikPlan`), 2 boyutlu dizi (`IsiHaritasi`) |
| Comparable, `Collections.sort/reverse` | `Muayene.compareTo`, `Hucreler.IkonluMetin`, `HayvanPanel` kilo grafiği |
| Lambda, metot referansı, Stream, Optional | DAO'larda `this::esle`, `rs -> ...`; `Collectors.groupingBy` (`YonetimPanel`), `computeIfAbsent` (`HekimAvatari`); `bul()` → `Optional` |
| Fonksiyonel arayüzler | `SatirEsleyici<T>`, `Function` (grafik etiketleri, `TarihSeridi`), `Predicate<Rol>` + `Supplier` (`AnaPencere` menüsü, yetki tablosu), `Consumer` (`TarihSeridi`, `SaatIzgarasi`), `Runnable` (`SecimKarti`, `YonetimPanel` sekmeleri) |
| Varargs | `TemelDao.calistir(String, Object...)`, `Veritabani.ekle(...)` |
| İç, statik iç ve anonim sınıflar | `HekimPanosu.SiradakiHasta` (iç), `RandevuPortali.*`, `Hucreler.*` (statik iç), `UiYardimci.model()`, `DocumentListener`'lar (anonim) |
| Static blok | `MuayeneDao.SAATLER`, `IkonFabrikasi`, `PastaGrafik` |
| Enum'da statik fabrika metodu | `OdemeDurumu.hesapla(ucret, odenen)` |
| Kendi istisnamız, try-catch, çoklu catch, try-with-resources | `GecersizVeriException`, `Dogrulayici` (TC, Luhn kart kontrolü), `PortalDao`, tüm DAO'lar |
| Dosya işlemleri | `FotoUtil` (fotoğraf kopyalama ve okuma), `CsvAktarici` (CSV yazma) |
| Thread | `ui/SaatThread` (daemon, volatile, interrupt, `invokeLater`) |
| Tasarım desenleri | Singleton (`Veritabani`), Factory (`IkonFabrikasi`, `PanoPanel.olustur`), Template Method (`HayvanIkonu.ciz`, `GrafikPaneli.paintComponent`), DAO |
| Güvenlik: tuzlu PBKDF2, sabit süreli karşılaştırma, hesap kilidi | `util/SifreUtil`, `KullaniciDao.girisYap` (sonucu `GirisSonucu` record'u ile döner) |
| AWTEventListener + javax.swing.Timer (ekran kilidi), `setContentPane` | `ui/OturumKilidi` |
| Anonim sınıfla sarma (Decorator benzeri maskeleme) | `MuayenePanel.maskele`, `SahipPanel.csv` (`Raporlanabilir` iki metotlu olduğu için lambda değil anonim sınıf) |
| Record + kompakt kurucu (yeni) | `Anket` (puan aralığı), `Basari` (yıl, başlık), `PuanOzeti` (`nps()` hesabı), `ErisimKaydi`, `GirisSonucu` (statik fabrika metotları), `GuvenlikSekmesi.KorumaListesi.Madde` (iç record) |
| switch ifadesi ile çoklu `case 9, 10 ->` | `Enumlar.NpsGrubu.bul`, `AnketDialog.puanAdi` |
| Area ile şekil birleştirme, clip ile kısmi boyama | `ui/bilesen/PatiPuan` (4,6 puan → 5. pati %60 dolu) |
| JDBC, PreparedStatement | `dao/TemelDao` |
| Transaction (commit/rollback) | `PortalDao.randevuAl` (sahip + hayvan + randevu), `MuayeneDao.iptalEt` (iptal + ödeme iadesi), `MuayeneDao.sonucKaydet`, `MusaitlikDao.planKaydet`, `Veritabani.ornekVeriler` |
| SQL: PK, FK, UNIQUE, CHECK, DEFAULT, CASCADE, SET NULL, VIEW | `db/Sema`, `sql/schema.sql` |
| Şema geçişi (ALTER TABLE, PRAGMA table_info) | `Veritabani.eskiSemayiGuncelle` |
| SQL: JOIN, LEFT JOIN, GROUP BY, COUNT/SUM/AVG, LIKE, BETWEEN, alt sorgu, strftime | `dao/*` |
| SQL: NOT EXISTS, COUNT(DISTINCT), HAVING, koşullu SUM, VACUUM INTO | `AnketDao`, `MuayeneDao.sahibinAnketBekleyenleri`, `ErisimDao.olagandisiErisimler`, `Veritabani.yedekAl` |
| Swing bileşenleri | JFrame, JDialog, JTable (sütun gizleme), JList, JComboBox, JTabbedPane, CardLayout, GridBagLayout, BoxLayout, Scrollable, JFileChooser, JColorChooser, ToolTip |
| Özel çizim (Graphics2D) | `ui/ikon/*` (hayvanlar, hekim avatarları, illüstrasyonlar), `ui/grafik/*`, `ui/bilesen/*`, `ui/tema/*` |
| Olay yönetimi (fare, seçim) | `GrafikPaneli` (üzerine gelince vurgulama), `TarihSeridi`, `SaatIzgarasi` |

## MySQL'e geçmek isterseniz
1. `pom.xml` içindeki mysql-connector bağımlılığının yorumunu kaldırın.
2. `Veritabani.java` içinde `URL` değerini `jdbc:mysql://localhost:3306/pativet?user=root&password=...` yapın ve `PRAGMA` satırını silin.
3. `Sema.java` içinde şu değişiklikleri yapın: `INTEGER PRIMARY KEY AUTOINCREMENT` → `INT PRIMARY KEY AUTO_INCREMENT`, `TEXT` → `VARCHAR(...)`, `||` → `CONCAT(...)`, `date('now')` → `(CURRENT_DATE)`.
4. `RaporDao` içindeki `strftime('%Y-%m', tarih)` ifadelerini `DATE_FORMAT(tarih, '%Y-%m')`, `strftime('%w', tarih)` ifadesini `DAYOFWEEK(tarih) - 1` yapın.
5. `datetime('now','localtime')` ifadelerini `NOW()` yapın.

## Klasör yapısı
```
src/main/java/com/vetklinik/
├── Main.java
├── model/        varlıklar ve enum'lar
├── db/           bağlantı (Singleton), şema, örnek veriler
├── dao/          SQL sorguları
├── exception/    GecersizVeriException
├── util/         doğrulama, şifre, CSV, fotoğraf
└── ui/           ekranlar
    ├── tema/     pastel tema, yuvarlak panel/buton, rozet
    ├── ikon/     hayvan çizimleri, hekim avatarları, illüstrasyonlar (Java2D)
    ├── grafik/   halka, çubuk, çizgi, ısı haritası, doluluk, haftalık çizelge, gösterge
    └── bilesen/  tarih şeridi, saat ızgarası, boş durum, pati puanı, başarı zaman çizelgesi, yorum kartı
sql/schema.sql    şema ve örnek rapor sorguları
docs/             ER diyagramı ve ekran görüntüleri
resimler/irklar/  (isteğe bağlı) gerçek ırk fotoğrafları
fotograflar/      hastalara yüklenen fotoğraflar
yedekler/         Güvenlik sekmesinden alınan veritabanı yedekleri (ilk yedekte oluşur)
PROMPT.md         gereksinim listesi ve yapay zekâ promptu
```
