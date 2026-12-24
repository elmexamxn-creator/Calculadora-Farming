package com.example.ui

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import com.example.data.FirebaseSocialManager
import com.example.model.CalculationEntry
import com.example.model.CalculatorInputs
import com.example.model.DEFAULT_OPACITY
import com.example.model.EXAMPLE_INPUTS
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
import com.example.model.SCALE_MEDIUM
import com.example.model.SocialUiState
import com.example.model.UnitKey
import com.example.model.ValidationError
import com.example.overlay.FloatingCalculatorService
import com.example.overlay.OverlayStateStore
import kotlinx.coroutines.flow.StateFlow

data class CalculatorUiState(
    val mode: OverlayMode = OverlayMode.BUBBLE,
    val inputs: CalculatorInputs = EXAMPLE_INPUTS,
    val resultText: String? = null,
    val summaryText: String? = null,
    val error: ValidationError? = null,
    val history: List<CalculationEntry> = emptyList(),
    val historyOpen: Boolean = false,
    val expandedWidth: Boolean = false,
    val opacity: Float = DEFAULT_OPACITY,
    val windowScale: Float = SCALE_MEDIUM,
    val bubblePos: OverlayPosition? = null,
    val windowPos: OverlayPosition? = null,
    val resetPositionNonce: Int = 0,
    val persistedStateLoadedNonce: Int = 0
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    init {
        val appCtx = application.applicationContext
        OverlayStateStore.ensureInitialized(appCtx)
        FirebaseSocialManager.attachConsumer(appCtx)
        refreshOverlayPermission()
    }

    override fun onCleared() {
        FirebaseSocialManager.detachConsumer()
        super.onCleared()
    }

    val uiState: StateFlow<CalculatorUiState> = OverlayStateStore.uiState
    val isServiceRunning: StateFlow<Boolean> = OverlayStateStore.isServiceRunning
    val hasOverlayPermission: StateFlow<Boolean> = OverlayStateStore.hasOverlayPermission
    val socialState: StateFlow<SocialUiState> = FirebaseSocialManager.socialState

    fun refreshOverlayPermission() {
        val granted = Settings.canDrawOverlays(getApplication())
        OverlayStateStore.setHasOverlayPermission(granted)
    }

    fun startOverlay(mode: OverlayMode = OverlayMode.BUBBLE) {
        val context = getApplication<Application>()
        refreshOverlayPermission()
        if (!Settings.canDrawOverlays(context)) return
        FloatingCalculatorService.start(context, mode)
    }

    fun stopOverlay() {
        FloatingCalculatorService.stop(getApplication())
    }

    fun toggleServiceBubble() {
        if (isServiceRunning.value) {
            stopOverlay()
        } else {
            startOverlay(OverlayMode.BUBBLE)
        }
    }

    fun setMode(mode: OverlayMode) {
        OverlayStateStore.setMode(mode)
    }

    fun toggleTopAction() {
        val context = getApplication<Application>()
        if (!isServiceRunning.value) {
            if (Settings.canDrawOverlays(context)) {
                FloatingCalculatorService.start(context, OverlayMode.OPEN)
            }
            return
        }
        val next = if (uiState.value.mode == OverlayMode.OPEN) {
            OverlayMode.BUBBLE
        } else {
            OverlayMode.OPEN
        }
        OverlayStateStore.setMode(next)
    }

    fun applyPreset(preset: CalculatorInputs) {
        OverlayStateStore.applyPreset(preset)
        val context = getApplication<Application>()
        if (Settings.canDrawOverlays(context) && !isServiceRunning.value) {
            FloatingCalculatorService.start(context, OverlayMode.OPEN)
        }
    }

    fun updateOpacity(value: Float) {
        OverlayStateStore.updateOpacity(value)
    }

    fun resetPositions() {
        OverlayStateStore.resetPositions()
    }

    fun loadHistoryEntry(entry: CalculationEntry) {
        OverlayStateStore.loadHistoryEntry(entry)
    }

    fun clearHistory() {
        OverlayStateStore.clearHistory()
    }

    fun updateTropas(value: String) = OverlayStateStore.updateTropas(value)
    fun updateTropasUnit(unit: UnitKey) = OverlayStateStore.updateTropasUnit(unit)
    fun updateDelantero(value: String) = OverlayStateStore.updateDelantero(value)
    fun updateDefensa(value: String) = OverlayStateStore.updateDefensa(value)
    fun updateExtra(value: String) = OverlayStateStore.updateExtra(value)
    fun updateExtraUnit(unit: UnitKey) = OverlayStateStore.updateExtraUnit(unit)
    fun calculate() = OverlayStateStore.calculate()
    fun clear() = OverlayStateStore.clear()
    fun toggleHistory() = OverlayStateStore.toggleHistory()
    fun toggleExpandedWidth() = OverlayStateStore.toggleExpandedWidth()

    // Private peer-to-peer sharing actions
    fun retrySocialAuth() = FirebaseSocialManager.retryAuth()
    fun registerSocialProfile(name: String) = FirebaseSocialManager.registerProfile(name)
    fun addCompanionByCode(code: String) = FirebaseSocialManager.addCompanionByCode(code)
    fun removeCompanion(code: String) = FirebaseSocialManager.removeCompanion(code)
    fun clearCompanionMessages() = FirebaseSocialManager.clearCompanionMessages()
    fun setVibrationEnabled(enabled: Boolean) = FirebaseSocialManager.setVibrationEnabled(enabled)
    fun dismissIncomingMessage(messageId: String) =
        FirebaseSocialManager.dismissIncomingMessage(messageId)
}
