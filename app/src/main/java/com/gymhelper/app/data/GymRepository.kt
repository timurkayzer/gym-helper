package com.gymhelper.app.data

import com.gymhelper.app.util.ParsedIntervalDay
import com.gymhelper.app.util.ParsedWeightDay
import kotlinx.coroutines.flow.Flow

class GymRepository(
    private val intervalDao: IntervalDao,
    private val weightDao: WeightDao,
) {
    fun observeIntervalPrograms(): Flow<List<IntervalProgram>> = intervalDao.observePrograms()

    suspend fun createIntervalProgram(name: String): Long =
        intervalDao.insertProgram(IntervalProgram(name = name))

    suspend fun updateIntervalProgram(program: IntervalProgram) = intervalDao.updateProgram(program)

    suspend fun deleteIntervalProgram(programId: Long) = intervalDao.deleteProgram(programId)

    suspend fun getIntervalProgram(programId: Long) = intervalDao.getProgram(programId)

    fun observeIntervalDays(programId: Long) = intervalDao.observeDays(programId)

    suspend fun createIntervalDay(programId: Long, name: String): Long =
        intervalDao.insertDay(
            IntervalDay(
                programId = programId,
                name = name,
                sortOrder = intervalDao.nextDaySortOrder(programId),
            ),
        )

    suspend fun reorderIntervalDays(ordered: List<IntervalDay>) = intervalDao.reorderDays(ordered)

    suspend fun updateIntervalDay(day: IntervalDay) = intervalDao.updateDay(day)

    suspend fun deleteIntervalDay(dayId: Long) = intervalDao.deleteDay(dayId)

    suspend fun getIntervalDay(dayId: Long) = intervalDao.getDay(dayId)

    fun observeIntervalExercises(dayId: Long) = intervalDao.observeExercises(dayId)

    suspend fun getIntervalExercises(dayId: Long) = intervalDao.getExercises(dayId)

    suspend fun addIntervalExercise(
        dayId: Long,
        name: String,
        sortOrder: Int,
        durationSeconds: Int? = null,
    ): Long = intervalDao.insertExercise(
        IntervalExercise(
            dayId = dayId,
            name = name,
            sortOrder = sortOrder,
            durationSeconds = durationSeconds,
        ),
    )

    suspend fun reorderIntervalExercises(dayId: Long, ordered: List<IntervalExercise>) =
        intervalDao.reorderExercises(dayId, ordered)

    suspend fun updateIntervalExercise(exercise: IntervalExercise) =
        intervalDao.updateExercise(exercise)

    suspend fun deleteIntervalExercise(exerciseId: Long) = intervalDao.deleteExercise(exerciseId)

    fun observeWeightPrograms(): Flow<List<WeightProgram>> = weightDao.observePrograms()

    suspend fun createWeightProgram(name: String): Long =
        weightDao.insertProgram(WeightProgram(name = name))

    suspend fun updateWeightProgram(program: WeightProgram) = weightDao.updateProgram(program)

    suspend fun deleteWeightProgram(programId: Long) = weightDao.deleteProgram(programId)

    suspend fun getWeightProgram(programId: Long) = weightDao.getProgram(programId)

    fun observeWeightDays(programId: Long) = weightDao.observeDays(programId)

    suspend fun createWeightDay(programId: Long, name: String): Long =
        weightDao.insertDay(
            WeightDay(
                programId = programId,
                name = name,
                sortOrder = weightDao.nextDaySortOrder(programId),
            ),
        )

    suspend fun reorderWeightDays(ordered: List<WeightDay>) = weightDao.reorderDays(ordered)

    suspend fun updateWeightDay(day: WeightDay) = weightDao.updateDay(day)

    suspend fun deleteWeightDay(dayId: Long) = weightDao.deleteDay(dayId)

    suspend fun getWeightDay(dayId: Long) = weightDao.getDay(dayId)

    fun observeWeightExercises(dayId: Long) = weightDao.observeExercises(dayId)

    suspend fun getWeightExercises(dayId: Long) = weightDao.getExercises(dayId)

    suspend fun addWeightExercise(
        dayId: Long,
        name: String,
        sets: Int,
        reps: Int,
        sortOrder: Int,
    ): Long = weightDao.insertExercise(
        WeightExercise(dayId = dayId, name = name, sets = sets, reps = reps, sortOrder = sortOrder),
    )

    suspend fun updateWeightExercise(exercise: WeightExercise) = weightDao.updateExercise(exercise)

    suspend fun deleteWeightExercise(exerciseId: Long) = weightDao.deleteExercise(exerciseId)

    suspend fun reorderWeightExercises(dayId: Long, ordered: List<WeightExercise>) =
        weightDao.reorderExercises(dayId, ordered)

    suspend fun importWeightDays(programId: Long, days: List<ParsedWeightDay>) {
        days.forEach { parsed ->
            val dayId = createWeightDay(programId, parsed.name)
            parsed.exercises.forEachIndexed { index, e ->
                addWeightExercise(dayId, e.name, e.sets, e.reps, index)
            }
        }
    }

    suspend fun importIntervalDays(programId: Long, days: List<ParsedIntervalDay>) {
        days.forEach { parsed ->
            val defaults = IntervalDay(programId = programId, name = parsed.name)
            val dayId = intervalDao.insertDay(
                defaults.copy(
                    roundSeconds = parsed.roundSeconds ?: defaults.roundSeconds,
                    restBetweenExercisesSeconds =
                        parsed.restBetweenExercisesSeconds ?: defaults.restBetweenExercisesSeconds,
                    restBetweenRoundsSeconds =
                        parsed.restBetweenRoundsSeconds ?: defaults.restBetweenRoundsSeconds,
                    rounds = parsed.rounds ?: defaults.rounds,
                    sortOrder = intervalDao.nextDaySortOrder(programId),
                ),
            )
            parsed.exercises.forEachIndexed { index, e ->
                addIntervalExercise(dayId, e.name, index, e.durationSeconds)
            }
        }
    }

    /** Saves a finished weight workout and returns its id. */
    suspend fun saveWeightSession(
        session: WeightSession,
        sets: List<WeightSessionSet>,
        exerciseLastWeights: Map<Long, Double>,
    ): Long = weightDao.saveSession(session, sets, exerciseLastWeights)

    /** Saves a finished or stopped interval workout and returns its id. */
    suspend fun saveIntervalSession(
        session: IntervalSession,
        phases: List<IntervalSessionPhase>,
    ): Long = intervalDao.saveSession(session, phases)

    fun observeWeightSessionSummaries(): Flow<List<WeightSessionSummary>> =
        weightDao.observeSessionSummaries()

    fun observeIntervalSessionSummaries(): Flow<List<IntervalSessionSummary>> =
        intervalDao.observeSessionSummaries()

    suspend fun getWeightSession(sessionId: Long) = weightDao.getSession(sessionId)

    suspend fun getWeightSessionSets(sessionId: Long) = weightDao.getSessionSets(sessionId)

    /** For each exercise in [sets], the heaviest set from the last earlier workout that had it. */
    suspend fun previousTopWeights(session: WeightSession, sets: List<WeightSessionSet>): Map<Long, Double> =
        sets.map { it.exerciseId }.distinct().mapNotNull { exerciseId ->
            weightDao.previousTopWeight(exerciseId, session.completedAtEpochMs, session.id)
                ?.let { exerciseId to it }
        }.toMap()

    fun observeIntervalProgramSummaries(): Flow<List<ProgramSummary>> = intervalDao.observeProgramSummaries()

    fun observeWeightProgramSummaries(): Flow<List<ProgramSummary>> = weightDao.observeProgramSummaries()

    fun observeIntervalProgramExercises(programId: Long): Flow<List<IntervalExercise>> =
        intervalDao.observeProgramExercises(programId)

    fun observeWeightProgramExercises(programId: Long): Flow<List<WeightExercise>> =
        weightDao.observeProgramExercises(programId)

    suspend fun getIntervalSession(sessionId: Long) = intervalDao.getSession(sessionId)

    suspend fun getIntervalSessionPhases(sessionId: Long) = intervalDao.getSessionPhases(sessionId)
}
