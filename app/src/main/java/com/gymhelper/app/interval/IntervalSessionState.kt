package com.gymhelper.app.interval

enum class IntervalPhaseKind {
    EXERCISE,
    REST_BETWEEN_EXERCISES,
    REST_BETWEEN_ROUNDS,
    FINISHED,
}

data class IntervalPhase(
    val kind: IntervalPhaseKind,
    val label: String,
    val durationSeconds: Int,
)

/** What actually happened in one exercise or rest phase. */
data class IntervalPhaseRecord(
    val kind: IntervalPhaseKind,
    val label: String,
    val plannedSeconds: Int,
    /** Seconds the timer ran; less than planned if the phase was skipped or stopped. */
    val activeSeconds: Int,
    val pausedMs: Long,
    val pauseCount: Int,
)

data class IntervalSessionState(
    val phases: List<IntervalPhase> = emptyList(),
    val currentPhaseIndex: Int = 0,
    val secondsRemaining: Int = 0,
    val isPaused: Boolean = false,
    val isRunning: Boolean = false,
    val sessionStarted: Boolean = false,
    val startedAtMs: Long? = null,
    val endedAtMs: Long? = null,
    val stoppedEarly: Boolean = false,
    /** When the current pause began, if paused. */
    val pausedAtMs: Long? = null,
    /** Pause time and count in the current phase, not counting an ongoing pause. */
    val phasePausedMs: Long = 0,
    val phasePauseCount: Int = 0,
    /** Phases already done, in order. */
    val records: List<IntervalPhaseRecord> = emptyList(),
    /** Set once the workout has been saved to history. */
    val savedSessionId: Long? = null,
) {
    val currentPhase: IntervalPhase? = phases.getOrNull(currentPhaseIndex)
    val isFinished: Boolean = currentPhase?.kind == IntervalPhaseKind.FINISHED

    val canSkipPhase: Boolean
        get() = sessionStarted && !isFinished && when (currentPhase?.kind) {
            IntervalPhaseKind.EXERCISE,
            IntervalPhaseKind.REST_BETWEEN_EXERCISES,
            IntervalPhaseKind.REST_BETWEEN_ROUNDS,
            -> true
            else -> false
        }

    val blockNavigationBack: Boolean
        get() = sessionStarted && !isFinished

    /** Name of the next exercise phase after the current one, if any. */
    val nextExerciseName: String?
        get() = phases
            .drop(currentPhaseIndex + 1)
            .firstOrNull { it.kind == IntervalPhaseKind.EXERCISE }
            ?.label

    val totalSeconds: Int
        get() = phases.sumOf { it.durationSeconds }

    val elapsedSeconds: Int
        get() {
            if (isFinished) return totalSeconds
            val before = phases.take(currentPhaseIndex).sumOf { it.durationSeconds }
            val inCurrent = (currentPhase?.durationSeconds ?: 0) - secondsRemaining
            return before + inCurrent.coerceAtLeast(0)
        }

    /** Whole-workout progress in 0..1. */
    val overallProgress: Float
        get() = when {
            isFinished -> 1f
            totalSeconds <= 0 -> 0f
            else -> elapsedSeconds.toFloat() / totalSeconds
        }

    /** Seconds left in the whole workout, counting the current phase. */
    val remainingSeconds: Int
        get() = (totalSeconds - elapsedSeconds).coerceAtLeast(0)

    /** The phase after the current one, unless that is the end. */
    val nextPhase: IntervalPhase?
        get() = phases.getOrNull(currentPhaseIndex + 1)?.takeIf { it.kind != IntervalPhaseKind.FINISHED }

    val totalRounds: Int
        get() = if (phases.none { it.kind == IntervalPhaseKind.EXERCISE }) {
            0
        } else {
            phases.count { it.kind == IntervalPhaseKind.REST_BETWEEN_ROUNDS } + 1
        }

    /** The round being done, from 1. A round rest belongs to the round it ends. */
    val roundNumber: Int
        get() = if (isFinished) {
            totalRounds
        } else {
            phases.take(currentPhaseIndex).count { it.kind == IntervalPhaseKind.REST_BETWEEN_ROUNDS } + 1
        }

    val exercisesPerRound: Int
        get() = if (totalRounds == 0) 0 else phases.count { it.kind == IntervalPhaseKind.EXERCISE } / totalRounds

    /** The exercise's number within its round, from 1; during a rest, the one just done. */
    val exerciseNumberInRound: Int
        get() {
            if (exercisesPerRound == 0) return 0
            val end = currentPhaseIndex.coerceAtMost(phases.lastIndex)
            val roundStart = (0 until end).lastOrNull { phases[it].kind == IntervalPhaseKind.REST_BETWEEN_ROUNDS }
                ?.plus(1) ?: 0
            return (roundStart..end).count { phases[it].kind == IntervalPhaseKind.EXERCISE }.coerceAtLeast(1)
        }

    /** Fraction of the current phase still remaining, in 0..1. */
    val phaseFraction: Float
        get() {
            val duration = currentPhase?.durationSeconds ?: 0
            return if (duration > 0) secondsRemaining.toFloat() / duration else 0f
        }
}

fun IntervalSessionState.started(nowMs: Long): IntervalSessionState =
    if (sessionStarted || isFinished) {
        this
    } else {
        copy(isRunning = true, isPaused = false, sessionStarted = true, startedAtMs = nowMs)
    }

fun IntervalSessionState.paused(nowMs: Long): IntervalSessionState =
    if (isPaused || isFinished || !sessionStarted) {
        this
    } else {
        copy(isPaused = true, pausedAtMs = nowMs, phasePauseCount = phasePauseCount + 1)
    }

fun IntervalSessionState.resumed(nowMs: Long): IntervalSessionState =
    if (isFinished) this else closePause(nowMs).copy(isPaused = false, isRunning = true)

/** Ends an ongoing pause, adding its length to the current phase. */
private fun IntervalSessionState.closePause(nowMs: Long): IntervalSessionState {
    val since = pausedAtMs ?: return this
    return copy(phasePausedMs = phasePausedMs + (nowMs - since).coerceAtLeast(0), pausedAtMs = null)
}

/** Adds the current phase to [IntervalSessionState.records] and resets the per-phase pause counters. */
private fun IntervalSessionState.withCurrentPhaseRecorded(nowMs: Long, activeSeconds: Int): IntervalSessionState {
    val closed = closePause(nowMs)
    val phase = currentPhase
    val record = phase
        ?.takeIf { it.kind != IntervalPhaseKind.FINISHED }
        ?.takeIf { it.durationSeconds > 0 || activeSeconds > 0 || closed.phasePausedMs > 0 }
        ?.let {
            IntervalPhaseRecord(
                kind = it.kind,
                label = it.label,
                plannedSeconds = it.durationSeconds,
                activeSeconds = activeSeconds.coerceIn(0, it.durationSeconds),
                pausedMs = closed.phasePausedMs,
                pauseCount = closed.phasePauseCount,
            )
        }
    return closed.copy(
        records = if (record != null) closed.records + record else closed.records,
        phasePausedMs = 0,
        phasePauseCount = 0,
    )
}

private val IntervalSessionState.secondsDoneInPhase: Int
    get() = ((currentPhase?.durationSeconds ?: 0) - secondsRemaining).coerceAtLeast(0)

/**
 * Records the current phase and moves to the next one, or stops if there is none.
 * [activeSeconds] defaults to the full phase, for when its time ran out.
 */
fun IntervalSessionState.advancedToNextPhase(
    nowMs: Long,
    activeSeconds: Int = currentPhase?.durationSeconds ?: 0,
): IntervalSessionState {
    val nextIndex = currentPhaseIndex + 1
    val next = phases.getOrNull(nextIndex)
        ?: return copy(isRunning = false, secondsRemaining = 0)
    val recorded = withCurrentPhaseRecorded(nowMs, activeSeconds)
    val finished = next.kind == IntervalPhaseKind.FINISHED
    return recorded.copy(
        currentPhaseIndex = nextIndex,
        secondsRemaining = next.durationSeconds,
        isRunning = !finished,
        endedAtMs = if (finished) nowMs else recorded.endedAtMs,
    )
}

/** One second passes: count down, or move on when the last second of the phase ends. */
fun IntervalSessionState.ticked(nowMs: Long): IntervalSessionState =
    if (secondsRemaining > 1) copy(secondsRemaining = secondsRemaining - 1) else advancedToNextPhase(nowMs)

/** The user tapped Continue: end this phase early and carry on, unpaused. */
fun IntervalSessionState.skipped(nowMs: Long): IntervalSessionState {
    if (!canSkipPhase) return this
    val next = advancedToNextPhase(nowMs, activeSeconds = secondsDoneInPhase)
    return next.copy(isPaused = false, isRunning = !next.isFinished)
}

/** The user stopped the workout: record what was done and jump to the final phase. */
fun IntervalSessionState.stopped(nowMs: Long): IntervalSessionState {
    if (isFinished) return copy(isRunning = false, isPaused = false)
    val recorded = if (sessionStarted) withCurrentPhaseRecorded(nowMs, secondsDoneInPhase) else this
    return recorded.copy(
        isRunning = false,
        isPaused = false,
        currentPhaseIndex = phases.lastIndex,
        secondsRemaining = 0,
        stoppedEarly = sessionStarted,
        endedAtMs = nowMs,
    )
}

data class IntervalExercisePhaseInput(
    val name: String,
    val durationSeconds: Int,
)

fun buildIntervalPhases(
    exercises: List<IntervalExercisePhaseInput>,
    restBetweenExercisesSeconds: Int,
    restBetweenRoundsSeconds: Int,
    rounds: Int,
): List<IntervalPhase> {
    if (exercises.isEmpty()) {
        return listOf(IntervalPhase(IntervalPhaseKind.FINISHED, "No exercises", 0))
    }

    val phases = mutableListOf<IntervalPhase>()
    for (round in 1..rounds) {
        exercises.forEachIndexed { index, exercise ->
            phases += IntervalPhase(
                kind = IntervalPhaseKind.EXERCISE,
                label = exercise.name,
                durationSeconds = exercise.durationSeconds,
            )
            val isLastExercise = index == exercises.lastIndex
            val isLastRound = round == rounds
            if (!isLastExercise) {
                phases += IntervalPhase(
                    kind = IntervalPhaseKind.REST_BETWEEN_EXERCISES,
                    label = "Rest",
                    durationSeconds = restBetweenExercisesSeconds,
                )
            } else if (!isLastRound) {
                phases += IntervalPhase(
                    kind = IntervalPhaseKind.REST_BETWEEN_ROUNDS,
                    label = "Round rest",
                    durationSeconds = restBetweenRoundsSeconds,
                )
            }
        }
    }
    phases += IntervalPhase(IntervalPhaseKind.FINISHED, "Done", 0)
    return phases
}
