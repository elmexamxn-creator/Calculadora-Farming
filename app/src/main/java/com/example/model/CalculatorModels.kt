package com.example.model

enum class UnitKey(
    val code: String,
    val multiplier: Double,
    val valueText: String
) {
    U("U", 1.0, "1"),
    K("K", 1_000.0, "1,000"),
    M("M", 1_000_000.0, "1,000,000"),
    G("G", 1_000_000_000.0, "1,000,000,000"),
    T("T", 1_000_000_000_000.0, "1,000,000,000,000");

    companion object {
        fun fromCode(code: String?): UnitKey =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: M
    }
}

enum class OverlayMode {
    BUBBLE,
    OPEN,
    CLOSED
}

data class CalculatorInputs(
    val tropas: String,
    val tropasUnit: UnitKey,
    val delantero: String,
    val defensa: String,
    val extra: String,
    val extraUnit: UnitKey
)

data class CalculationEntry(
    val id: String,
    val tropasDisplay: String,
    val delantero: String,
    val defensa: String,
    val extraDisplay: String,
    val resultText: String,
    val inputs: CalculatorInputs,
    val createdAt: Long
)

data class OverlayPosition(
    val x: Float,
    val y: Float
)

data class PersistedOverlayState(
    val bubblePos: OverlayPosition? = null,
    val windowPos: OverlayPosition? = null,
    val opacity: Float = DEFAULT_OPACITY,
    val windowScale: Float = SCALE_MEDIUM
)

sealed class ValidationError {
    data object TropasRange : ValidationError()
    data object DelanteroInvalid : ValidationError()
    data object DefensaInvalid : ValidationError()
    data object ExtraRange : ValidationError()
    data object ExtraFraction : ValidationError()
    data object DefensaFactor : ValidationError()
}

sealed class ValidationResult {
    data class Success(
        val resultText: String,
        val tropasDisplay: String,
        val extraDisplay: String
    ) : ValidationResult()

    data class Failure(val error: ValidationError) : ValidationResult()
}

const val DEFAULT_OPACITY = 0.96f
const val MIN_OPACITY = 0.65f
const val MAX_HISTORY_SIZE = 12

const val BASE_OVERLAY_WIDTH_DP = 400f
const val MIN_WINDOW_SCALE = 0.78f
const val SCALE_SMALL = 0.82f
const val SCALE_MEDIUM = 1.15f
const val SCALE_LARGE = 1.55f
const val MAX_WINDOW_SCALE = 1.75f
val WINDOW_SCALE_PRESETS = listOf(SCALE_SMALL, SCALE_MEDIUM, SCALE_LARGE)

val EMPTY_INPUTS = CalculatorInputs(
    tropas = "",
    tropasUnit = UnitKey.M,
    delantero = "",
    defensa = "",
    extra = "",
    extraUnit = UnitKey.M
)

val EXAMPLE_INPUTS = CalculatorInputs(
    tropas = "569",
    tropasUnit = UnitKey.M,
    delantero = "225",
    defensa = "238",
    extra = "50",
    extraUnit = UnitKey.M
)

val EXAMPLE_INPUTS_ALT = CalculatorInputs(
    tropas = "5",
    tropasUnit = UnitKey.G,
    delantero = "225",
    defensa = "238",
    extra = "50",
    extraUnit = UnitKey.M
)
