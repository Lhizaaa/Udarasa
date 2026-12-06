package com.udarasa.app.ui.components

import com.udarasa.app.domain.model.ActivityWindow
import com.udarasa.app.util.toLocalDate
import com.udarasa.app.util.toTimeLabel
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Format jendela aktivitas untuk UI & notifikasi: rentang jam lokal ("07.00–09.00") dan selisih hari terhadap
 * `now` (0 = hari ini, 1 = besok) agar label "Besok" bisa ditambahkan.
 */
object ActivityWindowFormatter {

    fun timeRange(window: ActivityWindow, zoneId: ZoneId = ZoneId.systemDefault()): String =
        "${window.startAt.toTimeLabel(zoneId)}–${window.endAt.toTimeLabel(zoneId)}"

    fun dayOffset(window: ActivityWindow, now: Long, zoneId: ZoneId = ZoneId.systemDefault()): Int =
        ChronoUnit.DAYS.between(now.toLocalDate(zoneId), window.startAt.toLocalDate(zoneId)).toInt()
}
