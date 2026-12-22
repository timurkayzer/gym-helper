package com.gymhelper.app.interval

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What gets recorded for history as an interval workout runs. */
class IntervalRecordingTest {

    // Jump 3s, rest 2s, Squat 3s, done.
    private val phases = buildIntervalPhases(
        exercises = listOf(
            IntervalExercisePhaseInput("Jump", 3),
            IntervalExercisePhaseInput("Squat", 3),
        ),
        restBetweenExercisesSeconds = 2,
        restBetweenRoundsSeconds = 0,
        rounds = 1,
    )

    private val ready = IntervalSessionState(phases = phases, secondsRemaining = phases.first().durationSeconds)

    /** Ticks [times] seconds, starting at [fromMs]. */
    private fun IntervalSessionState.tick(times: Int, fromMs: Long): IntervalSessionState =
        (1..times).fold(this) { state, i -> state.ticked(fromMs + i * 1000L) }

    @Test
    fun `starting records the start time once`() {
        val started = ready.started(1_000)
        assertEquals(1_000L, started.startedAtMs)
        assertTrue(started.isRunning)
        assertEquals(1_000L, started.started(5_000).startedAtMs)
    }

    @Test
    fun `a full run records every phase at its planned time`() {
        val done = ready.started(0).tick(times = 8, fromMs = 0)
        assertTrue(done.isFinished)
        assertFalse(done.stoppedEarly)
        assertEquals(8_000L, done.endedAtMs)
        assertEquals(
            listOf(
                IntervalPhaseRecord(IntervalPhaseKind.EXERCISE, "Jump", 3, 3, 0, 0),
                IntervalPhaseRecord(IntervalPhaseKind.REST_BETWEEN_EXERCISES, "Rest", 2, 2, 0, 0),
                IntervalPhaseRecord(IntervalPhaseKind.EXERCISE, "Squat", 3, 3, 0, 0),
            ),
            done.records,
        )
    }

    @Test
    fun `pauses are added to the phase they happened in`() {
        val state = ready.started(0)
            .tick(times = 1, fromMs = 0) // 1s into Jump
            .paused(1_000)
            .resumed(11_000) // 10s pause
            .paused(12_000)
            .resumed(14_500) // 2.5s pause
            .tick(times = 2, fromMs = 14_500) // Jump ends
        val jump = state.records.single()
        assertEquals(12_500L, jump.pausedMs)
        assertEquals(2, jump.pauseCount)
        assertEquals(3, jump.activeSeconds)
        assertEquals(0L, state.phasePausedMs)
        assertEquals(0, state.phasePauseCount)
    }

    @Test
    fun `pausing twice in a row counts once`() {
        val state = ready.started(0).paused(1_000).paused(2_000)
        assertEquals(1, state.phasePauseCount)
        assertEquals(1_000L, state.pausedAtMs)
    }

    @Test
    fun `skipping records only the time actually spent`() {
        val state = ready.started(0)
            .tick(times = 1, fromMs = 0) // 2s left of Jump
            .skipped(1_500)
        assertEquals(1, state.records.single().activeSeconds)
        assertEquals(3, state.records.single().plannedSeconds)
        assertEquals(IntervalPhaseKind.REST_BETWEEN_EXERCISES, state.currentPhase?.kind)
    }

    @Test
    fun `skipping while paused closes the pause and carries on`() {
        val state = ready.started(0).paused(500).skipped(4_500)
        assertEquals(4_000L, state.records.single().pausedMs)
        assertFalse(state.isPaused)
        assertTrue(state.isRunning)
        assertNull(state.pausedAtMs)
    }

    @Test
    fun `stopping records the partial phase and marks the workout stopped early`() {
        val stopped = ready.started(0)
            .tick(times = 4, fromMs = 0) // Jump done, 1s into rest
            .paused(4_000)
            .stopped(6_000)
        assertTrue(stopped.isFinished)
        assertTrue(stopped.stoppedEarly)
        assertEquals(6_000L, stopped.endedAtMs)
        assertEquals(2, stopped.records.size)
        val rest = stopped.records.last()
        assertEquals(1, rest.activeSeconds)
        assertEquals(2_000L, rest.pausedMs)
    }

    @Test
    fun `stopping before starting records nothing`() {
        val stopped = ready.stopped(1_000)
        assertFalse(stopped.stoppedEarly)
        assertTrue(stopped.records.isEmpty())
    }

    @Test
    fun `zero second rests are not recorded`() {
        val noRest = buildIntervalPhases(
            listOf(IntervalExercisePhaseInput("A", 1), IntervalExercisePhaseInput("B", 1)),
            restBetweenExercisesSeconds = 0,
            restBetweenRoundsSeconds = 0,
            rounds = 1,
        )
        val done = IntervalSessionState(phases = noRest, secondsRemaining = 1)
            .started(0)
            .tick(times = 3, fromMs = 0)
        assertTrue(done.isFinished)
        assertEquals(listOf("A", "B"), done.records.map { it.label })
    }

    @Test
    fun `records convert to saved phases in order`() {
        val done = ready.started(0).tick(times = 8, fromMs = 0)
        val saved = done.records.toSessionPhases()
        assertEquals(listOf(0, 1, 2), saved.map { it.position })
        assertEquals(listOf("EXERCISE", "REST_BETWEEN_EXERCISES", "EXERCISE"), saved.map { it.kind })
    }
}
