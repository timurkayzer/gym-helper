package com.gymhelper.app.interval

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntervalSessionStateTest {

    // Squat 10s, rest 5s, Lunge 10s, round rest 20s, Squat 10s, rest 5s, Lunge 10s, done.
    private val phases = buildIntervalPhases(
        exercises = listOf(
            IntervalExercisePhaseInput("Squat", 10),
            IntervalExercisePhaseInput("Lunge", 10),
        ),
        restBetweenExercisesSeconds = 5,
        restBetweenRoundsSeconds = 20,
        rounds = 2,
    )
    private val total = 10 + 5 + 10 + 20 + 10 + 5 + 10

    private fun stateAt(index: Int, secondsRemaining: Int = phases[index].durationSeconds) =
        IntervalSessionState(
            phases = phases,
            currentPhaseIndex = index,
            secondsRemaining = secondsRemaining,
            isRunning = true,
            sessionStarted = true,
        )

    @Test
    fun `next exercise name during rest is the upcoming exercise`() {
        assertEquals("Lunge", stateAt(1).nextExerciseName)
        assertEquals("Squat", stateAt(3).nextExerciseName)
    }

    @Test
    fun `next exercise name is null after the last exercise`() {
        assertNull(stateAt(6).nextExerciseName)
        assertNull(stateAt(7).nextExerciseName)
    }

    @Test
    fun `total seconds sums every phase`() {
        assertEquals(total, stateAt(0).totalSeconds)
    }

    @Test
    fun `overall progress starts at zero`() {
        assertEquals(0f, stateAt(0).overallProgress, 0.0001f)
    }

    @Test
    fun `overall progress counts earlier phases and time spent in the current one`() {
        // Squat (10) + rest (5) done, 4s into Lunge.
        val state = stateAt(2, secondsRemaining = 6)
        assertEquals(19, state.elapsedSeconds)
        assertEquals(19f / total, state.overallProgress, 0.0001f)
    }

    @Test
    fun `overall progress is full when finished`() {
        assertEquals(1f, stateAt(phases.lastIndex).overallProgress, 0.0001f)
    }

    @Test
    fun `overall progress is zero for a session with no duration`() {
        val empty = IntervalSessionState(
            phases = listOf(IntervalPhase(IntervalPhaseKind.EXERCISE, "X", 0)),
        )
        assertEquals(0f, empty.overallProgress, 0.0001f)
    }

    @Test
    fun `phase fraction is remaining time over phase duration`() {
        assertEquals(1f, stateAt(0).phaseFraction, 0.0001f)
        assertEquals(0.5f, stateAt(0, secondsRemaining = 5).phaseFraction, 0.0001f)
        assertEquals(0f, stateAt(phases.lastIndex).phaseFraction, 0.0001f)
    }

    @Test
    fun `tick counts down within a phase`() {
        val next = stateAt(0, secondsRemaining = 7).ticked(0)
        assertEquals(0, next.currentPhaseIndex)
        assertEquals(6, next.secondsRemaining)
    }

    @Test
    fun `tick on the last second moves to the next phase`() {
        val next = stateAt(0, secondsRemaining = 1).ticked(0)
        assertEquals(1, next.currentPhaseIndex)
        assertEquals(5, next.secondsRemaining)
        assertTrue(next.isRunning)
    }

    @Test
    fun `advancing into the finished phase stops running`() {
        val next = stateAt(phases.lastIndex - 1).advancedToNextPhase(0)
        assertTrue(next.isFinished)
        assertFalse(next.isRunning)
        assertEquals(1f, next.overallProgress, 0.0001f)
    }

    @Test
    fun `advancing past the end stops without moving`() {
        val next = stateAt(phases.lastIndex).advancedToNextPhase(0)
        assertEquals(phases.lastIndex, next.currentPhaseIndex)
        assertFalse(next.isRunning)
    }

    @Test
    fun `stopping jumps to finished with a full progress bar`() {
        val stopped = stateAt(2, secondsRemaining = 3).copy(isPaused = true).stopped(0)
        assertTrue(stopped.isFinished)
        assertFalse(stopped.isRunning)
        assertFalse(stopped.isPaused)
        assertEquals(1f, stopped.overallProgress, 0.0001f)
    }

    @Test
    fun `skip and back blocking only apply to a started unfinished session`() {
        val notStarted = stateAt(0).copy(sessionStarted = false)
        assertFalse(notStarted.canSkipPhase)
        assertFalse(notStarted.blockNavigationBack)

        assertTrue(stateAt(1).canSkipPhase)
        assertTrue(stateAt(1).blockNavigationBack)

        assertFalse(stateAt(phases.lastIndex).canSkipPhase)
        assertFalse(stateAt(phases.lastIndex).blockNavigationBack)
    }

    @Test
    fun `rounds and exercises per round are counted from the phases`() {
        val state = stateAt(0)
        assertEquals(2, state.totalRounds)
        assertEquals(2, state.exercisesPerRound)
    }

    @Test
    fun `round and exercise numbers follow the current phase`() {
        // index → (round, exercise in round); a rest keeps the exercise just done.
        val expected = mapOf(0 to (1 to 1), 1 to (1 to 1), 2 to (1 to 2), 3 to (1 to 2), 4 to (2 to 1), 5 to (2 to 1), 6 to (2 to 2))
        expected.forEach { (index, numbers) ->
            val state = stateAt(index)
            assertEquals("round at $index", numbers.first, state.roundNumber)
            assertEquals("exercise at $index", numbers.second, state.exerciseNumberInRound)
        }
    }

    @Test
    fun `remaining seconds count the rest of the workout`() {
        assertEquals(total, stateAt(0).remainingSeconds)
        assertEquals(total - (10 + 5 + 6), stateAt(2, secondsRemaining = 4).remainingSeconds)
    }

    @Test
    fun `next phase is the following one but never the finish`() {
        assertEquals(IntervalPhaseKind.REST_BETWEEN_EXERCISES, stateAt(0).nextPhase?.kind)
        assertEquals(5, stateAt(0).nextPhase?.durationSeconds)
        assertEquals(IntervalPhaseKind.REST_BETWEEN_ROUNDS, stateAt(2).nextPhase?.kind)
        assertNull(stateAt(6).nextPhase)
    }

    @Test
    fun `a day without exercises has no rounds`() {
        val empty = IntervalSessionState(phases = buildIntervalPhases(emptyList(), 5, 20, 3))
        assertEquals(0, empty.totalRounds)
        assertEquals(0, empty.exercisesPerRound)
        assertEquals(0, empty.exerciseNumberInRound)
    }
}
