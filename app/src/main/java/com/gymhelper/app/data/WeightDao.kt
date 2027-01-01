package com.gymhelper.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_programs ORDER BY name COLLATE NOCASE")
    fun observePrograms(): Flow<List<WeightProgram>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgram(program: WeightProgram): Long

    @Update
    suspend fun updateProgram(program: WeightProgram)

    @Query("DELETE FROM weight_programs WHERE id = :programId")
    suspend fun deleteProgram(programId: Long)

    @Query("SELECT * FROM weight_programs WHERE id = :programId")
    suspend fun getProgram(programId: Long): WeightProgram?

    @Query("SELECT * FROM weight_days WHERE programId = :programId ORDER BY sortOrder, id")
    fun observeDays(programId: Long): Flow<List<WeightDay>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: WeightDay): Long

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM weight_days WHERE programId = :programId")
    suspend fun nextDaySortOrder(programId: Long): Int

    @Transaction
    suspend fun reorderDays(ordered: List<WeightDay>) {
        ordered.forEachIndexed { index, day ->
            updateDay(day.copy(sortOrder = index))
        }
    }

    @Update
    suspend fun updateDay(day: WeightDay)

    @Query("DELETE FROM weight_days WHERE id = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("SELECT * FROM weight_days WHERE id = :dayId")
    suspend fun getDay(dayId: Long): WeightDay?

    @Query("SELECT * FROM weight_exercises WHERE dayId = :dayId ORDER BY sortOrder")
    fun observeExercises(dayId: Long): Flow<List<WeightExercise>>

    @Query("SELECT * FROM weight_exercises WHERE dayId = :dayId ORDER BY sortOrder")
    suspend fun getExercises(dayId: Long): List<WeightExercise>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: WeightExercise): Long

    @Update
    suspend fun updateExercise(exercise: WeightExercise)

    @Query("DELETE FROM weight_exercises WHERE id = :exerciseId")
    suspend fun deleteExercise(exerciseId: Long)

    @Transaction
    suspend fun reorderExercises(dayId: Long, ordered: List<WeightExercise>) {
        ordered.forEachIndexed { index, exercise ->
            updateExercise(exercise.copy(sortOrder = index))
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WeightSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionSets(sets: List<WeightSessionSet>)

    @Query(
        """
        SELECT weightKg FROM weight_session_sets
        WHERE exerciseId = :exerciseId
        ORDER BY sessionId DESC, setNumber DESC
        LIMIT 1
        """,
    )
    suspend fun getLatestWeightForExercise(exerciseId: Long): Double?

    /** Saves a finished workout with its sets, updates suggested weights, returns its id. */
    @Transaction
    suspend fun saveSession(
        session: WeightSession,
        sets: List<WeightSessionSet>,
        exerciseLastWeights: Map<Long, Double>,
    ): Long {
        val sessionId = insertSession(session)
        insertSessionSets(sets.map { it.copy(sessionId = sessionId) })
        exerciseLastWeights.forEach { (exerciseId, weight) ->
            val exercise = getExercise(exerciseId)
            if (exercise != null) {
                updateExercise(exercise.copy(lastWeightKg = weight))
            }
        }
        return sessionId
    }

    @Query(
        """
        SELECT s.id, s.programName, s.dayName, s.startedAtEpochMs, s.completedAtEpochMs,
            COUNT(DISTINCT ss.exerciseId) AS exerciseCount, COUNT(ss.id) AS setCount, s.dayId
        FROM weight_sessions s
        LEFT JOIN weight_session_sets ss ON ss.sessionId = s.id
        GROUP BY s.id
        ORDER BY s.completedAtEpochMs DESC, s.id DESC
        """,
    )
    fun observeSessionSummaries(): Flow<List<WeightSessionSummary>>

    @Query(
        """
        SELECT p.id, p.name,
            (SELECT COUNT(*) FROM weight_days d WHERE d.programId = p.id) AS dayCount,
            (SELECT GROUP_CONCAT(name, char(10)) FROM
                (SELECT d.name FROM weight_days d WHERE d.programId = p.id ORDER BY d.sortOrder, d.id)) AS dayNames,
            (SELECT MAX(s.completedAtEpochMs) FROM weight_sessions s
                JOIN weight_days d ON d.id = s.dayId WHERE d.programId = p.id) AS lastTrainedAtEpochMs
        FROM weight_programs p
        ORDER BY p.name COLLATE NOCASE
        """,
    )
    fun observeProgramSummaries(): Flow<List<ProgramSummary>>

    /** Every exercise of every day in a program, for the day cards' counts. */
    @Query(
        "SELECT e.* FROM weight_exercises e JOIN weight_days d ON d.id = e.dayId " +
            "WHERE d.programId = :programId ORDER BY e.dayId, e.sortOrder",
    )
    fun observeProgramExercises(programId: Long): Flow<List<WeightExercise>>

    @Query("SELECT * FROM weight_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): WeightSession?

    @Query("SELECT * FROM weight_session_sets WHERE sessionId = :sessionId ORDER BY exercisePosition, exerciseId, setNumber")
    suspend fun getSessionSets(sessionId: Long): List<WeightSessionSet>

    /**
     * The heaviest set of [exerciseId] in the latest workout before the given one
     * (by completion time, then id), or null if it was never done before.
     */
    @Query(
        """
        SELECT MAX(weightKg) FROM weight_session_sets
        WHERE exerciseId = :exerciseId AND sessionId = (
            SELECT s.id FROM weight_sessions s
            JOIN weight_session_sets x ON x.sessionId = s.id
            WHERE x.exerciseId = :exerciseId
                AND (s.completedAtEpochMs < :beforeEpochMs
                    OR (s.completedAtEpochMs = :beforeEpochMs AND s.id < :beforeSessionId))
            ORDER BY s.completedAtEpochMs DESC, s.id DESC
            LIMIT 1
        )
        """,
    )
    suspend fun previousTopWeight(exerciseId: Long, beforeEpochMs: Long, beforeSessionId: Long): Double?

    @Query("SELECT * FROM weight_exercises WHERE id = :exerciseId")
    suspend fun getExercise(exerciseId: Long): WeightExercise?
}
