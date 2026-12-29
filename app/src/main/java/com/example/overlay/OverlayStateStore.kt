package com.example.overlay

import android.content.Context
import com.example.data.CalculatorPreferencesRepository
import com.example.domain.CalculatorEngine
import com.example.domain.CombatEngine
import com.example.model.CalculationEntry
import com.example.model.CalculatorInputs
import com.example.model.CombatInputs
import com.example.model.CombatUiState
import com.example.model.DEFAULT_OPACITY
import com.example.model.EMPTY_COMBAT_INPUTS
import com.example.model.EMPTY_INPUTS
import com.example.model.EXAMPLE_INPUTS
import com.example.model.MAX_HISTORY_SIZE
import com.example.model.MAX_COMBAT_CITY_LEVEL
import com.example.model.MAX_WINDOW_SCALE
import com.example.model.MIN_COMBAT_CITY_LEVEL
import com.example.model.MIN_OPACITY
import com.example.model.MIN_WINDOW_SCALE
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
import com.example.model.PersistedOverlayState
import com.example.model.SCALE_LARGE
import com.example.model.SCALE_MEDIUM
import com.example.model.UnitKey
import com.example.model.ValidationResult
import com.example.model.WINDOW_SCALE_PRESETS
import com.example.ui.CalculatorUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Shared single source of truth between MainActivity (CalculatorViewModel) and
 * FloatingCalculatorService (WindowManager system overlay). Holds only applicationContext.
 */
object OverlayStateStore {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var repository: CalculatorPreferencesRepository? = null

    @Volatile
    private var initialized = false

    private val initialSuccess =
        CalculatorEngine.computeOutput(EXAMPLE_INPUTS) as? ValidationResult.Success

    private val _uiState = MutableStateFlow(
        CalculatorUiState(
            mode = OverlayMode.BUBBLE,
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

    private val initialCombatInputs = CombatInputs()
    private val _combatState = MutableStateFlow(
        CombatUiState(
            inputs = initialCombatInputs,
            output = CombatEngine.calculate(initialCombatInputs)
        )
    )
    val combatState: StateFlow<CombatUiState> = _combatState.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(false)
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val repo = CalculatorPreferencesRepository(appCtx)
            repository = repo
            initialized = true
            scope.launch {
                val savedHistory = repo.loadHistory()
                val savedOverlay = repo.loadOverlayState()
                _uiState.update { current ->
                    val loadedScale = savedOverlay.windowScale.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
                    current.copy(
                        history = savedHistory,
                        opacity = savedOverlay.opacity,
                        windowScale = loadedScale,
                        expandedWidth = loadedScale >= SCALE_LARGE - 0.01f,
                        bubblePos = savedOverlay.bubblePos ?: current.bubblePos,
                        windowPos = savedOverlay.windowPos ?: current.windowPos,
                        persistedStateLoadedNonce = current.persistedStateLoadedNonce + 1
                    )
                }
            }
        }
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setHasOverlayPermission(granted: Boolean) {
        _hasOverlayPermission.value = granted
    }

    fun setMode(mode: OverlayMode) {
        _uiState.update { it.copy(mode = mode) }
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
                val repo = repository
                if (repo != null) {
                    scope.launch {
                        repo.saveHistory(updatedHistory)
                    }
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
        val repo = repository
        if (repo != null) {
            scope.launch {
                repo.saveHistory(emptyList())
            }
        }
    }

    fun toggleExpandedWidth() {
        _uiState.update { state ->
            val nextExpanded = !state.expandedWidth
            val nextScale = if (nextExpanded) SCALE_LARGE else SCALE_MEDIUM
            state.copy(
                expandedWidth = nextExpanded,
                windowScale = nextScale
            )
        }
        persistOverlayState()
    }

    fun updateWindowScale(scale: Float, persist: Boolean = false) {
        val clamped = scale.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
        _uiState.update { state ->
            state.copy(
                windowScale = clamped,
                expandedWidth = clamped >= SCALE_LARGE - 0.01f
            )
        }
        if (persist) persistOverlayState()
    }

    fun stepWindowScaleDown() {
        val current = _uiState.value.windowScale
        val target = WINDOW_SCALE_PRESETS.lastOrNull { it < current - 0.02f }
            ?: WINDOW_SCALE_PRESETS.first()
        updateWindowScale(target, persist = true)
    }

    fun stepWindowScaleUp() {
        val current = _uiState.value.windowScale
        val target = WINDOW_SCALE_PRESETS.firstOrNull { it > current + 0.02f }
            ?: WINDOW_SCALE_PRESETS.last()
        updateWindowScale(target, persist = true)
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

    fun updateCombatAttackerTroops(value: String) {
        updateCombatInputs { it.copy(attackerTroops = value) }
    }

    fun updateCombatAttackerUnit(unit: UnitKey) {
        updateCombatInputs { it.copy(attackerUnit = unit) }
    }

    fun updateCombatAttackerSurvivability(value: String) {
        updateCombatInputs { it.copy(attackerSurvivability = value) }
    }

    fun updateCombatAttackerPercentage(value: String) {
        updateCombatInputs { it.copy(attackerPercentage = value) }
    }

    fun updateCombatAttackerGoldPercent(value: String) {
        updateCombatInputs { it.copy(attackerGoldPercent = value) }
    }

    fun updateCombatDefenderTroops(value: String) {
        updateCombatInputs { it.copy(defenderTroops = value) }
    }

    fun updateCombatDefenderUnit(unit: UnitKey) {
        updateCombatInputs { it.copy(defenderUnit = unit) }
    }

    fun updateCombatDefenderSurvivability(value: String) {
        updateCombatInputs { it.copy(defenderSurvivability = value) }
    }

    fun updateCombatDefenderPercentage(value: String) {
        updateCombatInputs { it.copy(defenderPercentage = value) }
    }

    fun updateCombatDefenderGoldPercent(value: String) {
        updateCombatInputs { it.copy(defenderGoldPercent = value) }
    }

    fun stepCombatCityLevel(delta: Int) {
        updateCombatInputs {
            it.copy(
                targetCityLevel = (it.targetCityLevel + delta)
                    .coerceIn(MIN_COMBAT_CITY_LEVEL, MAX_COMBAT_CITY_LEVEL)
            )
        }
    }

    fun setCombatCityLevel(level: Int) {
        updateCombatInputs {
            it.copy(targetCityLevel = level.coerceIn(MIN_COMBAT_CITY_LEVEL, MAX_COMBAT_CITY_LEVEL))
        }
    }

    /**
     * Reuses internal battle result variables (remaining surviving values) to populate
     * Temerario/Valiente, Delantero/Guardián, and Carroñero/Salvador without touching
     * Tropas or Nivel ciudad, then recalculates the report automatically.
     */
    fun applyCombatUpdate() {
        val current = _combatState.value
        val output = current.output
        if (!output.valid || !output.hasCalculation) return

        val remainingAttacker = (output.attackerTroopsRaw - output.attackerTroopLostRaw).coerceAtLeast(0.0)
        val remainingDefender = (output.defenderTroopsRaw - output.defenderTroopLostRaw).coerceAtLeast(0.0)

        fun formatWhole(value: Double): String =
            kotlin.math.floor(value).coerceAtLeast(0.0).toLong().toString()

        val nextInputs = current.inputs.copy(
            attackerSurvivability = formatWhole(remainingAttacker),
            attackerPercentage = output.attackerPercentageInternal.coerceAtLeast(0).toString(),
            attackerGoldPercent = formatWhole(output.attackerGoldGainRaw),
            defenderSurvivability = formatWhole(remainingDefender),
            defenderPercentage = output.defenderPercentageInternal.coerceAtLeast(0).toString(),
            defenderGoldPercent = formatWhole(output.defenderGoldGainRaw)
        )
        _combatState.value = CombatUiState(
            inputs = nextInputs,
            output = CombatEngine.calculate(nextInputs)
        )
    }

    fun clearCombat() {
        _combatState.value = CombatUiState(
            inputs = EMPTY_COMBAT_INPUTS,
            output = CombatEngine.calculate(EMPTY_COMBAT_INPUTS).copy(hasCalculation = false)
        )
    }

    private fun updateCombatInputs(transform: (CombatInputs) -> CombatInputs) {
        _combatState.update { state ->
            val nextInputs = transform(state.inputs)
            state.copy(
                inputs = nextInputs,
                output = CombatEngine.calculate(nextInputs)
            )
        }
    }

    private fun persistOverlayState() {
        val state = _uiState.value
        val repo = repository ?: return
        scope.launch {
            repo.saveOverlayState(
                PersistedOverlayState(
                    bubblePos = state.bubblePos,
                    windowPos = state.windowPos,
                    opacity = state.opacity.coerceIn(MIN_OPACITY, DEFAULT_OPACITY.coerceAtLeast(1f)),
                    windowScale = state.windowScale.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
                )
            )
        }
    }
}
