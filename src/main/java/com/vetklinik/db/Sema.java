package com.vetklinik.db;

/**
 * Veritabanı şeması (DDL). sql/schema.sql dosyası bu sınıftan üretilmiştir.
 * 15 tablo + 5 görünüm (VIEW).
 */
final class Sema {

    private Sema() { }

    static final String[] TABLOLAR = {
        // Sisteme giriş yapan kullanıcılar
        "CREATE TABLE IF NOT EXISTS kullanicilar (\n"
      + "  id            INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  kullanici_adi TEXT NOT NULL UNIQUE,\n"
      + "  sifre_hash    TEXT NOT NULL,\n"
      + "  gorunen_ad    TEXT NOT NULL,\n"
      + "  rol           TEXT NOT NULL CHECK (rol IN ('ADMIN','VETERINER','SEKRETER')),\n"
      + "  veteriner_id  INTEGER REFERENCES veterinerler(id) ON DELETE SET NULL,\n"   // hekim hesabı → hekim kaydı
      + "  aktif         INTEGER NOT NULL DEFAULT 1 CHECK (aktif IN (0,1)),\n"
      + "  hatali_deneme INTEGER NOT NULL DEFAULT 0,\n"       // art arda hatalı şifre sayısı
      + "  kilit_bitis   TEXT,\n"                             // 5 hatada hesap bu zamana kadar kilitli
      + "  son_giris     TEXT\n"
      + ")",

        // Hayvan sahipleri
        "CREATE TABLE IF NOT EXISTS sahipler (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  tc_no        TEXT NOT NULL UNIQUE,\n"
      + "  ad           TEXT NOT NULL,\n"
      + "  soyad        TEXT NOT NULL,\n"
      + "  telefon      TEXT NOT NULL,\n"
      + "  email        TEXT,\n"
      + "  adres        TEXT,\n"
      + "  kayit_tarihi TEXT NOT NULL DEFAULT (date('now')),\n"
      + "  kvkk_onay    TEXT\n"                              // KVKK aydınlatma onayının zamanı
      + ")",

        "CREATE TABLE IF NOT EXISTS veterinerler (\n"
      + "  id       INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  ad       TEXT NOT NULL,\n"
      + "  soyad    TEXT NOT NULL,\n"
      + "  telefon  TEXT,\n"
      + "  uzmanlik TEXT,\n"
      + "  renk     TEXT NOT NULL DEFAULT '#7FCDBB',\n"   // avatar rengi
      + "  muayene_ucreti REAL NOT NULL DEFAULT 500 CHECK (muayene_ucreti >= 0),\n"
      + "  ozgecmis     TEXT,\n"                              // profil sayfasındaki tanıtım yazısı
      + "  mezun_okul   TEXT,\n"
      + "  baslama_yili INTEGER\n"                           // deneyim yılı buradan hesaplanır
      + ")",

        // Kedi, Köpek, Kuş ...
        "CREATE TABLE IF NOT EXISTS turler (\n"
      + "  id   INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  ad   TEXT NOT NULL UNIQUE,\n"
      + "  ikon TEXT NOT NULL\n"
      + ")",

        // Van Kedisi, Kangal ... (bir tür → çok ırk)
        "CREATE TABLE IF NOT EXISTS irklar (\n"
      + "  id       INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  tur_id   INTEGER NOT NULL REFERENCES turler(id),\n"
      + "  ad       TEXT NOT NULL,\n"
      + "  aciklama TEXT,\n"
      + "  omur     TEXT,\n"
      + "  boyut    TEXT,\n"
      + "  renk     TEXT NOT NULL DEFAULT '#C8B6A6',\n"
      + "  UNIQUE (tur_id, ad)\n"
      + ")",

        // Klinik hastaları (bir sahip → çok hayvan)
        "CREATE TABLE IF NOT EXISTS hayvanlar (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  sahip_id     INTEGER NOT NULL REFERENCES sahipler(id) ON DELETE CASCADE,\n"
      + "  irk_id       INTEGER NOT NULL REFERENCES irklar(id),\n"
      + "  ad           TEXT NOT NULL,\n"
      + "  cinsiyet     TEXT NOT NULL CHECK (cinsiyet IN ('DISI','ERKEK')),\n"
      + "  dogum_tarihi TEXT,\n"
      + "  kilo         REAL CHECK (kilo >= 0),\n"
      + "  renk         TEXT,\n"
      + "  cip_no       TEXT UNIQUE,\n"
      + "  kisir        INTEGER NOT NULL DEFAULT 0 CHECK (kisir IN (0,1)),\n"
      + "  saglik       TEXT NOT NULL DEFAULT 'SAGLIKLI',\n"
      + "  foto_yolu    TEXT,\n"
      + "  notlar       TEXT\n"
      + ")",

        // Randevu + muayene kayıtları (hasta geçmişi)
        "CREATE TABLE IF NOT EXISTS muayeneler (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  hayvan_id    INTEGER NOT NULL REFERENCES hayvanlar(id) ON DELETE CASCADE,\n"
      + "  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id),\n"
      + "  tarih        TEXT NOT NULL,\n"
      + "  saat         TEXT NOT NULL,\n"
      + "  sikayet      TEXT,\n"
      + "  teshis       TEXT,\n"
      + "  tedavi       TEXT,\n"
      + "  ates         REAL,\n"
      + "  kilo         REAL,\n"
      + "  ucret        REAL NOT NULL DEFAULT 0,\n"
      + "  durum        TEXT NOT NULL DEFAULT 'BEKLIYOR' CHECK (durum IN ('BEKLIYOR','TAMAMLANDI','IPTAL')),\n"
      + "  kaynak       TEXT NOT NULL DEFAULT 'KLINIK' CHECK (kaynak IN ('KLINIK','ONLINE')),\n"
      + "  olusturma    TEXT,\n"
      + "  UNIQUE (veteriner_id, tarih, saat)\n"
      + ")",

        // Aşı kartı
        "CREATE TABLE IF NOT EXISTS asilar (\n"
      + "  id              INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  hayvan_id       INTEGER NOT NULL REFERENCES hayvanlar(id) ON DELETE CASCADE,\n"
      + "  asi_adi         TEXT NOT NULL,\n"
      + "  uygulama_tarihi TEXT NOT NULL,\n"
      + "  sonraki_tarih   TEXT,\n"
      + "  notlar          TEXT\n"
      + ")",

        // Hekimlerin haftalık çalışma saatleri (1=Pazartesi ... 7=Pazar)
        "CREATE TABLE IF NOT EXISTS calisma_saatleri (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,\n"
      + "  gun          INTEGER NOT NULL CHECK (gun BETWEEN 1 AND 7),\n"
      + "  baslangic    TEXT NOT NULL,\n"
      + "  bitis        TEXT NOT NULL,\n"
      + "  CHECK (baslangic < bitis),\n"
      + "  UNIQUE (veteriner_id, gun)\n"
      + ")",

        // Hekim izinleri: o gün online randevu verilmez
        "CREATE TABLE IF NOT EXISTS izinler (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,\n"
      + "  tarih        TEXT NOT NULL,\n"
      + "  aciklama     TEXT,\n"
      + "  UNIQUE (veteriner_id, tarih)\n"
      + ")",

        // Ödemeler: online portaldan kartla ya da klinikte nakit/kart/havale.
        // Kart numarası ASLA saklanmaz, sadece son 4 hane tutulur.
        "CREATE TABLE IF NOT EXISTS odemeler (\n"
      + "  id         INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  muayene_id INTEGER NOT NULL REFERENCES muayeneler(id) ON DELETE CASCADE,\n"
      + "  tutar      REAL NOT NULL CHECK (tutar > 0),\n"
      + "  yontem     TEXT NOT NULL CHECK (yontem IN ('KART','NAKIT','HAVALE')),\n"
      + "  kanal      TEXT NOT NULL DEFAULT 'KLINIK' CHECK (kanal IN ('KLINIK','ONLINE')),\n"
      + "  durum      TEXT NOT NULL DEFAULT 'ODENDI' CHECK (durum IN ('ODENDI','IADE')),\n"
      + "  kart_son4  TEXT CHECK (kart_son4 IS NULL OR length(kart_son4) = 4),\n"
      + "  zaman      TEXT NOT NULL,\n"
      + "  alan       TEXT NOT NULL\n"   // tahsilatı kim aldı (personel adı / Online Portal)
      + ")",

        // Hekimin ödül, sertifika, eğitim, yayın ve kongre geçmişi (bir hekim → çok başarı)
        "CREATE TABLE IF NOT EXISTS hekim_basarilari (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,\n"
      + "  yil          INTEGER NOT NULL CHECK (yil BETWEEN 1950 AND 2100),\n"
      + "  tur          TEXT NOT NULL CHECK (tur IN ('ODUL','SERTIFIKA','EGITIM','YAYIN','KONGRE')),\n"
      + "  baslik       TEXT NOT NULL,\n"
      + "  aciklama     TEXT\n"
      + ")",

        // Memnuniyet anketi: her muayene için en fazla bir anket (UNIQUE)
        "CREATE TABLE IF NOT EXISTS anketler (\n"
      + "  id            INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  muayene_id    INTEGER NOT NULL UNIQUE REFERENCES muayeneler(id) ON DELETE CASCADE,\n"
      + "  veteriner_id  INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,\n"
      + "  puan_genel    INTEGER NOT NULL CHECK (puan_genel BETWEEN 1 AND 5),\n"
      + "  puan_hekim    INTEGER NOT NULL CHECK (puan_hekim BETWEEN 1 AND 5),\n"
      + "  puan_temizlik INTEGER NOT NULL CHECK (puan_temizlik BETWEEN 1 AND 5),\n"
      + "  puan_bekleme  INTEGER NOT NULL CHECK (puan_bekleme BETWEEN 1 AND 5),\n"
      + "  tavsiye       INTEGER NOT NULL CHECK (tavsiye BETWEEN 0 AND 10),\n"
      + "  yorum         TEXT CHECK (yorum IS NULL OR length(yorum) <= 500),\n"
      + "  yayin_izni    INTEGER NOT NULL DEFAULT 0 CHECK (yayin_izni IN (0,1)),\n"
      + "  tarih         TEXT NOT NULL,\n"
      + "  duzenleme     TEXT,\n"                                                     // sahip son düzenlediğinde
      + "  gizli         INTEGER NOT NULL DEFAULT 0 CHECK (gizli IN (0,1))\n"        // yönetici moderasyonu
      + ")",

        // DENETİM İZİ: hasta kayıtlarına kim, ne zaman, ne yaptı?
        // kayit_id bilerek FOREIGN KEY DEĞİL: kayıt silinse bile "kim sildi" bilgisi kalmalı.
        "CREATE TABLE IF NOT EXISTS erisim_kayitlari (\n"
      + "  id           INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  zaman        TEXT NOT NULL,\n"
      + "  kullanici_id INTEGER REFERENCES kullanicilar(id) ON DELETE SET NULL,\n"
      + "  kullanici    TEXT NOT NULL,\n"
      + "  rol          TEXT,\n"
      + "  islem        TEXT NOT NULL CHECK (islem IN ('GORUNTULEME','DUZENLEME','SILME','DISA_AKTARMA')),\n"
      + "  kayit_turu   TEXT NOT NULL CHECK (kayit_turu IN ('HASTA','SAHIP','MUAYENE')),\n"
      + "  kayit_id     INTEGER NOT NULL,\n"
      + "  aciklama     TEXT\n"
      + ")",

        // Yönetici için işlem günlüğü (kim, ne zaman, ne yaptı)
        "CREATE TABLE IF NOT EXISTS islem_gunlugu (\n"
      + "  id        INTEGER PRIMARY KEY AUTOINCREMENT,\n"
      + "  zaman     TEXT NOT NULL,\n"
      + "  kullanici TEXT NOT NULL,\n"
      + "  islem     TEXT NOT NULL\n"
      + ")"
    };

    /** Görünümler her açılışta yeniden kurulur (sütun eklenince güncel kalsınlar diye). */
    static final String[] GORUNUMLER = {
        "CREATE VIEW v_hayvan_detay AS\n"
      + "SELECT h.*, i.ad AS irk_adi, i.renk AS irk_renk, t.ad AS tur_adi, t.ikon AS tur_ikon,\n"
      + "       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel\n"
      + "FROM hayvanlar h\n"
      + "JOIN irklar   i ON i.id = h.irk_id\n"
      + "JOIN turler   t ON t.id = i.tur_id\n"
      + "JOIN sahipler s ON s.id = h.sahip_id",

        "CREATE VIEW v_muayene_detay AS\n"
      + "SELECT m.*, h.ad AS hayvan_adi, t.ad AS tur_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,\n"
      + "       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel,\n"
      + "       v.ad || ' ' || v.soyad AS veteriner_adi, v.renk AS veteriner_renk,\n"
      + "       (SELECT IFNULL(SUM(o.tutar), 0) FROM odemeler o WHERE o.muayene_id = m.id AND o.durum = 'ODENDI') AS odenen\n"
      + "FROM muayeneler m\n"
      + "JOIN hayvanlar    h ON h.id = m.hayvan_id\n"
      + "JOIN irklar       i ON i.id = h.irk_id\n"
      + "JOIN turler       t ON t.id = i.tur_id\n"
      + "JOIN sahipler     s ON s.id = h.sahip_id\n"
      + "JOIN veterinerler v ON v.id = m.veteriner_id",

        "CREATE VIEW v_asi_detay AS\n"
      + "SELECT a.*, h.ad AS hayvan_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,\n"
      + "       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel\n"
      + "FROM asilar a\n"
      + "JOIN hayvanlar h ON h.id = a.hayvan_id\n"
      + "JOIN irklar    i ON i.id = h.irk_id\n"
      + "JOIN turler    t ON t.id = i.tur_id\n"
      + "JOIN sahipler  s ON s.id = h.sahip_id",

        "CREATE VIEW v_odeme_detay AS\n"
      + "SELECT o.*, m.tarih AS muayene_tarihi, m.saat AS muayene_saati, m.durum AS muayene_durumu,\n"
      + "       h.ad AS hayvan_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,\n"
      + "       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel, v.ad || ' ' || v.soyad AS veteriner_adi\n"
      + "FROM odemeler o\n"
      + "JOIN muayeneler   m ON m.id = o.muayene_id\n"
      + "JOIN hayvanlar    h ON h.id = m.hayvan_id\n"
      + "JOIN irklar       i ON i.id = h.irk_id\n"
      + "JOIN turler       t ON t.id = i.tur_id\n"
      + "JOIN sahipler     s ON s.id = h.sahip_id\n"
      + "JOIN veterinerler v ON v.id = m.veteriner_id",

        "CREATE VIEW v_anket_detay AS\n"
      + "SELECT a.*, m.tarih AS muayene_tarihi, h.id AS hayvan_id, h.sahip_id AS sahip_id,\n"
      + "       h.ad AS hayvan_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,\n"
      + "       s.ad || ' ' || s.soyad AS sahip_adi, v.ad || ' ' || v.soyad AS veteriner_adi, v.renk AS veteriner_renk\n"
      + "FROM anketler a\n"
      + "JOIN muayeneler   m ON m.id = a.muayene_id\n"
      + "JOIN hayvanlar    h ON h.id = m.hayvan_id\n"
      + "JOIN irklar       i ON i.id = h.irk_id\n"
      + "JOIN turler       t ON t.id = i.tur_id\n"
      + "JOIN sahipler     s ON s.id = h.sahip_id\n"
      + "JOIN veterinerler v ON v.id = a.veteriner_id"
    };
}
