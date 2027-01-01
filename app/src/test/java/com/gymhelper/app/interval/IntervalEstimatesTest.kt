package com.gymhelper.app.interval

import com.gymhelper.app.data.IntervalDay
import com.gymhelper.app.data.IntervalExercise
import org.junit.Assert.assertEquals
import org.junit.Test

class IntervalEstimatesTest {

    private val day = IntervalDay(
        id = 1,
        programId = 1,
        name = "Boxing",
        roundSeconds = 180,
        restBetweenExercisesSeconds = 45,
        restBetweenRoundsSeconds = 60,
        rounds = 2,
    )
    private val exercises = listOf(
        IntervalExercise(id = 1, dayId = 1, name = "Jab", sortOrder = 0),
        IntervalExercise(id = 2, dayId = 1, name = "Hook", sortOrder = 1, durationSeconds = 120),
    )

    @Test
    fun `estimate uses custom durations, rests and round rests`() {
        // Per round: 180 + 45 + 120 = 345; two rounds plus one round rest.
        assertEquals(345 * 2 + 60, estimateIntervalSeconds(day, exercises))
    }

    @Test
    fun `a day without exercises takes no time`() {
        assertEquals(0, estimateIntervalSeconds(day, emptyList()))
        assertEquals(0, estimateMinutes(0))
    }

    @Test
    fun `minutes are rounded and at least one`() {
        assertEquals(1, estimateMinutes(10))
        assertEquals(1, estimateMinutes(89))
        assertEquals(2, estimateMinutes(90))
        assertEquals(13, estimateMinutes(750))
    }

    @Test
    fun `phases match the session's phases`() {
        val phases = day.toPhases(exercises)
        assertEquals(listOf("Jab", "Rest", "Hook", "Round rest", "Jab", "Rest", "Hook", "Done"), phases.map { it.label })
        assertEquals(120, phases[2].durationSeconds)
    }
}
