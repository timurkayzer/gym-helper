package com.gymhelper.app.weight

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gymhelper.app.GymHelperApp
import com.gymhelper.app.data.WeightExercise
import com.gymhelper.app.data.WeightSession
import com.gymhelper.app.data.WeightSessionSet
import com.gymhelper.app.settings.WeightUnit
import com.gymhelper.app.util.WeightUnits
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavedSetInfo(
    val id: Long,
    val setNumber: Int,
    val weightKg: Double,
)

data class WeightSessionUiState(
    val dayId: Long = 0,
    val dayName: String = "",
    val programName: String = "",
    val startedAtMs: Long? = null,
    val exercises: List<WeightExercise> = emptyList(),
    val exerciseIndex: Int = 0,
    val setNumber: Int = 1,
    /** The typed weight, in [weightUnit]. */
    val weightInput: String = "",
    val weightUnit: WeightUnit = WeightUnit.KG,
    val loggedSets: List<WeightSessionSet> = emptyList(),
    val finished: Boolean = false,
    val saving: Boolean = false,
    val lastSaved: SavedSetInfo? = null,
    /** Set once the finished workout has been saved to history. */
    val savedSessionId: Long? = null,
) {
    val currentExercise: WeightExercise? = exercises.getOrNull(exerciseIndex)

    /** The typed weight converted to kilograms, or null if it is not a valid weight. */
    val inputWeightKg: Double?
        get() = WeightUnits.parseToKg(weightInput, weightUnit)

    val nextExercise: WeightExercise?
        get() = exercises.getOrNull(exerciseIndex + 1)

    val isLastSetOfExercise: Boolean
        get() = currentExercise != null && setNumber >= currentExercise.sets

    val totalSets: Int
        get() = exercises.sumOf { it.sets }

    /** Whole-workout progress in 0..1, by completed sets. */
    val progress: Float
        get() = when {
            finished -> 1f
            totalSets <= 0 -> 0f
            else -> (loggedSets.size.toFloat() / totalSets).coerceIn(0f, 1f)
        }
}

/**
 * Logs the current set with the typed weight and moves to the next set, the next
 * exercise, or the finished state. Returns null when the input is not a valid weight
 * or there is nothing left to log.
 */
fun WeightSessionUiState.withCompletedSet(savedId: Long): WeightSessionUiState? {
    if (finished) return null
    val exercise = currentExercise ?: return null
    val weight = inputWeightKg ?: return null

    val updatedSets = loggedSets + WeightSessionSet(
        sessionId = 0,
        exerciseId = exercise.id,
        exerciseName = exercise.name,
        exercisePosition = exerciseIndex,
        reps = exercise.reps,
        setNumber = setNumber,
        weightKg = weight,
    )
    val saved = SavedSetInfo(id = savedId, setNumber = setNumber, weightKg = weight)

    if (setNumber < exercise.sets) {
        return copy(setNumber = setNumber + 1, loggedSets = updatedSets, lastSaved = saved)
    }
    val next = nextExercise
        ?: return copy(loggedSets = updatedSets, finished = true, lastSaved = saved)
    return copy(
        exerciseIndex = exerciseIndex + 1,
        setNumber = 1,
        loggedSets = updatedSets,
        weightInput = WeightUnits.inputText(next.lastWeightKg, weightUnit),
        lastSaved = saved,
    )
}

/** The −/+ stepper: changes the typed weight by one step of the current unit, never below 0. */
fun WeightSessionUiState.withWeightStepped(steps: Int): WeightSessionUiState {
    val current = weightInput.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val next = (current + steps * WeightUnits.step(weightUnit)).coerceAtLeast(0.0)
    return copy(weightInput = formatWeight(Math.round(next * 100) / 100.0))
}

/** Hides the "set saved" banner, unless a newer set has been saved since [id]. */
fun WeightSessionUiState.withoutSavedIndicator(id: Long): WeightSessionUiState =
    if (lastSaved?.id == id) copy(lastSaved = null) else this

/** The weight of each exercise's highest-numbered set, to suggest next time. */
fun lastWeightsByExercise(sets: List<WeightSessionSet>): Map<Long, Double> =
    sets.groupBy { it.exerciseId }
        .mapValues { (_, exerciseSets) -> exerciseSets.maxBy { it.setNumber }.weightKg }

class WeightSessionViewModel(
    application: Application,
    private val dayId: Long,
    private val clock: () -> Long = System::currentTimeMillis,
) : AndroidViewModel(application) {

    private val repository = (application as GymHelperApp).repository
    private val unit = (application as GymHelperApp).settings.settings.value.weightUnit
    private val startedAtMs = clock()

    private val _state = MutableStateFlow(WeightSessionUiState(dayId = dayId))
    val state: StateFlow<WeightSessionUiState> = _state.asStateFlow()

    private var savedCounter = 0L

    init {
        viewModelScope.launch {
            val day = repository.getWeightDay(dayId)
            val exercises = repository.getWeightExercises(dayId)
            val first = exercises.firstOrNull()
            val program = day?.let { repository.getWeightProgram(it.programId) }
            _state.value = WeightSessionUiState(
                dayId = dayId,
                dayName = day?.name ?: "",
                programName = program?.name.orEmpty(),
                startedAtMs = startedAtMs,
                exercises = exercises,
                weightUnit = unit,
                weightInput = WeightUnits.inputText(first?.lastWeightKg, unit),
            )
        }
    }

    fun onWeightChange(value: String) {
        _state.update { it.copy(weightInput = value) }
    }

    fun stepWeight(steps: Int) {
        _state.update { it.withWeightStepped(steps) }
    }

    fun completeSet() {
        val next = _state.value.withCompletedSet(savedId = savedCounter + 1) ?: return
        savedCounter++
        _state.value = next
        if (next.finished) persistSession(next.loggedSets)
    }

    fun clearSavedIndicator(id: Long) {
        _state.update { it.withoutSavedIndicator(id) }
    }

    private fun persistSession(sets: List<WeightSessionSet>) {
        val snapshot = _state.value
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val id = repository.saveWeightSession(
                session = WeightSession(
                    dayId = dayId,
                    programName = snapshot.programName,
                    dayName = snapshot.dayName,
                    startedAtEpochMs = snapshot.startedAtMs,
                    completedAtEpochMs = clock(),
                ),
                sets = sets,
                exerciseLastWeights = lastWeightsByExercise(sets),
            )
            _state.update { it.copy(saving = false, savedSessionId = id) }
        }
    }
}

fun formatWeight(weight: Double?): String {
    if (weight == null) return ""
    return if (weight % 1.0 == 0.0) weight.toInt().toString() else weight.toString()
}

class WeightSessionViewModelFactory(
    private val application: Application,
    private val dayId: Long,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WeightSessionViewModel::class.java)) {
            return WeightSessionViewModel(application, dayId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
