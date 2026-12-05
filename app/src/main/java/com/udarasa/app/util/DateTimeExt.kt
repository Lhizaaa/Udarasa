package com.udarasa.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
private val DAY_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", ID_LOCALE)
private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH.mm", ID_LOCALE)
private val TIME_ZONE: DateTimeFormatter = DateTimeFormatter.ofPattern("HH.mm zzz", ID_LOCALE)
private val SHORT_DAY_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", ID_LOCALE)
private val SHORT_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", ID_LOCALE)
private val FULL_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE", ID_LOCALE)

/** "Sabtu, 5 Desember" — tanggal dalam bahasa Indonesia untuk epoch milidetik. */
fun Long.toDayDateLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    DAY_DATE.format(Instant.ofEpochMilli(this).atZone(zone))

/** "07.00" — jam:menit dengan titik sesuai ejaan Indonesia. */
fun Long.toTimeLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    TIME.format(Instant.ofEpochMilli(this).atZone(zone))

/** "07.00 WIB" — jam beserta singkatan zona waktu. */
fun Long.toTimeZoneLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    TIME_ZONE.format(Instant.ofEpochMilli(this).atZone(zone))

/** "Sab, 5 Des" — tanggal ringkas untuk daftar riwayat. */
fun Long.toShortDayDateLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    SHORT_DAY_DATE.format(Instant.ofEpochMilli(this).atZone(zone)).removeSuffix(".")

/** Tanggal lokal (zona perangkat) dari epoch milidetik. */
fun Long.toLocalDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

/** "Sab" — nama hari singkat. */
fun LocalDate.toShortDayLabel(): String = SHORT_DAY.format(this).removeSuffix(".")

/** "Sabtu" — nama hari lengkap (untuk pembaca layar). */
fun LocalDate.toDayLabel(): String = FULL_DAY.format(this)

/** "S" — inisial hari untuk sumbu grafik (Minggu → "M"). */
fun LocalDate.toDayInitial(): String = toDayLabel().take(1).uppercase(ID_LOCALE)

/** "58,7" — angka desimal dengan koma (format Indonesia). */
fun Double.toDecimalLabel(digits: Int = 1): String = String.format(ID_LOCALE, "%.${digits}f", this)

const val HOUR_MILLIS = 60 * 60 * 1000L
const val DAY_MILLIS = 24 * HOUR_MILLIS
