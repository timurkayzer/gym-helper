package com.gymhelper.app.util

import com.gymhelper.app.weight.formatWeight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/** E.g. "Thu, 18 Dec 2026 · 18:32". */
fun formatDateTime(
    epochMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern("EEE, d MMM yyyy · HH:mm", locale)
    .format(Instant.ofEpochMilli(epochMs).atZone(zone))

/** E.g. "Thursday, 18 December 2026". */
fun formatLongDate(
    epochMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    .format(Instant.ofEpochMilli(epochMs).atZone(zone))

/** E.g. "23 Dec" (in German "23. Dez."). */
fun formatShortDate(
    epochMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern(if (locale.language == "de") "d. MMM" else "d MMM", locale)
    .format(Instant.ofEpochMilli(epochMs).atZone(zone))

/** E.g. "18:32". */
fun formatTimeOfDay(
    epochMs: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): String = DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(epochMs).atZone(zone))

/** Milliseconds as "m:ss", or "h:mm:ss" from one hour, rounded to the nearest second. */
fun formatDurationMs(ms: Long): String {
    val totalSeconds = ((ms.coerceAtLeast(0) + 500) / 1000).toInt()
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, (totalSeconds % 3600) / 60, totalSeconds % 60)
    } else {
        formatSecondsAsMmSs(totalSeconds)
    }
}

/** A signed weight difference, e.g. "+2.5" or "−5". */
fun formatWeightDelta(delta: Double): String {
    val sign = when {
        delta > 0 -> "+"
        delta < 0 -> "−"
        else -> "±"
    }
    return sign + formatWeight(roundWeight(abs(delta)))
}

/** Rounds away floating-point noise such as 2.4999999 from subtraction. */
private fun roundWeight(value: Double): Double = Math.round(value * 1000.0) / 1000.0
