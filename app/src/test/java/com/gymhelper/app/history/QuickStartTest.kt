package com.gymhelper.app.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickStartTest {

    private val days = listOf(10L, 20L, 30L)

    @Test
    fun `offers the day after the last one`() {
        assertEquals(20L, nextDayAfter(days, 10L))
        assertEquals(30L, nextDayAfter(days, 20L))
    }

    @Test
    fun `wraps around after the last day`() {
        assertEquals(10L, nextDayAfter(days, 30L))
    }

    @Test
    fun `a single day is offered again`() {
        assertEquals(10L, nextDayAfter(listOf(10L), 10L))
    }

    @Test
    fun `falls back to the first day when the last one is gone`() {
        assertEquals(10L, nextDayAfter(days, 99L))
    }

    @Test
    fun `nothing to offer without days`() {
        assertNull(nextDayAfter(emptyList(), 10L))
    }

    @Test
    fun `histories are merged newest first`() {
        val merged = mergeTrainedDays(
            interval = listOf(TrainedDay(TrainingKind.INTERVAL, 1, "Boxing", 300), TrainedDay(TrainingKind.INTERVAL, 2, "Circle", 100)),
            weight = listOf(TrainedDay(TrainingKind.WEIGHT, 5, "Push", 200)),
        )
        assertEquals(listOf("Boxing", "Push", "Circle"), merged.map { it.dayName })
    }
}
