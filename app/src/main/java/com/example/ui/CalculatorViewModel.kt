package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculatorPreferencesRepository
import com.example.domain.CalculatorEngine
import com.example.model.CalculationEntry
import com.example.model.CalculatorInputs
import com.example.model.DEFAULT_OPACITY
import com.example.model.EMPTY_INPUTS
import com.example.model.EXAMPLE_INPUTS
import com.example.model.MAX_HISTORY_SIZE
import com.example.model.MIN_OPACITY
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
import com.example.model.PersistedOverlayState
import com.example.model.UnitKey
import com.example.model.ValidationError
import com.example.model.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CalculatorUiState(
    val mode: OverlayMode = OverlayMode.OPEN,
    val inputs: CalculatorInputs = EXAMPLE_INPUTS,
    val resultText: String? = null,
    val summaryText: String? = null,
    val error: ValidationError? = null,
    val history: List<CalculationEntry> = emptyList(),
    val historyOpen: Boolean = false,
    val expandedWidth: Boolean = false,
    val opacity: Float = DEFAULT_OPACITY,
    val bubblePos: OverlayPosition? = null,
    val windowPos: OverlayPosition? = null,
    val resetPositionNonce: Int = 0
)

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CalculatorPreferencesRepository(application.applicationContext)

    private val initialSuccess = CalculatorEngine.computeOutput(EXAMPLE_INPUTS) as? ValidationResult.Success

    private val _uiState = MutableStateFlow(
        CalculatorUiState(
            resultText = initialSuccess?.resultText,
            summaryText = initialSuccess?.let {
                CalculatorEngine.formatSummaryText(
                    it.tropasDisplay,
                    EXAMPLE_INPUTS.delantero,
                    EXAMPLE_INPUTS.defensa,
                    it.extraDisplay
                )
            }
        )
    )
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedHistory = repository.loadHistory()
            val savedOverlay = repository.loadOverlayState()
            _uiState.update { current ->
                current.copy(
                    history = savedHistory,
                    opacity = savedOverlay.opacity,
                    bubblePos = savedOverlay.bubblePos ?: current.bubblePos
                )
            }
        }
    }

    fun setMode(mode: OverlayMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun toggleTopAction() {
        _uiState.update {
            it.copy(mode = if (it.mode == OverlayMode.OPEN) OverlayMode.BUBBLE else OverlayMode.OPEN)
        }
    }

    fun updateTropas(value: String) {
        updateInputs { it.copy(tropas = value) }
    }

    fun updateTropasUnit(unit: UnitKey) {
        updateInputs { it.copy(tropasUnit = unit) }
    }

    fun updateDelantero(value: String) {
        updateInputs { it.copy(delantero = value) }
    }

    fun updateDefensa(value: String) {
        updateInputs { it.copy(defensa = value) }
    }

    fun updateExtra(value: String) {
        updateInputs { it.copy(extra = value) }
    }

    fun updateExtraUnit(unit: UnitKey) {
        updateInputs { it.copy(extraUnit = unit) }
    }

    private fun updateInputs(transform: (CalculatorInputs) -> CalculatorInputs) {
        _uiState.update { state ->
            state.copy(
                inputs = transform(state.inputs),
                error = null
            )
        }
    }

    fun calculate(overrideInputs: CalculatorInputs? = null) {
        val target = overrideInputs ?: _uiState.value.inputs
        when (val outcome = CalculatorEngine.computeOutput(target)) {
            is ValidationResult.Failure -> {
                _uiState.update {
                    it.copy(
                        inputs = target,
                        error = outcome.error,
                        resultText = null,
                        summaryText = null
                    )
                }
            }

            is ValidationResult.Success -> {
                val summary = CalculatorEngine.formatSummaryText(
                    outcome.tropasDisplay,
                    target.delantero,
                    target.defensa,
                    outcome.extraDisplay
                )
                val entry = CalculationEntry(
                    id = "${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(5)}",
                    tropasDisplay = outcome.tropasDisplay,
                    delantero = "${target.delantero.trim()}%",
                    defensa = "${target.defensa.trim()}%",
                    extraDisplay = outcome.extraDisplay,
                    resultText = outcome.resultText,
                    inputs = target,
                    createdAt = System.currentTimeMillis()
                )
                var updatedHistory: List<CalculationEntry> = emptyList()
                _uiState.update { state ->
                    updatedHistory = (listOf(entry) + state.history).take(MAX_HISTORY_SIZE)
                    state.copy(
                        inputs = target,
                        error = null,
                        resultText = outcome.resultText,
                        summaryText = summary,
                        history = updatedHistory
                    )
                }
                viewModelScope.launch {
                    repository.saveHistory(updatedHistory)
                }
            }
        }
    }

    fun applyPreset(preset: CalculatorInputs) {
        _uiState.update { it.copy(mode = OverlayMode.OPEN) }
        calculate(preset)
    }

    fun clear() {
        _uiState.update {
            it.copy(
                inputs = EMPTY_INPUTS,
                resultText = null,
                summaryText = null,
                error = null
            )
        }
    }

    fun toggleHistory() {
        _uiState.update { it.copy(historyOpen = !it.historyOpen) }
    }

    fun loadHistoryEntry(entry: CalculationEntry) {
        val summary = CalculatorEngine.formatSummaryText(
            entry.tropasDisplay,
            entry.inputs.delantero,
            entry.inputs.defensa,
            entry.extraDisplay
        )
        _uiState.update {
            it.copy(
                inputs = entry.inputs,
                resultText = entry.resultText,
                summaryText = summary,
                error = null,
                mode = OverlayMode.OPEN
            )
        }
    }

    fun clearHistory() {
        _uiState.update { it.copy(history = emptyList()) }
        viewModelScope.launch {
            repository.saveHistory(emptyList())
        }
    }

    fun toggleExpandedWidth() {
        _uiState.update { it.copy(expandedWidth = !it.expandedWidth) }
    }

    fun updateOpacity(value: Float) {
        val clamped = value.coerceIn(MIN_OPACITY, 1f)
        _uiState.update { it.copy(opacity = clamped) }
        persistOverlayState()
    }

    fun updateBubblePosition(pos: OverlayPosition, persist: Boolean = false) {
        _uiState.update { it.copy(bubblePos = pos) }
        if (persist) persistOverlayState()
    }

    fun updateWindowPosition(pos: OverlayPosition, persist: Boolean = false) {
        _uiState.update { it.copy(windowPos = pos) }
        if (persist) persistOverlayState()
    }

    fun resetPositions() {
        _uiState.update {
            it.copy(
                bubblePos = null,
                windowPos = null,
                resetPositionNonce = it.resetPositionNonce + 1
            )
        }
        persistOverlayState()
    }

    private fun persistOverlayState() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveOverlayState(
                PersistedOverlayState(
                    bubblePos = state.bubblePos,
                    windowPos = state.windowPos,
                    opacity = state.opacity
                )
            )
        }
    }
}
