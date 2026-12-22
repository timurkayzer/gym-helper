package com.gymhelper.app.history

import com.gymhelper.app.data.IntervalSession
import com.gymhelper.app.data.IntervalSessionPhase
import com.gymhelper.app.data.IntervalSessionSummary
import com.gymhelper.app.data.WeightSession
import com.gymhelper.app.data.WeightSessionSet
import com.gymhelper.app.data.WeightSessionSummary
import com.gymhelper.app.interval.IntervalPhaseKind
import kotlin.math.abs

// ---------- History list ----------

enum class HistoryFilter { ALL, INTERVAL, WEIGHT }

sealed interface HistoryEntry {
    val id: Long
    val completedAtEpochMs: Long

    data class Weight(val summary: WeightSessionSummary) : HistoryEntry {
        override val id get() = summary.id
        override val completedAtEpochMs get() = summary.completedAtEpochMs
    }

    data class Interval(val summary: IntervalSessionSummary) : HistoryEntry {
        override val id get() = summary.id
        override val completedAtEpochMs get() = summary.completedAtEpochMs
    }
}

/** Both kinds of workout in one list, newest first, narrowed by [filter]. */
fun mergeHistory(
    weight: List<WeightSessionSummary>,
    interval: List<IntervalSessionSummary>,
    filter: HistoryFilter = HistoryFilter.ALL,
): List<HistoryEntry> {
    val entries = when (filter) {
        HistoryFilter.ALL -> weight.map(HistoryEntry::Weight) + interval.map(HistoryEntry::Interval)
        HistoryFilter.WEIGHT -> weight.map(HistoryEntry::Weight)
        HistoryFilter.INTERVAL -> interval.map(HistoryEntry::Interval)
    }
    return entries.sortedWith(
        compareByDescending<HistoryEntry> { it.completedAtEpochMs }
            .thenByDescending { it.id },
    )
}

// ---------- Weight workout details ----------

enum class WeightTrend { UP, DOWN, SAME, NONE }

/** One exercise of a weight workout: a row of the table. */
data class WeightExerciseRow(
    val exerciseId: Long,
    val name: String,
    val reps: Int?,
    /** Weight per set; index 0 is set 1. Null where a set is missing. */
    val weightsBySet: List<Double?>,
    val previousTop: Double?,
) {
    val topWeight: Double = weightsBySet.filterNotNull().maxOrNull() ?: 0.0

    /** Top weight minus last time's top weight, or null if not done before. */
    val delta: Double? = previousTop?.let { topWeight - it }

    val trend: WeightTrend = when {
        delta == null -> WeightTrend.NONE
        abs(delta) < 1e-9 -> WeightTrend.SAME
        delta > 0 -> WeightTrend.UP
        else -> WeightTrend.DOWN
    }
}

data class WeightSessionDetail(
    val session: WeightSession,
    val exercises: List<WeightExerciseRow>,
) {
    val maxSets: Int = exercises.maxOfOrNull { it.weightsBySet.size } ?: 0
    val setCount: Int = exercises.sumOf { row -> row.weightsBySet.count { it != null } }
    val durationMs: Long? = session.startedAtEpochMs?.let { session.completedAtEpochMs - it }
}

/**
 * Groups [sets] into one row per exercise in workout order. [previousTops] holds each
 * exercise's heaviest set from the last earlier workout that included it.
 */
fun buildWeightSessionDetail(
    session: WeightSession,
    sets: List<WeightSessionSet>,
    previousTops: Map<Long, Double>,
): WeightSessionDetail {
    val rows = sets
        .sortedWith(compareBy({ it.exercisePosition }, { it.setNumber }))
        .groupBy { it.exerciseId }
        .map { (exerciseId, exerciseSets) ->
            val maxSet = exerciseSets.maxOf { it.setNumber }.coerceAtLeast(1)
            val bySet = exerciseSets.associateBy { it.setNumber }
            WeightExerciseRow(
                exerciseId = exerciseId,
                name = exerciseSets.firstOrNull { it.exerciseName.isNotBlank() }?.exerciseName ?: "Exercise",
                reps = exerciseSets.firstNotNullOfOrNull { it.reps },
                weightsBySet = (1..maxSet).map { bySet[it]?.weightKg },
                previousTop = previousTops[exerciseId],
            )
        }
    return WeightSessionDetail(session, rows)
}

// ---------- Interval workout details ----------

data class IntervalDetailRow(
    val kind: IntervalPhaseKind,
    val label: String,
    val plannedSeconds: Int,
    val activeSeconds: Int,
    val pausedMs: Long,
    val pauseCount: Int,
    /** Round number, starting at 1. */
    val round: Int,
) {
    val isRest: Boolean = kind != IntervalPhaseKind.EXERCISE

    /** Ended before its planned time (skipped, or the workout was stopped). */
    val cutShort: Boolean = activeSeconds < plannedSeconds
}

data class IntervalSessionDetail(
    val session: IntervalSession,
    val rows: List<IntervalDetailRow>,
) {
    val rounds: Int = rows.maxOfOrNull { it.round } ?: 0
    val exerciseCount: Int = rows.count { !it.isRest }
    val totalMs: Long = (session.completedAtEpochMs - session.startedAtEpochMs).coerceAtLeast(0)
    val pausedMs: Long = rows.sumOf { it.pausedMs }
    val pauseCount: Int = rows.sumOf { it.pauseCount }
}

/** Turns saved phases into rows, numbering rounds: a new round starts after each round rest. */
fun buildIntervalSessionDetail(
    session: IntervalSession,
    phases: List<IntervalSessionPhase>,
): IntervalSessionDetail {
    var round = 1
    val rows = phases.sortedBy { it.position }.map { phase ->
        val kind = runCatching { IntervalPhaseKind.valueOf(phase.kind) }
            .getOrDefault(IntervalPhaseKind.EXERCISE)
        val row = IntervalDetailRow(
            kind = kind,
            label = phase.label,
            plannedSeconds = phase.plannedSeconds,
            activeSeconds = phase.activeSeconds,
            pausedMs = phase.pausedMs,
            pauseCount = phase.pauseCount,
            round = round,
        )
        if (kind == IntervalPhaseKind.REST_BETWEEN_ROUNDS) round++
        row
    }
    return IntervalSessionDetail(session, rows)
}
