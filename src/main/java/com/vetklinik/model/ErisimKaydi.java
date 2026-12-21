package com.vetklinik.model;

import com.vetklinik.model.Enumlar.ErisimIslemi;
import com.vetklinik.model.Enumlar.KayitTuru;

/** RECORD: "Kim, ne zaman, hangi hasta kaydına, ne yaptı?" sorusunun cevabı (denetim izi). */
public record ErisimKaydi(String zaman, String kullanici, String rol, ErisimIslemi islem,
                          KayitTuru tur, int kayitId, String aciklama) { }
