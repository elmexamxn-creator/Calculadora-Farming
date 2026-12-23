package com.example.domain

import com.example.model.CalculatorInputs
import com.example.model.UnitKey
import com.example.model.ValidationError
import com.example.model.ValidationResult
import java.util.Locale
import kotlin.math.floor

object CalculatorEngine {
    private const val EPS = 1e-9

    /** Parses a decimal string accepting either dot or comma as decimal separator. */
    fun parseDecimal(raw: String): Double {
        val cleaned = raw.trim().replace(Regex("\\s+"), "").replace(',', '.')
        if (cleaned.isEmpty()) return Double.NaN
        return cleaned.toDoubleOrNull() ?: Double.NaN
    }

    /**
     * Formats an absolute value into U, K, M, G, or T (1 to 999 range where possible),
     * truncating to 2 decimal places with a tiny floating-point epsilon so exact values
     * like 168.05M and 48M stay clean and 4.85769...G displays as 4.85G.
     */
    fun formatCompactUnit(rawValue: Double): String {
        if (!rawValue.isFinite() || rawValue <= 0.0) {
            return "0U"
        }

        var chosenUnit = UnitKey.U
        val units = UnitKey.entries
        for (i in units.indices.reversed()) {
            val unit = units[i]
            if (rawValue + EPS >= unit.multiplier) {
                chosenUnit = unit
                break
            }
        }

        val scaled = rawValue / chosenUnit.multiplier
        val truncated = floor((scaled + EPS) * 100.0) / 100.0
        val formattedNumber = String.format(Locale.US, "%.2f", truncated)
            .replace(Regex("\\.?0+$"), "")

        return "$formattedNumber${chosenUnit.code}"
    }

    /** Formats user input value + unit cleanly for display (e.g. "5G", "50M"). */
    fun formatInputUnit(raw: String, unit: UnitKey): String {
        val trimmed = raw.trim().replace(',', '.')
        if (trimmed.isEmpty()) return ""
        val number = trimmed.toDoubleOrNull()
        if (number == null || !number.isFinite()) return "$trimmed${unit.code}"
        val clean = if (number % 1.0 == 0.0 && kotlin.math.abs(number) < 1e15) {
            number.toLong().toString()
        } else {
            number.toBigDecimal().stripTrailingZeros().toPlainString()
        }
        return "$clean${unit.code}"
    }

    /** Runs validation and returns the formatted final output only. */
    fun computeOutput(inputs: CalculatorInputs): ValidationResult {
        val tropasVal = parseDecimal(inputs.tropas)
        if (!tropasVal.isFinite() || tropasVal < 1.0 || tropasVal > 999.0) {
            return ValidationResult.Failure(ValidationError.TropasRange)
        }

        val delanteroVal = parseDecimal(inputs.delantero)
        if (!delanteroVal.isFinite() || delanteroVal < 0.0) {
            return ValidationResult.Failure(ValidationError.DelanteroInvalid)
        }

        val defensaVal = parseDecimal(inputs.defensa)
        if (!defensaVal.isFinite() || defensaVal < 0.0) {
            return ValidationResult.Failure(ValidationError.DefensaInvalid)
        }

        var extraReal = 0.0
        var extraDisplay = "0"
        if (inputs.extra.trim().isNotEmpty()) {
            val extraVal = parseDecimal(inputs.extra)
            if (!extraVal.isFinite() || extraVal < 0.0 || extraVal > 999.0) {
                return ValidationResult.Failure(ValidationError.ExtraRange)
            }
            if (extraVal > 0.0 && extraVal < 1.0) {
                return ValidationResult.Failure(ValidationError.ExtraFraction)
            }
            extraReal = extraVal * inputs.extraUnit.multiplier
            extraDisplay = if (extraVal == 0.0) "0" else formatInputUnit(inputs.extra, inputs.extraUnit)
        }

        val tropasReal = tropasVal * inputs.tropasUnit.multiplier
        val atkFactor = 1.0 + delanteroVal / 100.0
        val defFactor = 1.0 + defensaVal / 100.0

        if (defFactor <= 0.0) {
            return ValidationResult.Failure(ValidationError.DefensaFactor)
        }

        val rawResult = (tropasReal * atkFactor) / defFactor + extraReal
        val resultText = formatCompactUnit(rawResult)

        return ValidationResult.Success(
            resultText = resultText,
            tropasDisplay = formatInputUnit(inputs.tropas, inputs.tropasUnit),
            extraDisplay = extraDisplay
        )
    }

    fun formatSummaryText(
        tropasDisplay: String,
        delantero: String,
        defensa: String,
        extraDisplay: String
    ): String {
        val base = "$tropasDisplay tropas · ${delantero.trim()}% Del. · ${defensa.trim()}% Def."
        return if (extraDisplay.isNotEmpty() && extraDisplay != "0") {
            "$base · +$extraDisplay"
        } else {
            base
        }
    }
}
