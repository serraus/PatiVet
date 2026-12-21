-- =====================================================================
--  PatiVet - Veteriner Klinik Otomasyonu  |  Veritabanı şeması (SQLite)
--  Program ilk açılışta bu tabloları KENDİSİ oluşturur ve örnek veri ekler.
--  Bu dosya rapor/sunum ve elle inceleme içindir (DB Browser for SQLite).
--  15 tablo + 5 görünüm (VIEW)
-- =====================================================================

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS kullanicilar (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  kullanici_adi TEXT NOT NULL UNIQUE,
  sifre_hash    TEXT NOT NULL,
  gorunen_ad    TEXT NOT NULL,
  rol           TEXT NOT NULL CHECK (rol IN ('ADMIN','VETERINER','SEKRETER')),
  veteriner_id  INTEGER REFERENCES veterinerler(id) ON DELETE SET NULL,
  aktif         INTEGER NOT NULL DEFAULT 1 CHECK (aktif IN (0,1)),
  hatali_deneme INTEGER NOT NULL DEFAULT 0,
  kilit_bitis   TEXT,
  son_giris     TEXT
);

CREATE TABLE IF NOT EXISTS sahipler (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  tc_no        TEXT NOT NULL UNIQUE,
  ad           TEXT NOT NULL,
  soyad        TEXT NOT NULL,
  telefon      TEXT NOT NULL,
  email        TEXT,
  adres        TEXT,
  kayit_tarihi TEXT NOT NULL DEFAULT (date('now')),
  kvkk_onay    TEXT
);

CREATE TABLE IF NOT EXISTS veterinerler (
  id       INTEGER PRIMARY KEY AUTOINCREMENT,
  ad       TEXT NOT NULL,
  soyad    TEXT NOT NULL,
  telefon  TEXT,
  uzmanlik TEXT,
  renk     TEXT NOT NULL DEFAULT '#7FCDBB',
  muayene_ucreti REAL NOT NULL DEFAULT 500 CHECK (muayene_ucreti >= 0),
  ozgecmis     TEXT,
  mezun_okul   TEXT,
  baslama_yili INTEGER
);

CREATE TABLE IF NOT EXISTS turler (
  id   INTEGER PRIMARY KEY AUTOINCREMENT,
  ad   TEXT NOT NULL UNIQUE,
  ikon TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS irklar (
  id       INTEGER PRIMARY KEY AUTOINCREMENT,
  tur_id   INTEGER NOT NULL REFERENCES turler(id),
  ad       TEXT NOT NULL,
  aciklama TEXT,
  omur     TEXT,
  boyut    TEXT,
  renk     TEXT NOT NULL DEFAULT '#C8B6A6',
  UNIQUE (tur_id, ad)
);

CREATE TABLE IF NOT EXISTS hayvanlar (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  sahip_id     INTEGER NOT NULL REFERENCES sahipler(id) ON DELETE CASCADE,
  irk_id       INTEGER NOT NULL REFERENCES irklar(id),
  ad           TEXT NOT NULL,
  cinsiyet     TEXT NOT NULL CHECK (cinsiyet IN ('DISI','ERKEK')),
  dogum_tarihi TEXT,
  kilo         REAL CHECK (kilo >= 0),
  renk         TEXT,
  cip_no       TEXT UNIQUE,
  kisir        INTEGER NOT NULL DEFAULT 0 CHECK (kisir IN (0,1)),
  saglik       TEXT NOT NULL DEFAULT 'SAGLIKLI',
  foto_yolu    TEXT,
  notlar       TEXT
);

CREATE TABLE IF NOT EXISTS muayeneler (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  hayvan_id    INTEGER NOT NULL REFERENCES hayvanlar(id) ON DELETE CASCADE,
  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id),
  tarih        TEXT NOT NULL,
  saat         TEXT NOT NULL,
  sikayet      TEXT,
  teshis       TEXT,
  tedavi       TEXT,
  ates         REAL,
  kilo         REAL,
  ucret        REAL NOT NULL DEFAULT 0,
  durum        TEXT NOT NULL DEFAULT 'BEKLIYOR' CHECK (durum IN ('BEKLIYOR','TAMAMLANDI','IPTAL')),
  kaynak       TEXT NOT NULL DEFAULT 'KLINIK' CHECK (kaynak IN ('KLINIK','ONLINE')),
  olusturma    TEXT,
  UNIQUE (veteriner_id, tarih, saat)
);

CREATE TABLE IF NOT EXISTS asilar (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  hayvan_id       INTEGER NOT NULL REFERENCES hayvanlar(id) ON DELETE CASCADE,
  asi_adi         TEXT NOT NULL,
  uygulama_tarihi TEXT NOT NULL,
  sonraki_tarih   TEXT,
  notlar          TEXT
);

CREATE TABLE IF NOT EXISTS calisma_saatleri (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,
  gun          INTEGER NOT NULL CHECK (gun BETWEEN 1 AND 7),
  baslangic    TEXT NOT NULL,
  bitis        TEXT NOT NULL,
  CHECK (baslangic < bitis),
  UNIQUE (veteriner_id, gun)
);

CREATE TABLE IF NOT EXISTS izinler (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,
  tarih        TEXT NOT NULL,
  aciklama     TEXT,
  UNIQUE (veteriner_id, tarih)
);

CREATE TABLE IF NOT EXISTS odemeler (
  id         INTEGER PRIMARY KEY AUTOINCREMENT,
  muayene_id INTEGER NOT NULL REFERENCES muayeneler(id) ON DELETE CASCADE,
  tutar      REAL NOT NULL CHECK (tutar > 0),
  yontem     TEXT NOT NULL CHECK (yontem IN ('KART','NAKIT','HAVALE')),
  kanal      TEXT NOT NULL DEFAULT 'KLINIK' CHECK (kanal IN ('KLINIK','ONLINE')),
  durum      TEXT NOT NULL DEFAULT 'ODENDI' CHECK (durum IN ('ODENDI','IADE')),
  kart_son4  TEXT CHECK (kart_son4 IS NULL OR length(kart_son4) = 4),
  zaman      TEXT NOT NULL,
  alan       TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS hekim_basarilari (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  veteriner_id INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,
  yil          INTEGER NOT NULL CHECK (yil BETWEEN 1950 AND 2100),
  tur          TEXT NOT NULL CHECK (tur IN ('ODUL','SERTIFIKA','EGITIM','YAYIN','KONGRE')),
  baslik       TEXT NOT NULL,
  aciklama     TEXT
);

CREATE TABLE IF NOT EXISTS anketler (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  muayene_id    INTEGER NOT NULL UNIQUE REFERENCES muayeneler(id) ON DELETE CASCADE,
  veteriner_id  INTEGER NOT NULL REFERENCES veterinerler(id) ON DELETE CASCADE,
  puan_genel    INTEGER NOT NULL CHECK (puan_genel BETWEEN 1 AND 5),
  puan_hekim    INTEGER NOT NULL CHECK (puan_hekim BETWEEN 1 AND 5),
  puan_temizlik INTEGER NOT NULL CHECK (puan_temizlik BETWEEN 1 AND 5),
  puan_bekleme  INTEGER NOT NULL CHECK (puan_bekleme BETWEEN 1 AND 5),
  tavsiye       INTEGER NOT NULL CHECK (tavsiye BETWEEN 0 AND 10),
  yorum         TEXT CHECK (yorum IS NULL OR length(yorum) <= 500),
  yayin_izni    INTEGER NOT NULL DEFAULT 0 CHECK (yayin_izni IN (0,1)),
  tarih         TEXT NOT NULL,
  duzenleme     TEXT,                                               -- sahip son düzenlediğinde (7 gün hakkı)
  gizli         INTEGER NOT NULL DEFAULT 0 CHECK (gizli IN (0,1))  -- yönetici moderasyonu
);

CREATE TABLE IF NOT EXISTS erisim_kayitlari (
  id           INTEGER PRIMARY KEY AUTOINCREMENT,
  zaman        TEXT NOT NULL,
  kullanici_id INTEGER REFERENCES kullanicilar(id) ON DELETE SET NULL,
  kullanici    TEXT NOT NULL,
  rol          TEXT,
  islem        TEXT NOT NULL CHECK (islem IN ('GORUNTULEME','DUZENLEME','SILME','DISA_AKTARMA')),
  kayit_turu   TEXT NOT NULL CHECK (kayit_turu IN ('HASTA','SAHIP','MUAYENE')),
  kayit_id     INTEGER NOT NULL,
  aciklama     TEXT
);

CREATE TABLE IF NOT EXISTS islem_gunlugu (
  id        INTEGER PRIMARY KEY AUTOINCREMENT,
  zaman     TEXT NOT NULL,
  kullanici TEXT NOT NULL,
  islem     TEXT NOT NULL
);

CREATE VIEW v_hayvan_detay AS
SELECT h.*, i.ad AS irk_adi, i.renk AS irk_renk, t.ad AS tur_adi, t.ikon AS tur_ikon,
       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel
FROM hayvanlar h
JOIN irklar   i ON i.id = h.irk_id
JOIN turler   t ON t.id = i.tur_id
JOIN sahipler s ON s.id = h.sahip_id;

CREATE VIEW v_muayene_detay AS
SELECT m.*, h.ad AS hayvan_adi, t.ad AS tur_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,
       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel,
       v.ad || ' ' || v.soyad AS veteriner_adi, v.renk AS veteriner_renk,
       (SELECT IFNULL(SUM(o.tutar), 0) FROM odemeler o WHERE o.muayene_id = m.id AND o.durum = 'ODENDI') AS odenen
FROM muayeneler m
JOIN hayvanlar    h ON h.id = m.hayvan_id
JOIN irklar       i ON i.id = h.irk_id
JOIN turler       t ON t.id = i.tur_id
JOIN sahipler     s ON s.id = h.sahip_id
JOIN veterinerler v ON v.id = m.veteriner_id;

CREATE VIEW v_asi_detay AS
SELECT a.*, h.ad AS hayvan_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,
       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel
FROM asilar a
JOIN hayvanlar h ON h.id = a.hayvan_id
JOIN irklar    i ON i.id = h.irk_id
JOIN turler    t ON t.id = i.tur_id
JOIN sahipler  s ON s.id = h.sahip_id;

CREATE VIEW v_odeme_detay AS
SELECT o.*, m.tarih AS muayene_tarihi, m.saat AS muayene_saati, m.durum AS muayene_durumu,
       h.ad AS hayvan_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,
       s.ad || ' ' || s.soyad AS sahip_adi, s.telefon AS sahip_tel, v.ad || ' ' || v.soyad AS veteriner_adi
FROM odemeler o
JOIN muayeneler   m ON m.id = o.muayene_id
JOIN hayvanlar    h ON h.id = m.hayvan_id
JOIN irklar       i ON i.id = h.irk_id
JOIN turler       t ON t.id = i.tur_id
JOIN sahipler     s ON s.id = h.sahip_id
JOIN veterinerler v ON v.id = m.veteriner_id;

CREATE VIEW v_anket_detay AS
SELECT a.*, m.tarih AS muayene_tarihi, h.id AS hayvan_id, h.sahip_id AS sahip_id,
       h.ad AS hayvan_adi, t.ikon AS tur_ikon, i.renk AS irk_renk,
       s.ad || ' ' || s.soyad AS sahip_adi, v.ad || ' ' || v.soyad AS veteriner_adi, v.renk AS veteriner_renk
FROM anketler a
JOIN muayeneler   m ON m.id = a.muayene_id
JOIN hayvanlar    h ON h.id = m.hayvan_id
JOIN irklar       i ON i.id = h.irk_id
JOIN turler       t ON t.id = i.tur_id
JOIN sahipler     s ON s.id = h.sahip_id
JOIN veterinerler v ON v.id = a.veteriner_id;

-- =====================================================================
--  Sunumda gösterilebilecek örnek sorgular
-- =====================================================================

-- 1) Türlere göre hasta sayısı (GROUP BY + COUNT)
-- SELECT tur_adi, COUNT(*) AS adet FROM v_hayvan_detay GROUP BY tur_adi ORDER BY adet DESC;

-- 2) Aylık ciro (strftime + SUM)
-- SELECT strftime('%Y-%m', tarih) AS ay, SUM(ucret) FROM muayeneler
-- WHERE durum = 'TAMAMLANDI' GROUP BY ay ORDER BY ay;

-- 3) Önümüzdeki 30 günde aşısı gelen hayvanlar ve sahiplerinin telefonları (BETWEEN)
-- SELECT hayvan_adi, asi_adi, sonraki_tarih, sahip_adi, sahip_tel FROM v_asi_detay
-- WHERE sonraki_tarih BETWEEN date('now') AND date('now', '+30 days') ORDER BY sonraki_tarih;

-- 4) Hiç muayeneye gelmemiş hayvanlar (NOT EXISTS alt sorgu)
-- SELECT h.ad FROM hayvanlar h WHERE NOT EXISTS (SELECT 1 FROM muayeneler m WHERE m.hayvan_id = h.id);

-- 5) Birden fazla hayvanı olan sahipler (HAVING)
-- SELECT s.ad, s.soyad, COUNT(h.id) AS hayvan FROM sahipler s JOIN hayvanlar h ON h.sahip_id = s.id
-- GROUP BY s.id HAVING COUNT(h.id) > 1;

-- 6) Her veterinerin toplam cirosu (LEFT JOIN + SUM + IFNULL)
-- SELECT v.ad || ' ' || v.soyad AS veteriner, IFNULL(SUM(m.ucret), 0) AS ciro
-- FROM veterinerler v LEFT JOIN muayeneler m ON m.veteriner_id = v.id AND m.durum = 'TAMAMLANDI'
-- GROUP BY v.id ORDER BY ciro DESC;

-- 7) Bir hekimin belirli bir gündeki dolu saatleri ve o günkü çalışma aralığı (JOIN + strftime('%w'))
-- SELECT c.baslangic, c.bitis, m.saat AS dolu_saat FROM calisma_saatleri c
-- LEFT JOIN muayeneler m ON m.veteriner_id = c.veteriner_id AND m.tarih = '2026-12-14' AND m.durum <> 'IPTAL'
-- WHERE c.veteriner_id = 1 AND c.gun = CASE strftime('%w', '2026-12-14') WHEN '0' THEN 7 ELSE CAST(strftime('%w', '2026-12-14') AS INTEGER) END;

-- 8) Randevuların nereden geldiği: klinik masası mı, online portal mı? (GROUP BY + yüzde)
-- SELECT kaynak, COUNT(*) AS adet, ROUND(COUNT(*) * 100.0 / (SELECT COUNT(*) FROM muayeneler), 1) AS yuzde
-- FROM muayeneler GROUP BY kaynak;

-- 9) Önümüzdeki izinler ve o gün bekleyen randevu sayısı (alt sorgu)
-- SELECT i.tarih, v.ad || ' ' || v.soyad AS hekim, i.aciklama,
--   (SELECT COUNT(*) FROM muayeneler m WHERE m.veteriner_id = i.veteriner_id AND m.tarih = i.tarih AND m.durum = 'BEKLIYOR') AS bekleyen
-- FROM izinler i JOIN veterinerler v ON v.id = i.veteriner_id WHERE i.tarih >= date('now') ORDER BY i.tarih;

-- 10) Borç listesi: muayenesi yapılmış ama ücreti tam ödenmemiş hastalar (VIEW'deki alt sorgu)
-- SELECT hayvan_adi, sahip_adi, sahip_tel, ucret, odenen, ucret - odenen AS kalan
-- FROM v_muayene_detay WHERE durum = 'TAMAMLANDI' AND ucret > odenen ORDER BY kalan DESC;

-- 11) Ödeme yöntemlerine ve kanala göre tahsilat (GROUP BY iki sütun)
-- SELECT kanal, yontem, COUNT(*) AS adet, SUM(tutar) AS toplam FROM odemeler
-- WHERE durum = 'ODENDI' GROUP BY kanal, yontem ORDER BY toplam DESC;

-- 12) Hekimlere göre memnuniyet ve Net Tavsiye Skoru (NPS) — GROUP BY + koşullu SUM
-- SELECT v.ad || ' ' || v.soyad AS hekim, COUNT(*) AS anket, ROUND(AVG(a.puan_genel), 2) AS ortalama,
--   ROUND((SUM(a.tavsiye >= 9) - SUM(a.tavsiye <= 6)) * 100.0 / COUNT(*)) AS nps
-- FROM anketler a JOIN veterinerler v ON v.id = a.veteriner_id GROUP BY v.id ORDER BY ortalama DESC;

-- 13) Değerlendirmesi bekleyen muayeneler (NOT EXISTS)
-- SELECT m.id, m.hayvan_adi, m.sahip_adi, m.tarih FROM v_muayene_detay m
-- WHERE m.durum = 'TAMAMLANDI' AND NOT EXISTS (SELECT 1 FROM anketler a WHERE a.muayene_id = m.id);

-- 14) Son 1 saatte 15'ten fazla farklı hasta kaydı açan kullanıcı (olağandışı erişim — COUNT DISTINCT + HAVING)
-- SELECT kullanici, COUNT(DISTINCT kayit_turu || kayit_id) AS farkli FROM erisim_kayitlari
-- WHERE islem = 'GORUNTULEME' AND zaman >= datetime('now','localtime','-1 hour')
-- GROUP BY kullanici HAVING farkli > 15;

-- 15) Bir hastanın kaydına kimler, ne zaman baktı? (denetim izi)
-- SELECT zaman, kullanici, rol, islem FROM erisim_kayitlari WHERE kayit_turu = 'HASTA' AND kayit_id = 3 ORDER BY zaman DESC;

-- 16) Hekimin başarı zaman çizelgesi
-- SELECT yil, tur, baslik FROM hekim_basarilari WHERE veteriner_id = 2 ORDER BY yil DESC;

-- 17) Bir hayvan sahibinin kendi değerlendirmeleri (portal "Değerlendirmelerim" sekmesi)
-- SELECT veteriner_adi, hayvan_adi, puan_genel, puan_hekim, tavsiye, yorum, tarih, duzenleme
-- FROM v_anket_detay WHERE sahip_id = 1 ORDER BY tarih DESC;

-- 18) Herkese açık yorumlar: sahibin izin verdiği, yöneticinin gizlemediği; en düşük puan önce
-- SELECT veteriner_adi, (puan_genel + puan_hekim + puan_temizlik + puan_bekleme) / 4.0 AS ortalama, yorum
-- FROM v_anket_detay WHERE yorum IS NOT NULL AND yayin_izni = 1 AND gizli = 0 ORDER BY ortalama ASC, tarih DESC;

-- 19) Bir sahibin her hekimle kaç muayenesi tamamlandı, kaçını değerlendirdi? (LEFT JOIN + GROUP BY)
-- SELECT m.veteriner_id, COUNT(*) AS tamamlanan, COUNT(a.id) AS degerlendirilen
-- FROM muayeneler m JOIN hayvanlar h ON h.id = m.hayvan_id LEFT JOIN anketler a ON a.muayene_id = m.id
-- WHERE h.sahip_id = 1 AND m.durum = 'TAMAMLANDI' GROUP BY m.veteriner_id;
