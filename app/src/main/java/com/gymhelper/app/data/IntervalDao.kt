package com.gymhelper.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IntervalDao {
    @Query("SELECT * FROM interval_programs ORDER BY name COLLATE NOCASE")
    fun observePrograms(): Flow<List<IntervalProgram>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgram(program: IntervalProgram): Long

    @Update
    suspend fun updateProgram(program: IntervalProgram)

    @Query("DELETE FROM interval_programs WHERE id = :programId")
    suspend fun deleteProgram(programId: Long)

    @Query("SELECT * FROM interval_programs WHERE id = :programId")
    suspend fun getProgram(programId: Long): IntervalProgram?

    @Query("SELECT * FROM interval_days WHERE programId = :programId ORDER BY sortOrder, id")
    fun observeDays(programId: Long): Flow<List<IntervalDay>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: IntervalDay): Long

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM interval_days WHERE programId = :programId")
    suspend fun nextDaySortOrder(programId: Long): Int

    @Transaction
    suspend fun reorderDays(ordered: List<IntervalDay>) {
        ordered.forEachIndexed { index, day ->
            updateDay(day.copy(sortOrder = index))
        }
    }

    @Update
    suspend fun updateDay(day: IntervalDay)

    @Query("DELETE FROM interval_days WHERE id = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("SELECT * FROM interval_days WHERE id = :dayId")
    suspend fun getDay(dayId: Long): IntervalDay?

    @Query("SELECT * FROM interval_exercises WHERE dayId = :dayId ORDER BY sortOrder")
    fun observeExercises(dayId: Long): Flow<List<IntervalExercise>>

    @Query("SELECT * FROM interval_exercises WHERE dayId = :dayId ORDER BY sortOrder")
    suspend fun getExercises(dayId: Long): List<IntervalExercise>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: IntervalExercise): Long

    @Update
    suspend fun updateExercise(exercise: IntervalExercise)

    @Query("DELETE FROM interval_exercises WHERE id = :exerciseId")
    suspend fun deleteExercise(exerciseId: Long)

    @Transaction
    suspend fun reorderExercises(dayId: Long, ordered: List<IntervalExercise>) {
        ordered.forEachIndexed { index, exercise ->
            updateExercise(exercise.copy(sortOrder = index))
        }
    }

    @Insert
    suspend fun insertSession(session: IntervalSession): Long

    @Insert
    suspend fun insertSessionPhases(phases: List<IntervalSessionPhase>)

    /** Saves a workout with its phases and returns its id. */
    @Transaction
    suspend fun saveSession(session: IntervalSession, phases: List<IntervalSessionPhase>): Long {
        val sessionId = insertSession(session)
        insertSessionPhases(phases.map { it.copy(sessionId = sessionId) })
        return sessionId
    }

    @Query(
        """
        SELECT s.id, s.programName, s.dayName, s.startedAtEpochMs, s.completedAtEpochMs, s.stoppedEarly,
            COALESCE(SUM(CASE WHEN p.kind = 'EXERCISE' THEN 1 ELSE 0 END), 0) AS exerciseCount,
            COALESCE(SUM(p.pausedMs), 0) AS pausedMs, s.dayId
        FROM interval_sessions s
        LEFT JOIN interval_session_phases p ON p.sessionId = s.id
        GROUP BY s.id
        ORDER BY s.completedAtEpochMs DESC, s.id DESC
        """,
    )
    fun observeSessionSummaries(): Flow<List<IntervalSessionSummary>>

    @Query(
        """
        SELECT p.id, p.name,
            (SELECT COUNT(*) FROM interval_days d WHERE d.programId = p.id) AS dayCount,
            (SELECT GROUP_CONCAT(name, char(10)) FROM
                (SELECT d.name FROM interval_days d WHERE d.programId = p.id ORDER BY d.sortOrder, d.id)) AS dayNames,
            (SELECT MAX(s.completedAtEpochMs) FROM interval_sessions s
                JOIN interval_days d ON d.id = s.dayId WHERE d.programId = p.id) AS lastTrainedAtEpochMs
        FROM interval_programs p
        ORDER BY p.name COLLATE NOCASE
        """,
    )
    fun observeProgramSummaries(): Flow<List<ProgramSummary>>

    /** Every exercise of every day in a program, for the day cards' counts and durations. */
    @Query(
        "SELECT e.* FROM interval_exercises e JOIN interval_days d ON d.id = e.dayId " +
            "WHERE d.programId = :programId ORDER BY e.dayId, e.sortOrder",
    )
    fun observeProgramExercises(programId: Long): Flow<List<IntervalExercise>>

    @Query("SELECT * FROM interval_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): IntervalSession?

    @Query("SELECT * FROM interval_session_phases WHERE sessionId = :sessionId ORDER BY position")
    suspend fun getSessionPhases(sessionId: Long): List<IntervalSessionPhase>
}
