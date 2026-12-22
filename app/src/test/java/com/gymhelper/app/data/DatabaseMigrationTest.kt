package com.gymhelper.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Builds a real version 3 database from the committed schema, fills it with data,
 * upgrades it with the app's migrations and checks nothing was lost. Room itself
 * checks on open that the upgraded tables match the current entities exactly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "migration-test.db"
    private var db: AppDatabase? = null

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        db?.close()
        context.deleteDatabase(dbName)
    }

    /** Creates the database exactly as Room created version [version], from the exported schema. */
    private fun createDatabaseFromSchema(version: Int, fill: SQLiteDatabase.() -> Unit) {
        val schema = JSONObject(
            File("schemas/com.gymhelper.app.data.AppDatabase/$version.json").readText(),
        ).getJSONObject("database")
        val file = context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { sqlite ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                sqlite.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    sqlite.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) sqlite.execSQL(setup.getString(i))
            sqlite.version = version
            sqlite.fill()
        }
    }

    private fun openMigrated(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
            .also { db = it }

    private fun SQLiteDatabase.fillVersion3() {
        execSQL("INSERT INTO weight_programs (id, name) VALUES (1, 'PPL')")
        execSQL("INSERT INTO weight_days (id, programId, name, sortOrder) VALUES (10, 1, 'Push', 0)")
        execSQL(
            "INSERT INTO weight_exercises (id, dayId, name, sets, reps, sortOrder, lastWeightKg) " +
                "VALUES (100, 10, 'Bench', 2, 8, 0, 62.5), (101, 10, 'Dips', 1, 12, 1, NULL)",
        )
        execSQL("INSERT INTO weight_sessions (id, dayId, completedAtEpochMs) VALUES (1, 10, 1000), (2, 10, 2000)")
        execSQL(
            "INSERT INTO weight_session_sets (id, sessionId, exerciseId, setNumber, weightKg) VALUES " +
                "(1, 1, 100, 1, 60.0), (2, 1, 100, 2, 60.0), (3, 1, 101, 1, 10.0), " +
                "(4, 2, 100, 1, 60.0), (5, 2, 100, 2, 62.5)",
        )
        execSQL("INSERT INTO interval_programs (id, name) VALUES (1, 'HIIT')")
        execSQL(
            "INSERT INTO interval_days (id, programId, name, roundSeconds, restBetweenExercisesSeconds, " +
                "restBetweenRoundsSeconds, rounds, sortOrder) VALUES (20, 1, 'Monday', 40, 15, 90, 4, 0)",
        )
        execSQL(
            "INSERT INTO interval_exercises (id, dayId, name, sortOrder, durationSeconds) " +
                "VALUES (200, 20, 'Burpees', 0, NULL), (201, 20, 'Plank', 1, 60)",
        )
    }

    @Test
    fun `upgrade from 3 keeps programs, days and exercises`() = runBlocking {
        createDatabaseFromSchema(3) { fillVersion3() }
        val database = openMigrated()

        assertEquals(listOf("PPL"), database.weightDao().observePrograms().first().map { it.name })
        val bench = database.weightDao().getExercise(100)
        assertEquals(62.5, bench?.lastWeightKg)
        assertEquals(listOf("Bench", "Dips"), database.weightDao().getExercises(10).map { it.name })

        val day = database.intervalDao().getDay(20)
        assertEquals(IntervalDay(20, 1, "Monday", 40, 15, 90, 4, 0), day)
        assertEquals(listOf(null, 60), database.intervalDao().getExercises(20).map { it.durationSeconds })
    }

    @Test
    fun `upgrade from 3 keeps weight workouts and fills in their names`() = runBlocking {
        createDatabaseFromSchema(3) { fillVersion3() }
        val dao = openMigrated().weightDao()

        val session = dao.getSession(1)
        assertEquals(WeightSession(1, 10, "PPL", "Push", null, 1000), session)

        val sets = dao.getSessionSets(1)
        assertEquals(listOf("Bench", "Bench", "Dips"), sets.map { it.exerciseName })
        assertEquals(listOf(0, 0, 1), sets.map { it.exercisePosition })
        assertEquals(listOf(8, 8, 12), sets.map { it.reps })
        assertEquals(listOf(60.0, 60.0, 10.0), sets.map { it.weightKg })

        val summaries = dao.observeSessionSummaries().first()
        assertEquals(listOf(2L, 1L), summaries.map { it.id })
        assertEquals(2, summaries.last().exerciseCount)
        assertEquals(3, summaries.last().setCount)

        assertEquals(60.0, dao.previousTopWeight(100, beforeEpochMs = 2000, beforeSessionId = 2)!!, 0.0)
    }

    @Test
    fun `after the upgrade deleting a day keeps its history`() = runBlocking {
        createDatabaseFromSchema(3) { fillVersion3() }
        val dao = openMigrated().weightDao()

        dao.deleteDay(10)

        assertNull(dao.getExercise(100))
        assertNotNull(dao.getSession(1))
        assertEquals(3, dao.getSessionSets(1).size)
        assertEquals("Bench", dao.getSessionSets(2).first().exerciseName)
    }

    @Test
    fun `after the upgrade new workouts can be saved`() = runBlocking {
        createDatabaseFromSchema(3) { fillVersion3() }
        val database = openMigrated()

        val weightId = database.weightDao().saveSession(
            WeightSession(dayId = 10, programName = "PPL", dayName = "Push", completedAtEpochMs = 3000),
            listOf(WeightSessionSet(sessionId = 0, exerciseId = 100, exerciseName = "Bench", setNumber = 1, weightKg = 65.0)),
            mapOf(100L to 65.0),
        )
        assertEquals(3L, weightId)
        assertEquals(65.0, database.weightDao().getExercise(100)?.lastWeightKg)

        val intervalId = database.intervalDao().saveSession(
            IntervalSession(dayId = 20, programName = "HIIT", dayName = "Monday", startedAtEpochMs = 0, completedAtEpochMs = 60_000, stoppedEarly = false),
            listOf(IntervalSessionPhase(sessionId = 0, position = 0, kind = "EXERCISE", label = "Burpees", plannedSeconds = 40, activeSeconds = 40, pausedMs = 0, pauseCount = 0)),
        )
        assertEquals(1, database.intervalDao().getSessionPhases(intervalId).size)
    }

    @Test
    fun `upgraded database has no broken foreign keys`() {
        createDatabaseFromSchema(3) { fillVersion3() }
        val database = openMigrated()
        database.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { cursor ->
            assertFalse("foreign key violations found", cursor.moveToFirst())
        }
    }
}
