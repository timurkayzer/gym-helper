package com.gymhelper.app.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Locale

class DateTimeFormatTest {

    private val at = LocalDateTime.of(2026, 12, 18, 18, 32).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun `date and time are formatted in the given zone and locale`() {
        assertEquals("Fri, 18 Dec 2026 · 18:32", formatDateTime(at, ZoneOffset.UTC, Locale.UK))
        assertEquals("Friday, 18 December 2026", formatLongDate(at, ZoneOffset.UTC, Locale.UK))
        assertEquals("20:32", formatTimeOfDay(at, ZoneOffset.ofHours(2)))
    }

    @Test
    fun `dates follow the app language`() {
        assertEquals("18 Dec", formatShortDate(at, ZoneOffset.UTC, Locale.UK))
        assertEquals("18. Dez.", formatShortDate(at, ZoneOffset.UTC, Locale.GERMANY))
        assertEquals("Freitag, 18 Dezember 2026", formatLongDate(at, ZoneOffset.UTC, Locale.GERMANY))
        assertEquals("пятница, 18 декабря 2026", formatLongDate(at, ZoneOffset.UTC, Locale.forLanguageTag("ru")))
    }

    @Test
    fun `durations use minutes and seconds, or hours from one hour`() {
        assertEquals("0:00", formatDurationMs(0))
        assertEquals("0:01", formatDurationMs(600))
        assertEquals("1:05", formatDurationMs(65_000))
        assertEquals("59:59", formatDurationMs(3_599_000))
        assertEquals("1:00:00", formatDurationMs(3_600_000))
        assertEquals("1:02:03", formatDurationMs(3_723_000))
        assertEquals("0:00", formatDurationMs(-5_000))
    }

    @Test
    fun `weight deltas are signed and tidy`() {
        assertEquals("+2.5", formatWeightDelta(2.5))
        assertEquals("−5", formatWeightDelta(-5.0))
        assertEquals("+0.1", formatWeightDelta(62.6 - 62.5))
        assertEquals("±0", formatWeightDelta(0.0))
    }
}
