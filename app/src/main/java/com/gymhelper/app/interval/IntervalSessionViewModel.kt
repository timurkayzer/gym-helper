package com.gymhelper.app.interval

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gymhelper.app.GymHelperApp
import com.gymhelper.app.data.IntervalDay
import com.gymhelper.app.data.IntervalSession
import com.gymhelper.app.data.IntervalSessionPhase
import com.gymhelper.app.util.GongPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IntervalSessionViewModel(
    application: Application,
    private val dayId: Long,
    private val clock: () -> Long = System::currentTimeMillis,
) : AndroidViewModel(application) {

    private val repository = (application as GymHelperApp).repository
    private val gongPlayer = GongPlayer(application)

    private val _state = MutableStateFlow(IntervalSessionState())
    val state: StateFlow<IntervalSessionState> = _state.asStateFlow()

    private var tickerJob: Job? = null
    private var day: IntervalDay? = null
    private var programName: String = ""
    private var saving = false

    init {
        viewModelScope.launch {
            val day = repository.getIntervalDay(dayId)
            val exercises = repository.getIntervalExercises(dayId)
            if (day == null) {
                _state.value = IntervalSessionState(
                    phases = listOf(IntervalPhase(IntervalPhaseKind.FINISHED, "Day not found", 0)),
                )
                return@launch
            }
            this@IntervalSessionViewModel.day = day
            programName = repository.getIntervalProgram(day.programId)?.name.orEmpty()
            val phases = buildIntervalPhases(
                exercises = exercises.map { exercise ->
                    IntervalExercisePhaseInput(
                        name = exercise.name,
                        durationSeconds = exercise.durationSeconds ?: day.roundSeconds,
                    )
                },
                restBetweenExercisesSeconds = day.restBetweenExercisesSeconds,
                restBetweenRoundsSeconds = day.restBetweenRoundsSeconds,
                rounds = day.rounds,
            )
            val first = phases.first()
            _state.value = IntervalSessionState(
                phases = phases,
                currentPhaseIndex = 0,
                secondsRemaining = first.durationSeconds,
            )
        }
    }

    fun start() {
        if (_state.value.isRunning || _state.value.isFinished) return
        _state.update { it.started(clock()) }
        startTicker()
    }

    fun pause() {
        _state.update { it.paused(clock()) }
        tickerJob?.cancel()
    }

    fun resume() {
        if (_state.value.isFinished) return
        _state.update { it.resumed(clock()) }
        startTicker()
    }

    /** Ends the workout early; it is still saved to history. */
    fun stop() {
        tickerJob?.cancel()
        _state.update { it.stopped(clock()) }
        saveIfFinished()
    }

    fun abandon() {
        tickerJob?.cancel()
        _state.update { it.copy(isRunning = false, isPaused = false) }
    }

    fun skipToNextPhase() {
        if (!_state.value.canSkipPhase) return
        tickerJob?.cancel()
        gongPlayer.playGong()
        val next = _state.value.skipped(clock())
        _state.value = next
        if (next.isFinished) {
            gongPlayer.playGong()
            saveIfFinished()
            return
        }
        startTicker()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                val snapshot = _state.value
                if (snapshot.isPaused || !snapshot.isRunning || snapshot.isFinished) break
                delay(1000)
                val current = _state.value
                if (current.isPaused || !current.isRunning) break
                if (current.secondsRemaining > 1) {
                    _state.update { it.ticked(clock()) }
                } else {
                    advancePhase()
                }
            }
        }
    }

    private fun advancePhase() {
        val current = _state.value
        val phase = current.currentPhase
        if (phase != null && phase.kind != IntervalPhaseKind.FINISHED) {
            gongPlayer.playGong()
        }
        val next = current.advancedToNextPhase(clock())
        _state.value = next
        if (next.currentPhaseIndex != current.currentPhaseIndex && next.isFinished) {
            gongPlayer.playGong()
            tickerJob?.cancel()
            saveIfFinished()
        }
    }

    private fun saveIfFinished() {
        val snapshot = _state.value
        val day = day ?: return
        if (!snapshot.isFinished || !snapshot.sessionStarted || snapshot.savedSessionId != null || saving) return
        saving = true
        viewModelScope.launch {
            val id = repository.saveIntervalSession(
                session = IntervalSession(
                    dayId = day.id,
                    programName = programName,
                    dayName = day.name,
                    startedAtEpochMs = snapshot.startedAtMs ?: clock(),
                    completedAtEpochMs = snapshot.endedAtMs ?: clock(),
                    stoppedEarly = snapshot.stoppedEarly,
                ),
                phases = snapshot.records.toSessionPhases(),
            )
            _state.update { it.copy(savedSessionId = id) }
        }
    }

    override fun onCleared() {
        gongPlayer.release()
        super.onCleared()
    }
}

/** Converts recorded phases to rows for saving; the session id is filled in on insert. */
fun List<IntervalPhaseRecord>.toSessionPhases(): List<IntervalSessionPhase> =
    mapIndexed { index, record ->
        IntervalSessionPhase(
            sessionId = 0,
            position = index,
            kind = record.kind.name,
            label = record.label,
            plannedSeconds = record.plannedSeconds,
            activeSeconds = record.activeSeconds,
            pausedMs = record.pausedMs,
            pauseCount = record.pauseCount,
        )
    }

class IntervalSessionViewModelFactory(
    private val application: Application,
    private val dayId: Long,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(IntervalSessionViewModel::class.java)) {
            return IntervalSessionViewModel(application, dayId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
