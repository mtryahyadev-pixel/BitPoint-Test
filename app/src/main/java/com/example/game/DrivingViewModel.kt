package com.example.game

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import com.example.audio.EngineAudioEngine
import com.example.audio.HapticEngine
import com.example.data.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppScreen {
    HOME,
    DRIVING,
}

class DrivingViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ProgressRepository(application.applicationContext)
    private val physics = ClutchPhysicsEngine()
    private val audioEngine = EngineAudioEngine()
    private val hapticEngine = HapticEngine(application.applicationContext)

    private val _screen = MutableStateFlow(AppScreen.HOME)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _progress = MutableStateFlow(repo.loadAllProgress())
    val progress: StateFlow<Map<Int, StageProgress>> = _progress.asStateFlow()

    private val _uiState = MutableStateFlow(
        physics.reset(
            stage = StageCatalog.stages.first(),
            audioEnabled = repo.isAudioEnabled(),
            hapticsEnabled = repo.isHapticsEnabled(),
        ).copy(showBiteGuide = repo.isGuideEnabled()),
    )
    val uiState: StateFlow<DrivingUiState> = _uiState.asStateFlow()

    init {
        audioEngine.setEnabled(repo.isAudioEnabled())
        hapticEngine.setEnabled(repo.isHapticsEnabled())
    }

    fun startStage(stageId: Int) {
        val stage = StageCatalog.byId(stageId)
        val audioOn = repo.isAudioEnabled()
        val hapticsOn = repo.isHapticsEnabled()
        val guideOn = repo.isGuideEnabled()
        _uiState.value = physics.reset(
            stage = stage,
            audioEnabled = audioOn,
            hapticsEnabled = hapticsOn,
            practiceSlope = _uiState.value.practiceSlopeDeg,
        ).copy(showBiteGuide = guideOn)
        _screen.value = AppScreen.DRIVING
        audioEngine.setEnabled(audioOn)
        hapticEngine.setEnabled(hapticsOn)
        audioEngine.start()
    }

    fun startNextRecommendedExam() {
        val map = _progress.value
        val next = StageCatalog.stages.firstOrNull { map[it.id]?.completed != true }
            ?: StageCatalog.stages.first()
        startStage(next.id)
    }

    fun resetCurrentStage() {
        val current = _uiState.value
        _uiState.value = physics.reset(
            stage = current.stage,
            audioEnabled = current.audioEnabled,
            hapticsEnabled = current.hapticsEnabled,
            practiceSlope = current.practiceSlopeDeg,
        ).copy(
            clutchHoldEnabled = current.clutchHoldEnabled,
            showBiteGuide = current.showBiteGuide,
        )
        audioEngine.start()
    }

    fun goHome() {
        audioEngine.stop()
        _screen.value = AppScreen.HOME
    }

    fun onAppPaused() {
        audioEngine.stop()
    }

    fun onAppResumed() {
        if (_screen.value == AppScreen.DRIVING && !_uiState.value.isComplete) {
            audioEngine.start()
        }
    }

    fun setClutch(value: Float) {
        _uiState.update { it.copy(clutchPressed = value.coerceIn(0f, 1f)) }
    }

    fun setBrake(value: Float) {
        _uiState.update { it.copy(brakePressed = value.coerceIn(0f, 1f)) }
    }

    fun setGas(value: Float) {
        _uiState.update { it.copy(gasPressed = value.coerceIn(0f, 1f)) }
    }

    fun shiftGear(target: Gear) {
        val nowMs = SystemClock.uptimeMillis()
        val (next, events) = physics.attemptShift(_uiState.value, target, nowMs)
        _uiState.value = next
        dispatchEvents(events, nowMs)
    }

    fun toggleHandbrake() {
        _uiState.update { physics.toggleHandbrake(it) }
        hapticEngine.shiftClick()
        audioEngine.playShiftClick()
    }

    fun startIgnition() {
        val nowMs = SystemClock.uptimeMillis()
        val (next, events) = physics.startIgnition(_uiState.value)
        _uiState.value = next
        dispatchEvents(events, nowMs)
    }

    fun toggleAudio() {
        val next = !_uiState.value.audioEnabled
        repo.setAudioEnabled(next)
        audioEngine.setEnabled(next)
        _uiState.update { it.copy(audioEnabled = next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        repo.setHapticsEnabled(next)
        hapticEngine.setEnabled(next)
        _uiState.update { it.copy(hapticsEnabled = next) }
        if (next) hapticEngine.biteTick()
    }

    fun setPracticeSlope(deg: Float) {
        val clamped = deg.coerceIn(-15f, 15f)
        _uiState.update { it.copy(practiceSlopeDeg = clamped, slopeDeg = clamped) }
    }

    fun toggleClutchHold() {
        _uiState.update { it.copy(clutchHoldEnabled = !it.clutchHoldEnabled) }
    }

    fun toggleBiteGuide() {
        val next = !_uiState.value.showBiteGuide
        repo.setGuideEnabled(next)
        _uiState.update { it.copy(showBiteGuide = next) }
    }

    fun onFrameStep(dtSeconds: Float) {
        if (_screen.value != AppScreen.DRIVING) return
        val current = _uiState.value
        if (current.isComplete) return

        val nowMs = SystemClock.uptimeMillis()
        val (next, events) = physics.step(current, dtSeconds, nowMs)
        _uiState.value = next

        audioEngine.updateTelemetry(
            rpm = next.rpm,
            throttle = next.gasPressed,
            shudder = next.shudderAmount,
            stalled = next.isStalled,
            cranking = next.isCranking,
            biteZoneActive = next.inBiteZone && next.gear != Gear.NEUTRAL && !next.isStalled,
        )

        dispatchEvents(events, nowMs)

        val finishedResult = next.examResult
        if (finishedResult != null) {
            _progress.value = repo.recordResult(finishedResult)
            if (finishedResult.passed) {
                audioEngine.playPassChime()
                hapticEngine.passPulse()
            }
        }
    }

    private fun dispatchEvents(events: List<ClutchPhysicsEngine.Event>, nowMs: Long) {
        for (event in events) {
            when (event) {
                ClutchPhysicsEngine.Event.BiteEntered -> hapticEngine.biteTick()
                is ClutchPhysicsEngine.Event.Shudder -> hapticEngine.shudderPulse(event.intensity, nowMs)
                ClutchPhysicsEngine.Event.ShiftClick -> {
                    audioEngine.playShiftClick()
                    hapticEngine.shiftClick()
                }
                ClutchPhysicsEngine.Event.GearGrind -> {
                    audioEngine.playGearGrind()
                    hapticEngine.gearGrind()
                }
                ClutchPhysicsEngine.Event.Stall -> {
                    audioEngine.playStallClunk()
                    hapticEngine.stallJolt()
                }
                ClutchPhysicsEngine.Event.CrankStart -> hapticEngine.shiftClick()
                ClutchPhysicsEngine.Event.DockReached -> {
                    audioEngine.playPassChime()
                    hapticEngine.passPulse()
                }
                ClutchPhysicsEngine.Event.ExamFinished -> Unit
            }
        }
    }

    override fun onCleared() {
        audioEngine.stop()
        super.onCleared()
    }
}
