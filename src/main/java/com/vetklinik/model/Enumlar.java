package com.vetklinik.model;

/** Projedeki tüm ENUM'lar. */
public final class Enumlar {

    private Enumlar() { }

    public enum Cinsiyet {
        DISI("Dişi"), ERKEK("Erkek");

        private final String etiket;
        Cinsiyet(String etiket) { this.etiket = etiket; }
        @Override public String toString() { return etiket; }
    }

    /** Hastanın sağlık durumu — arayüzde renkli rozet olarak görünür. */
    public enum SaglikDurumu implements Renkli {
        SAGLIKLI("Sağlıklı", 0x5CB85C),
        KONTROL("Kontrol Bekliyor", 0x5B9BD5),
        TEDAVIDE("Tedavide", 0xF0A04B),
        KRITIK("Kritik", 0xE05A5A);

        private final String etiket;
        private final int renk;
        SaglikDurumu(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    public enum MuayeneDurum implements Renkli {
        BEKLIYOR("Bekliyor", 0xF0A04B),
        TAMAMLANDI("Tamamlandı", 0x5CB85C),
        IPTAL("İptal", 0xE05A5A);

        private final String etiket;
        private final int renk;
        MuayeneDurum(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /**
     * Kullanıcı rolleri ve İŞ BÖLÜMÜ.
     *  - Yönetici : personel, hekim çalışma saatleri, izinler, raporlar, işlem günlüğü, silme
     *  - Sekreter : hayvan sahibi / hasta kaydı, randevu verme ve iptal, aşı hatırlatma
     *  - Veteriner: muayene, teşhis-tedavi, aşı uygulama, hasta takibi
     */
    public enum Rol implements Renkli {
        ADMIN("Yönetici", 0xB9A7E8), VETERINER("Veteriner Hekim", 0x7FCDBB), SEKRETER("Sekreter", 0xFFB39E);

        private final String etiket;
        private final int renk;
        Rol(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }

        public boolean yonetimGorebilir()   { return this == ADMIN; }      // personel + genel işleyiş
        public boolean raporGorebilir()     { return this == ADMIN; }      // genel durum raporları
        public boolean silebilir()          { return this == ADMIN; }
        public boolean sahipYonetebilir()   { return this != VETERINER; }  // sahip kaydı: sekreter + yönetici
        public boolean randevuVerebilir()   { return this != VETERINER; }  // randevu masası: sekreter + yönetici
        public boolean muayeneEdebilir()    { return this == VETERINER; }  // tıbbi işlemler sadece hekim
        public boolean asiUygulayabilir()   { return this == VETERINER; }
        public boolean irkRehberiGorebilir(){ return this != SEKRETER; }
        public boolean odemeGorebilir()     { return this != VETERINER; }  // kasa: sekreter + yönetici
        public boolean iadeYapabilir()      { return this == ADMIN; }
        /** HASTA MAHREMİYETİ: teşhis, tedavi, ateş gibi tıbbi ayrıntılar sekretere gösterilmez */
        public boolean tibbiKayitGorebilir(){ return this != SEKRETER; }
        public boolean guvenlikGorebilir()  { return this == ADMIN; }      // erişim günlüğü, kilitler, yedek

        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /** Randevunun nereden geldiği */
    public enum RandevuKaynagi implements Renkli {
        KLINIK("Klinik", 0x9CC9F0), ONLINE("Online", 0xF6A6C1);

        private final String etiket;
        private final int renk;
        RandevuKaynagi(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /** Ödeme yöntemi */
    public enum OdemeYontemi implements Renkli {
        KART("Kart", 0xB9A7E8), NAKIT("Nakit", 0x8FD19E), HAVALE("Havale", 0x9CC9F0);

        private final String etiket;
        private final int renk;
        OdemeYontemi(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /** Tek bir ödeme kaydının durumu */
    public enum OdemeKaydiDurumu implements Renkli {
        ODENDI("Ödendi", 0x5CB85C), IADE("İade", 0xE05A5A);

        private final String etiket;
        private final int renk;
        OdemeKaydiDurumu(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /** Bir muayenenin ücretinin ne kadarı ödendi? (ücret ile ödenen toplamdan hesaplanır) */
    public enum OdemeDurumu implements Renkli {
        YOK("—", 0xD9CFC5), ODENMEDI("Ödenmedi", 0xF0A04B), KISMI("Kısmi", 0xFFCB77), ODENDI("Ödendi", 0x5CB85C);

        private final String etiket;
        private final int renk;
        OdemeDurumu(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }

        /** STATİK FABRİKA: ücret ve ödenen tutardan durumu bulur */
        public static OdemeDurumu hesapla(double ucret, double odenen) {
            if (ucret <= 0) return odenen > 0 ? ODENDI : YOK;
            if (odenen <= 0) return ODENMEDI;
            return odenen + 0.001 >= ucret ? ODENDI : KISMI;
        }
    }

    /** Hekimin başarı/özgeçmiş maddesinin türü — profil sayfasında kendi rengi ve rozetiyle çizilir */
    public enum BasariTuru implements Renkli {
        ODUL("Ödül", 0xF2B94B), SERTIFIKA("Sertifika", 0x7FCDBB), EGITIM("Eğitim", 0x9CC9F0),
        YAYIN("Yayın", 0xB9A7E8), KONGRE("Kongre / Konuşma", 0xF6A6C1);

        private final String etiket;
        private final int renk;
        BasariTuru(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /** Hasta kaydı erişim günlüğündeki işlem türü */
    public enum ErisimIslemi implements Renkli {
        GORUNTULEME("Görüntüleme", 0x9CC9F0), DUZENLEME("Düzenleme", 0xFFCB77),
        SILME("Silme", 0xE05A5A), DISA_AKTARMA("Dışa aktarma", 0xB9A7E8);

        private final String etiket;
        private final int renk;
        ErisimIslemi(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }
    }

    /** Erişilen kaydın türü */
    public enum KayitTuru {
        HASTA("Hasta kartı"), SAHIP("Sahip bilgisi"), MUAYENE("Muayene kaydı");

        private final String etiket;
        KayitTuru(String etiket) { this.etiket = etiket; }
        @Override public String toString() { return etiket; }
    }

    /** Personel girişinin sonucu */
    public enum GirisDurumu { BASARILI, HATALI, KILITLI, PASIF }

    /** Net Tavsiye Skoru (NPS) grubu: 9-10 destekçi, 7-8 pasif, 0-6 eleştirmen */
    public enum NpsGrubu implements Renkli {
        DESTEKCI("Destekçi (9-10)", 0x5CB85C), PASIF("Kararsız (7-8)", 0xFFCB77), ELESTIRMEN("Eleştirmen (0-6)", 0xE05A5A);

        private final String etiket;
        private final int renk;
        NpsGrubu(String etiket, int renk) { this.etiket = etiket; this.renk = renk; }
        @Override public int getRenk() { return renk; }
        @Override public String toString() { return etiket; }

        /** switch İFADESİ ile 0-10 puandan grup */
        public static NpsGrubu bul(int tavsiye) {
            return switch (tavsiye) {
                case 9, 10 -> DESTEKCI;
                case 7, 8 -> PASIF;
                default -> ELESTIRMEN;
            };
        }
    }

    /** Randevu saati kutucuğunun durumu (portal ve randevu ekranında renkli gösterilir) */
    public enum SlotDurumu { BOS, DOLU, GECMIS }

    /** Sık kullanılan aşılar (aşı ekranında hazır liste) */
    public static final String[] ASILAR = {
        "Karma Aşı", "Kuduz Aşısı", "Lösemi (FeLV) Aşısı", "Bronşin Aşısı",
        "Corona Aşısı", "Lyme Aşısı", "İç Parazit", "Dış Parazit", "Mantar Aşısı"
    };

    public static final String[] UZMANLIKLAR = {
        "Küçük Hayvan Hekimliği", "Cerrahi", "Dahiliye", "Egzotik Hayvanlar", "Dermatoloji", "Diş Hekimliği"
    };
}
