package com.gymhelper.app.history

/**
 * The day to offer next: the one after [lastDayId] in [dayIdsInOrder], wrapping to the
 * first. If [lastDayId] is no longer in the program, the first day. Null if there are none.
 */
fun nextDayAfter(dayIdsInOrder: List<Long>, lastDayId: Long): Long? {
    if (dayIdsInOrder.isEmpty()) return null
    val index = dayIdsInOrder.indexOf(lastDayId)
    return if (index < 0) dayIdsInOrder.first() else dayIdsInOrder[(index + 1) % dayIdsInOrder.size]
}

enum class TrainingKind { INTERVAL, WEIGHT }

/** A day that was trained, from either kind of history. */
data class TrainedDay(val kind: TrainingKind, val dayId: Long, val dayName: String, val completedAtEpochMs: Long)

/** Both histories merged, newest first (ties keep interval before weight). */
fun mergeTrainedDays(interval: List<TrainedDay>, weight: List<TrainedDay>): List<TrainedDay> =
    (interval + weight).sortedByDescending { it.completedAtEpochMs }
