package com.gymhelper.app.history

import com.gymhelper.app.data.IntervalSession
import com.gymhelper.app.data.IntervalSessionPhase
import com.gymhelper.app.data.IntervalSessionSummary
import com.gymhelper.app.data.WeightSession
import com.gymhelper.app.data.WeightSessionSet
import com.gymhelper.app.data.WeightSessionSummary
import com.gymhelper.app.interval.IntervalPhaseKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryModelsTest {

    // ---------- Weight ----------

    private val weightSession = WeightSession(
        id = 9,
        dayId = 1,
        programName = "PPL",
        dayName = "Push",
        startedAtEpochMs = 1_000,
        completedAtEpochMs = 3_601_000,
    )

    private fun set(exerciseId: Long, name: String, position: Int, setNumber: Int, weight: Double) =
        WeightSessionSet(
            sessionId = 9,
            exerciseId = exerciseId,
            exerciseName = name,
            exercisePosition = position,
            reps = 8,
            setNumber = setNumber,
            weightKg = weight,
        )

    @Test
    fun `weight detail groups sets into exercise rows in workout order`() {
        val detail = buildWeightSessionDetail(
            weightSession,
            listOf(
                set(2, "Dips", 1, 1, 10.0),
                set(1, "Bench", 0, 2, 62.5),
                set(1, "Bench", 0, 1, 60.0),
                set(2, "Dips", 1, 2, 12.5),
                set(2, "Dips", 1, 3, 15.0),
            ),
            previousTops = emptyMap(),
        )
        assertEquals(listOf("Bench", "Dips"), detail.exercises.map { it.name })
        assertEquals(listOf(60.0, 62.5), detail.exercises[0].weightsBySet)
        assertEquals(3, detail.maxSets)
        assertEquals(5, detail.setCount)
        assertEquals(62.5, detail.exercises[0].topWeight, 0.0)
        assertEquals(3_600_000L, detail.durationMs)
    }

    @Test
    fun `missing sets leave gaps`() {
        val detail = buildWeightSessionDetail(
            weightSession,
            listOf(set(1, "Bench", 0, 1, 60.0), set(1, "Bench", 0, 3, 65.0)),
            emptyMap(),
        )
        assertEquals(listOf(60.0, null, 65.0), detail.exercises.single().weightsBySet)
    }

    @Test
    fun `top weight trend compares with last time`() {
        val sets = listOf(
            set(1, "Bench", 0, 1, 60.0),
            set(1, "Bench", 0, 2, 62.5),
            set(2, "Dips", 1, 1, 10.0),
            set(3, "Fly", 2, 1, 20.0),
            set(4, "Press", 3, 1, 30.0),
        )
        val detail = buildWeightSessionDetail(
            weightSession,
            sets,
            previousTops = mapOf(1L to 60.0, 2L to 15.0, 3L to 20.0),
        )
        val (bench, dips, fly, press) = detail.exercises
        assertEquals(WeightTrend.UP, bench.trend)
        assertEquals(2.5, bench.delta!!, 1e-9)
        assertEquals(WeightTrend.DOWN, dips.trend)
        assertEquals(-5.0, dips.delta!!, 1e-9)
        assertEquals(WeightTrend.SAME, fly.trend)
        assertEquals(WeightTrend.NONE, press.trend)
        assertNull(press.delta)
    }

    @Test
    fun `old sessions without names or start time still build`() {
        val detail = buildWeightSessionDetail(
            weightSession.copy(startedAtEpochMs = null),
            listOf(WeightSessionSet(sessionId = 9, exerciseId = 5, setNumber = 1, weightKg = 40.0)),
            emptyMap(),
        )
        assertEquals("Exercise", detail.exercises.single().name)
        assertNull(detail.exercises.single().reps)
        assertNull(detail.durationMs)
    }

    // ---------- Interval ----------

    private val intervalSession = IntervalSession(
        id = 3,
        dayId = 1,
        programName = "HIIT",
        dayName = "Monday",
        startedAtEpochMs = 0,
        completedAtEpochMs = 125_000,
        stoppedEarly = false,
    )

    private fun phase(position: Int, kind: IntervalPhaseKind, label: String, planned: Int, active: Int = planned, pausedMs: Long = 0, pauses: Int = 0) =
        IntervalSessionPhase(
            sessionId = 3,
            position = position,
            kind = kind.name,
            label = label,
            plannedSeconds = planned,
            activeSeconds = active,
            pausedMs = pausedMs,
            pauseCount = pauses,
        )

    @Test
    fun `interval detail numbers rounds and totals pauses`() {
        val detail = buildIntervalSessionDetail(
            intervalSession,
            listOf(
                phase(0, IntervalPhaseKind.EXERCISE, "Jump", 30, pausedMs = 4_000, pauses = 1),
                phase(1, IntervalPhaseKind.REST_BETWEEN_EXERCISES, "Rest", 10),
                phase(2, IntervalPhaseKind.EXERCISE, "Squat", 30, active = 20),
                phase(3, IntervalPhaseKind.REST_BETWEEN_ROUNDS, "Round rest", 60, pausedMs = 1_500, pauses = 2),
                phase(4, IntervalPhaseKind.EXERCISE, "Jump", 30),
            ),
        )
        assertEquals(listOf(1, 1, 1, 1, 2), detail.rows.map { it.round })
        assertEquals(2, detail.rounds)
        assertEquals(3, detail.exerciseCount)
        assertEquals(5_500L, detail.pausedMs)
        assertEquals(3, detail.pauseCount)
        assertEquals(125_000L, detail.totalMs)
        assertTrue(detail.rows[2].cutShort)
        assertFalse(detail.rows[0].cutShort)
        assertTrue(detail.rows[1].isRest)
        assertFalse(detail.rows[0].isRest)
    }

    @Test
    fun `interval rows follow saved position order`() {
        val detail = buildIntervalSessionDetail(
            intervalSession,
            listOf(
                phase(1, IntervalPhaseKind.EXERCISE, "Second", 10),
                phase(0, IntervalPhaseKind.EXERCISE, "First", 10),
            ),
        )
        assertEquals(listOf("First", "Second"), detail.rows.map { it.label })
    }

    // ---------- List ----------

    private fun weightSummary(id: Long, at: Long) = WeightSessionSummary(id, "P", "D", null, at, 1, 3)
    private fun intervalSummary(id: Long, at: Long) = IntervalSessionSummary(id, "P", "D", 0, at, false, 2, 0)

    @Test
    fun `history merges both kinds newest first`() {
        val merged = mergeHistory(
            weight = listOf(weightSummary(1, 100), weightSummary(2, 300)),
            interval = listOf(intervalSummary(1, 200)),
        )
        assertEquals(listOf(300L, 200L, 100L), merged.map { it.completedAtEpochMs })
        assertTrue(merged[1] is HistoryEntry.Interval)
    }

    @Test
    fun `history filters by kind`() {
        val weight = listOf(weightSummary(1, 100))
        val interval = listOf(intervalSummary(1, 200), intervalSummary(2, 50))
        assertEquals(1, mergeHistory(weight, interval, HistoryFilter.WEIGHT).size)
        val intervals = mergeHistory(weight, interval, HistoryFilter.INTERVAL)
        assertEquals(listOf(1L, 2L), intervals.map { it.id })
        assertTrue(intervals.all { it is HistoryEntry.Interval })
    }
}
