package com.gymhelper.app.interval

import org.junit.Assert.assertEquals
import org.junit.Test

class IntervalPhasesTest {

    private fun exercise(name: String, seconds: Int = 30) = IntervalExercisePhaseInput(name, seconds)

    @Test
    fun `no exercises gives a single finished phase`() {
        val phases = buildIntervalPhases(emptyList(), 10, 60, 3)
        assertEquals(1, phases.size)
        assertEquals(IntervalPhaseKind.FINISHED, phases.single().kind)
    }

    @Test
    fun `single round alternates exercise and rest and ends finished`() {
        val phases = buildIntervalPhases(
            listOf(exercise("Squat", 40), exercise("Push-up", 20)),
            restBetweenExercisesSeconds = 10,
            restBetweenRoundsSeconds = 60,
            rounds = 1,
        )
        assertEquals(
            listOf(
                IntervalPhase(IntervalPhaseKind.EXERCISE, "Squat", 40),
                IntervalPhase(IntervalPhaseKind.REST_BETWEEN_EXERCISES, "Rest", 10),
                IntervalPhase(IntervalPhaseKind.EXERCISE, "Push-up", 20),
                IntervalPhase(IntervalPhaseKind.FINISHED, "Done", 0),
            ),
            phases,
        )
    }

    @Test
    fun `round rest sits between rounds but not after the last one`() {
        val phases = buildIntervalPhases(
            listOf(exercise("A"), exercise("B")),
            restBetweenExercisesSeconds = 10,
            restBetweenRoundsSeconds = 60,
            rounds = 2,
        )
        assertEquals(
            listOf(
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.REST_BETWEEN_EXERCISES,
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.REST_BETWEEN_ROUNDS,
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.REST_BETWEEN_EXERCISES,
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.FINISHED,
            ),
            phases.map { it.kind },
        )
        assertEquals(60, phases[3].durationSeconds)
    }

    @Test
    fun `single exercise over several rounds only has round rests`() {
        val phases = buildIntervalPhases(listOf(exercise("Plank")), 10, 45, 3)
        assertEquals(
            listOf(
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.REST_BETWEEN_ROUNDS,
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.REST_BETWEEN_ROUNDS,
                IntervalPhaseKind.EXERCISE,
                IntervalPhaseKind.FINISHED,
            ),
            phases.map { it.kind },
        )
    }
}
