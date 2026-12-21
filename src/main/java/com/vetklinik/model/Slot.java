package com.vetklinik.model;

import com.vetklinik.model.Enumlar.SlotDurumu;

import java.time.LocalTime;

/** RECORD: Randevu saat kutucuğu (09:30 → BOS / DOLU / GECMIS) */
public record Slot(LocalTime saat, SlotDurumu durum) {

    public boolean bosMu() { return durum == SlotDurumu.BOS; }
}
