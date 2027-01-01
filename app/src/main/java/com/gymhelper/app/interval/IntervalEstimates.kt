package com.gymhelper.app.interval

import com.gymhelper.app.data.IntervalDay
import com.gymhelper.app.data.IntervalExercise

/** The phases a day runs through, using each exercise's own duration or the day's default. */
fun IntervalDay.toPhases(exercises: List<IntervalExercise>): List<IntervalPhase> = buildIntervalPhases(
    exercises = exercises.map { exercise ->
        IntervalExercisePhaseInput(
            name = exercise.name,
            durationSeconds = exercise.durationSeconds ?: roundSeconds,
        )
    },
    restBetweenExercisesSeconds = restBetweenExercisesSeconds,
    restBetweenRoundsSeconds = restBetweenRoundsSeconds,
    rounds = rounds,
)

/** How long a day takes without pauses, in seconds. */
fun estimateIntervalSeconds(day: IntervalDay, exercises: List<IntervalExercise>): Int =
    day.toPhases(exercises).sumOf { it.durationSeconds }

/** Rounded to whole minutes for "~22 min", at least 1 when there is anything to do. */
fun estimateMinutes(seconds: Int): Int = if (seconds <= 0) 0 else ((seconds + 30) / 60).coerceAtLeast(1)
