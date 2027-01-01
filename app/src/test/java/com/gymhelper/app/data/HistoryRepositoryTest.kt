package com.gymhelper.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Saving workouts and reading them back for the history screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HistoryRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: GymRepository

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GymRepository(db.intervalDao(), db.weightDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun saveWeight(at: Long, vararg sets: Triple<Long, Int, Double>): Long =
        repository.saveWeightSession(
            WeightSession(dayId = 1, programName = "PPL", dayName = "Push", startedAtEpochMs = at - 100, completedAtEpochMs = at),
            sets.map { (exerciseId, setNumber, weight) ->
                WeightSessionSet(
                    sessionId = 0,
                    exerciseId = exerciseId,
                    exerciseName = "Exercise $exerciseId",
                    setNumber = setNumber,
                    weightKg = weight,
                )
            },
            exerciseLastWeights = emptyMap(),
        )

    @Test
    fun `previous top weight comes from the latest earlier workout with that exercise`() = runBlocking {
        saveWeight(1000, Triple(1, 1, 50.0), Triple(1, 2, 55.0))
        saveWeight(2000, Triple(1, 1, 60.0), Triple(2, 1, 20.0))
        saveWeight(3000, Triple(2, 1, 22.5))
        val latestId = saveWeight(4000, Triple(1, 1, 57.5), Triple(2, 1, 25.0))

        val latest = repository.getWeightSession(latestId)!!
        val tops = repository.previousTopWeights(latest, repository.getWeightSessionSets(latestId))
        // Exercise 1 was last done at 2000 (top 60), exercise 2 at 3000 (top 22.5).
        assertEquals(mapOf(1L to 60.0, 2L to 22.5), tops)
    }

    @Test
    fun `first workout has no previous weights`() = runBlocking {
        val id = saveWeight(1000, Triple(1, 1, 50.0))
        val session = repository.getWeightSession(id)!!
        assertTrue(repository.previousTopWeights(session, repository.getWeightSessionSets(id)).isEmpty())
    }

    @Test
    fun `workouts in the same millisecond are ordered by id`() = runBlocking {
        saveWeight(1000, Triple(1, 1, 50.0))
        val second = saveWeight(1000, Triple(1, 1, 52.5))
        val session = repository.getWeightSession(second)!!
        assertEquals(mapOf(1L to 50.0), repository.previousTopWeights(session, repository.getWeightSessionSets(second)))
    }

    @Test
    fun `interval workouts are summarised for the history list`() = runBlocking {
        val id = repository.saveIntervalSession(
            IntervalSession(dayId = 5, programName = "HIIT", dayName = "Mon", startedAtEpochMs = 0, completedAtEpochMs = 90_000, stoppedEarly = true),
            listOf(
                IntervalSessionPhase(sessionId = 0, position = 0, kind = "EXERCISE", label = "Jump", plannedSeconds = 30, activeSeconds = 30, pausedMs = 4_000, pauseCount = 1),
                IntervalSessionPhase(sessionId = 0, position = 1, kind = "REST_BETWEEN_EXERCISES", label = "Rest", plannedSeconds = 10, activeSeconds = 10, pausedMs = 1_000, pauseCount = 1),
                IntervalSessionPhase(sessionId = 0, position = 2, kind = "EXERCISE", label = "Squat", plannedSeconds = 30, activeSeconds = 12, pausedMs = 0, pauseCount = 0),
            ),
        )
        val summary = repository.observeIntervalSessionSummaries().first().single()
        assertEquals(id, summary.id)
        assertEquals(2, summary.exerciseCount)
        assertEquals(5_000L, summary.pausedMs)
        assertTrue(summary.stoppedEarly)
        assertEquals(listOf("Jump", "Rest", "Squat"), repository.getIntervalSessionPhases(id).map { it.label })
    }

    @Test
    fun `deleting a program keeps its interval and weight history`() = runBlocking {
        val weightProgram = repository.createWeightProgram("PPL")
        val weightDay = repository.createWeightDay(weightProgram, "Push")
        val exercise = repository.addWeightExercise(weightDay, "Bench", 3, 8, 0)
        val weightId = repository.saveWeightSession(
            WeightSession(dayId = weightDay, programName = "PPL", dayName = "Push", completedAtEpochMs = 1),
            listOf(WeightSessionSet(sessionId = 0, exerciseId = exercise, exerciseName = "Bench", setNumber = 1, weightKg = 60.0)),
            mapOf(exercise to 60.0),
        )
        val intervalProgram = repository.createIntervalProgram("HIIT")
        val intervalDay = repository.createIntervalDay(intervalProgram, "Mon")
        val intervalId = repository.saveIntervalSession(
            IntervalSession(dayId = intervalDay, programName = "HIIT", dayName = "Mon", startedAtEpochMs = 0, completedAtEpochMs = 1, stoppedEarly = false),
            emptyList(),
        )

        repository.deleteWeightProgram(weightProgram)
        repository.deleteIntervalProgram(intervalProgram)

        assertNotNull(repository.getWeightSession(weightId))
        assertEquals("Bench", repository.getWeightSessionSets(weightId).single().exerciseName)
        assertNotNull(repository.getIntervalSession(intervalId))
    }

    @Test
    fun `program summaries list days in order and the last workout`() = runBlocking {
        val program = repository.createWeightProgram("Low volume")
        val push = repository.createWeightDay(program, "Push")
        val pull = repository.createWeightDay(program, "Pull")
        repository.createWeightProgram("Empty")
        repository.reorderWeightDays(listOf(repository.getWeightDay(pull)!!, repository.getWeightDay(push)!!))
        repository.saveWeightSession(WeightSession(dayId = push, completedAtEpochMs = 1_000), emptyList(), emptyMap())
        repository.saveWeightSession(WeightSession(dayId = pull, completedAtEpochMs = 5_000), emptyList(), emptyMap())
        // A workout of another program's day must not count.
        repository.saveWeightSession(WeightSession(dayId = 999, completedAtEpochMs = 9_000), emptyList(), emptyMap())

        val summaries = repository.observeWeightProgramSummaries().first()
        assertEquals(listOf("Empty", "Low volume"), summaries.map { it.name })
        val empty = summaries[0]
        assertEquals(0, empty.dayCount)
        assertTrue(empty.dayNameList.isEmpty())
        assertEquals(null, empty.lastTrainedAtEpochMs)
        val lowVolume = summaries[1]
        assertEquals(2, lowVolume.dayCount)
        assertEquals(listOf("Pull", "Push"), lowVolume.dayNameList)
        assertEquals(5_000L, lowVolume.lastTrainedAtEpochMs)
    }

    @Test
    fun `interval program summaries and exercises per program`() = runBlocking {
        val program = repository.createIntervalProgram("Boxing")
        val day = repository.createIntervalDay(program, "Bag work")
        val other = repository.createIntervalDay(repository.createIntervalProgram("Other"), "Legs")
        repository.addIntervalExercise(day, "Jab", 0, null)
        repository.addIntervalExercise(day, "Hook", 1, 120)
        repository.addIntervalExercise(other, "Squat", 0, null)
        repository.saveIntervalSession(
            IntervalSession(dayId = day, programName = "Boxing", dayName = "Bag work", startedAtEpochMs = 0, completedAtEpochMs = 7_000, stoppedEarly = false),
            emptyList(),
        )

        val boxing = repository.observeIntervalProgramSummaries().first().first { it.id == program }
        assertEquals(listOf("Bag work"), boxing.dayNameList)
        assertEquals(7_000L, boxing.lastTrainedAtEpochMs)
        assertEquals(listOf("Jab", "Hook"), repository.observeIntervalProgramExercises(program).first().map { it.name })
        val summary = repository.observeIntervalSessionSummaries().first().single()
        assertEquals(day, summary.dayId)
    }

    @Test
    fun `weight history summaries carry the day for quick start`() = runBlocking {
        val day = repository.createWeightDay(repository.createWeightProgram("PPL"), "Legs")
        repository.saveWeightSession(WeightSession(dayId = day, completedAtEpochMs = 1), emptyList(), emptyMap())
        assertEquals(day, repository.observeWeightSessionSummaries().first().single().dayId)
    }
}
