package com.gymhelper.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "weight_programs")
data class WeightProgram(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "weight_days",
    foreignKeys = [
        ForeignKey(
            entity = WeightProgram::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("programId")],
)
data class WeightDay(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val name: String,
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
)

@Entity(
    tableName = "weight_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WeightDay::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("dayId")],
)
data class WeightExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val name: String,
    val sets: Int,
    val reps: Int,
    val sortOrder: Int,
    val lastWeightKg: Double? = null,
)

/**
 * A finished weight workout. Program, day and exercise names are copied in so the
 * history stays readable after they are renamed or deleted, so there is no foreign
 * key to the day.
 */
@Entity(tableName = "weight_sessions")
data class WeightSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    @ColumnInfo(defaultValue = "''") val programName: String = "",
    @ColumnInfo(defaultValue = "''") val dayName: String = "",
    val startedAtEpochMs: Long? = null,
    val completedAtEpochMs: Long,
)

@Entity(
    tableName = "weight_session_sets",
    foreignKeys = [
        ForeignKey(
            entity = WeightSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class WeightSessionSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** The exercise's id at the time; it may no longer exist. */
    val exerciseId: Long,
    @ColumnInfo(defaultValue = "''") val exerciseName: String = "",
    /** The exercise's position within the workout, for ordering. */
    @ColumnInfo(defaultValue = "0") val exercisePosition: Int = 0,
    val reps: Int? = null,
    val setNumber: Int,
    val weightKg: Double,
)

/** One row of the history list. */
data class WeightSessionSummary(
    val id: Long,
    val programName: String,
    val dayName: String,
    val startedAtEpochMs: Long?,
    val completedAtEpochMs: Long,
    val exerciseCount: Int,
    val setCount: Int,
    val dayId: Long = 0,
)

/** A program with its days, for program lists and Home. */
data class ProgramSummary(
    val id: Long,
    val name: String,
    val dayCount: Int,
    /** Day names in order, separated by newlines; null when there are none. */
    val dayNames: String?,
    val lastTrainedAtEpochMs: Long?,
) {
    val dayNameList: List<String> get() = dayNames?.split('\n')?.filter { it.isNotBlank() }.orEmpty()
}
