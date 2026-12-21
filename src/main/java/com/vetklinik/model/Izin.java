package com.vetklinik.model;

import java.time.LocalDate;

/** RECORD: Hekim izni (o gün randevu verilmez). */
public record Izin(int id, int veterinerId, String veterinerAdi, LocalDate tarih, String aciklama) { }
