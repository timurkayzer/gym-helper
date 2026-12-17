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

data class IntervalSessionState(
    val phases: List<IntervalPhase> = emptyList(),
    val currentPhaseIndex: Int = 0,
    val secondsRemaining: Int = 0,
    val isPaused: Boolean = false,
    val isRunning: Boolean = false,
    val sessionStarted: Boolean = false,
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

    /** Fraction of the current phase still remaining, in 0..1. */
    val phaseFraction: Float
        get() {
            val duration = currentPhase?.durationSeconds ?: 0
            return if (duration > 0) secondsRemaining.toFloat() / duration else 0f
        }
}

/** Moves to the next phase, or stops if there is none. */
fun IntervalSessionState.advancedToNextPhase(): IntervalSessionState {
    val nextIndex = currentPhaseIndex + 1
    val next = phases.getOrNull(nextIndex)
        ?: return copy(isRunning = false, secondsRemaining = 0)
    return copy(
        currentPhaseIndex = nextIndex,
        secondsRemaining = next.durationSeconds,
        isRunning = next.kind != IntervalPhaseKind.FINISHED,
    )
}

/** One second passes: count down, or move on when the last second of the phase ends. */
fun IntervalSessionState.ticked(): IntervalSessionState =
    if (secondsRemaining > 1) copy(secondsRemaining = secondsRemaining - 1) else advancedToNextPhase()

/** The user stopped the workout: jump to the final phase. */
fun IntervalSessionState.stopped(): IntervalSessionState = copy(
    isRunning = false,
    isPaused = false,
    currentPhaseIndex = phases.lastIndex,
    secondsRemaining = 0,
)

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
