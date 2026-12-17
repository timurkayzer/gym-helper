package com.gymhelper.app.util

import com.gymhelper.app.data.IntervalDay
import com.gymhelper.app.data.IntervalExercise
import com.gymhelper.app.data.WeightDay
import com.gymhelper.app.data.WeightExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ListFormatTest {

    @Test
    fun `weight day is formatted as name then one line per exercise`() {
        val text = ListCopyFormatter.formatWeightDay(
            WeightDay(programId = 1, name = " Push "),
            listOf(
                WeightExercise(dayId = 1, name = "Bench", sets = 4, reps = 8, sortOrder = 0),
                WeightExercise(dayId = 1, name = "Dips", sets = 3, reps = 12, sortOrder = 1),
            ),
        )
        assertEquals("Push\nBench — 4 sets × 8 reps\nDips — 3 sets × 12 reps", text)
    }

    @Test
    fun `interval day header holds settings and custom durations are kept`() {
        val text = ListCopyFormatter.formatIntervalDay(
            IntervalDay(programId = 1, name = "HIIT", roundSeconds = 40, restBetweenExercisesSeconds = 15, restBetweenRoundsSeconds = 90, rounds = 4),
            listOf(
                IntervalExercise(dayId = 1, name = "Burpees", sortOrder = 0),
                IntervalExercise(dayId = 1, name = "Plank", sortOrder = 1, durationSeconds = 60),
            ),
        )
        assertEquals(
            "HIIT (4 rounds, 40s work, 15s between exercises, 90s between rounds)\nBurpees\nPlank (60s)",
            text,
        )
    }

    @Test
    fun `weight days round trip through copy and import`() {
        val text = ListCopyFormatter.formatWeightDay(
            WeightDay(programId = 1, name = "Pull"),
            listOf(WeightExercise(dayId = 1, name = "Row", sets = 5, reps = 5, sortOrder = 0)),
        )
        assertEquals(
            listOf(ParsedWeightDay("Pull", listOf(ParsedWeightExercise("Row", 5, 5)))),
            ListImportParser.parseWeightDays(text),
        )
    }

    @Test
    fun `interval days round trip through copy and import`() {
        val text = ListCopyFormatter.formatIntervalDay(
            IntervalDay(programId = 1, name = "Core", roundSeconds = 30, restBetweenExercisesSeconds = 10, restBetweenRoundsSeconds = 60, rounds = 3),
            listOf(
                IntervalExercise(dayId = 1, name = "Crunch", sortOrder = 0),
                IntervalExercise(dayId = 1, name = "Plank", sortOrder = 1, durationSeconds = 45),
            ),
        )
        assertEquals(
            listOf(
                ParsedIntervalDay(
                    name = "Core",
                    rounds = 3,
                    roundSeconds = 30,
                    restBetweenExercisesSeconds = 10,
                    restBetweenRoundsSeconds = 60,
                    exercises = listOf(
                        ParsedIntervalExercise("Crunch", null),
                        ParsedIntervalExercise("Plank", 45),
                    ),
                ),
            ),
            ListImportParser.parseIntervalDays(text),
        )
    }

    @Test
    fun `several weight days are split by blank lines`() {
        val days = ListImportParser.parseWeightDays(
            """
            Day A
            Squat - 3 sets x 5 reps


            Day B
            Deadlift — 1 set × 5 reps
            """.trimIndent(),
        )
        assertEquals(listOf("Day A", "Day B"), days.map { it.name })
        assertEquals(ParsedWeightExercise("Squat", 3, 5), days[0].exercises.single())
        assertEquals(ParsedWeightExercise("Deadlift", 1, 5), days[1].exercises.single())
    }

    @Test
    fun `unrecognised weight lines default to 3 sets of 10`() {
        val day = ListImportParser.parseWeightDays("Legs\nLeg press").single()
        assertEquals(ParsedWeightExercise("Leg press", 3, 10), day.exercises.single())
    }

    @Test
    fun `zero sets or reps are raised to one`() {
        val day = ListImportParser.parseWeightDays("X\nCurl — 0 sets × 0 reps").single()
        assertEquals(ParsedWeightExercise("Curl", 1, 1), day.exercises.single())
    }

    @Test
    fun `interval header without settings keeps the whole line as name`() {
        val day = ListImportParser.parseIntervalDays("Morning\nJumping jacks").single()
        assertEquals("Morning", day.name)
        assertNull(day.rounds)
        assertNull(day.roundSeconds)
        assertEquals(listOf(ParsedIntervalExercise("Jumping jacks", null)), day.exercises)
    }

    @Test
    fun `empty text gives no days`() {
        assertEquals(emptyList<ParsedWeightDay>(), ListImportParser.parseWeightDays("  \n\n "))
        assertEquals(emptyList<ParsedIntervalDay>(), ListImportParser.parseIntervalDays(""))
    }
}
