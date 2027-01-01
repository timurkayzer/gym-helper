package com.gymhelper.app.weight

import com.gymhelper.app.data.WeightExercise
import com.gymhelper.app.data.WeightSessionSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightSessionStateTest {

    private val bench = WeightExercise(id = 1, dayId = 1, name = "Bench", sets = 2, reps = 8, sortOrder = 0, lastWeightKg = 60.0)
    private val row = WeightExercise(id = 2, dayId = 1, name = "Row", sets = 1, reps = 10, sortOrder = 1, lastWeightKg = 42.5)

    private val start = WeightSessionUiState(
        dayId = 1,
        exercises = listOf(bench, row),
        weightInput = "60",
    )

    private fun WeightSessionUiState.complete(id: Long = 1) = requireNotNull(withCompletedSet(id))

    @Test
    fun `completing a set that is not the last moves to the next set`() {
        val next = start.complete()
        assertEquals(0, next.exerciseIndex)
        assertEquals(2, next.setNumber)
        assertEquals(
            listOf(
                WeightSessionSet(
                    sessionId = 0,
                    exerciseId = 1,
                    exerciseName = "Bench",
                    exercisePosition = 0,
                    reps = 8,
                    setNumber = 1,
                    weightKg = 60.0,
                ),
            ),
            next.loggedSets,
        )
        assertFalse(next.finished)
    }

    @Test
    fun `completing the last set moves to the next exercise and prefills its last weight`() {
        val next = start.complete(1).complete(2)
        assertEquals(1, next.exerciseIndex)
        assertEquals(1, next.setNumber)
        assertEquals("42.5", next.weightInput)
        assertEquals(2, next.loggedSets.size)
    }

    @Test
    fun `sets of the second exercise record its name and position`() {
        val onRow = start.complete(1).complete(2).copy(weightInput = "45")
        val set = onRow.complete(3).loggedSets.last()
        assertEquals("Row", set.exerciseName)
        assertEquals(1, set.exercisePosition)
        assertEquals(10, set.reps)
    }

    @Test
    fun `completing the final set finishes the workout`() {
        val done = start.complete(1).complete(2).complete(3)
        assertTrue(done.finished)
        assertEquals(3, done.loggedSets.size)
        assertEquals(1f, done.progress, 0.0001f)
    }

    @Test
    fun `nothing more can be logged once finished`() {
        val done = start.complete(1).complete(2).complete(3)
        assertNull(done.withCompletedSet(4))
    }

    @Test
    fun `invalid or negative weight is rejected`() {
        assertNull(start.copy(weightInput = "").withCompletedSet(1))
        assertNull(start.copy(weightInput = "abc").withCompletedSet(1))
        assertNull(start.copy(weightInput = "-5").withCompletedSet(1))
    }

    @Test
    fun `comma decimal separator is accepted`() {
        val next = start.copy(weightInput = "62,5").complete()
        assertEquals(62.5, next.loggedSets.single().weightKg, 0.0)
    }

    @Test
    fun `saved indicator describes the set just logged`() {
        val next = start.copy(weightInput = "65").complete(id = 7)
        assertEquals(SavedSetInfo(id = 7, setNumber = 1, weightKg = 65.0), next.lastSaved)
    }

    @Test
    fun `saved indicator is set when moving to the next exercise and when finishing`() {
        val afterExercise = start.complete(1).complete(2)
        assertEquals(2L, afterExercise.lastSaved?.id)
        val done = afterExercise.complete(3)
        assertEquals(3L, done.lastSaved?.id)
    }

    @Test
    fun `clearing the saved indicator only clears a matching id`() {
        val saved = start.complete(id = 5)
        assertSame(saved, saved.withoutSavedIndicator(4))
        assertNull(saved.withoutSavedIndicator(5).lastSaved)
    }

    @Test
    fun `last set of an exercise is detected`() {
        assertFalse(start.isLastSetOfExercise)
        assertTrue(start.complete().isLastSetOfExercise)
    }

    @Test
    fun `next exercise is shown until the final exercise`() {
        assertEquals(row, start.nextExercise)
        val onRow = start.complete(1).complete(2)
        assertTrue(onRow.isLastSetOfExercise)
        assertNull(onRow.nextExercise)
    }

    @Test
    fun `progress counts logged sets over all sets`() {
        assertEquals(3, start.totalSets)
        assertEquals(0f, start.progress, 0.0001f)
        assertEquals(1f / 3, start.complete().progress, 0.0001f)
        assertEquals(0f, WeightSessionUiState().progress, 0.0001f)
    }

    @Test
    fun `last weights keep the highest numbered set per exercise`() {
        val sets = listOf(
            WeightSessionSet(sessionId = 0, exerciseId = 1, setNumber = 1, weightKg = 60.0),
            WeightSessionSet(sessionId = 0, exerciseId = 1, setNumber = 2, weightKg = 65.0),
            WeightSessionSet(sessionId = 0, exerciseId = 2, setNumber = 1, weightKg = 40.0),
        )
        assertEquals(mapOf(1L to 65.0, 2L to 40.0), lastWeightsByExercise(sets))
    }

    @Test
    fun `format weight drops trailing zero decimals`() {
        assertEquals("", formatWeight(null))
        assertEquals("60", formatWeight(60.0))
        assertEquals("42.5", formatWeight(42.5))
    }

    @Test
    fun `current exercise is null for an empty day`() {
        assertNull(WeightSessionUiState().currentExercise)
        assertNotNull(start.currentExercise)
    }

    @Test
    fun `weights typed in pounds are logged in kilograms`() {
        val lb = start.copy(weightUnit = com.gymhelper.app.settings.WeightUnit.LB, weightInput = "135")
        val next = lb.complete()
        assertEquals(135 * com.gymhelper.app.util.WeightUnits.KG_PER_LB, next.loggedSets.single().weightKg, 1e-9)
    }

    @Test
    fun `the next exercise is prefilled in the chosen unit`() {
        val lb = start.copy(weightUnit = com.gymhelper.app.settings.WeightUnit.LB, weightInput = "135")
        val next = lb.complete().complete()
        assertEquals("Row", next.currentExercise?.name)
        assertEquals("93.7", next.weightInput) // 42.5 kg
    }

    @Test
    fun `the stepper adds one step of the unit and never goes below zero`() {
        assertEquals("62.5", start.withWeightStepped(1).weightInput)
        assertEquals("55", start.withWeightStepped(-2).weightInput)
        assertEquals("0", start.copy(weightInput = "1").withWeightStepped(-1).weightInput)
        assertEquals("2.5", start.copy(weightInput = "").withWeightStepped(1).weightInput)
        val lb = start.copy(weightUnit = com.gymhelper.app.settings.WeightUnit.LB, weightInput = "135")
        assertEquals("140", lb.withWeightStepped(1).weightInput)
        assertEquals("62.5", start.copy(weightInput = "60,0").withWeightStepped(1).weightInput)
    }
}
