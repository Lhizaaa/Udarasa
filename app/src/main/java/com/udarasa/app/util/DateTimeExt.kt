package com.udarasa.app.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")
private val DAY_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", ID_LOCALE)
private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH.mm", ID_LOCALE)
private val TIME_ZONE: DateTimeFormatter = DateTimeFormatter.ofPattern("HH.mm zzz", ID_LOCALE)

/** "Sabtu, 5 Desember" — tanggal dalam bahasa Indonesia untuk epoch milidetik. */
fun Long.toDayDateLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    DAY_DATE.format(Instant.ofEpochMilli(this).atZone(zone))

/** "07.00" — jam:menit dengan titik sesuai ejaan Indonesia. */
fun Long.toTimeLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    TIME.format(Instant.ofEpochMilli(this).atZone(zone))

/** "07.00 WIB" — jam beserta singkatan zona waktu. */
fun Long.toTimeZoneLabel(zone: ZoneId = ZoneId.systemDefault()): String =
    TIME_ZONE.format(Instant.ofEpochMilli(this).atZone(zone))

/** "58,7" — angka desimal dengan koma (format Indonesia). */
fun Double.toDecimalLabel(digits: Int = 1): String = String.format(ID_LOCALE, "%.${digits}f", this)

const val HOUR_MILLIS = 60 * 60 * 1000L
const val DAY_MILLIS = 24 * HOUR_MILLIS
