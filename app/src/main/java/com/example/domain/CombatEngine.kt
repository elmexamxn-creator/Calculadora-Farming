package com.example.domain

import com.example.model.CombatInputs
import com.example.model.CombatOutput
import com.example.model.FightWinner
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

/**
 * Exact Kotlin replica of the Fight Calculator (`fightPrevisionCalcul` & `convertUnit`)
 * from app.js (https://lordstrategist.com/en/million-lords/tools/fight).
 * Uses JS-identical Math.round (`floor(x + 0.5)`) and exact double/floor ordering.
 */
object CombatEngine {

    private fun jsRound(value: Double): Double = floor(value + 0.5)

    internal fun parseJsFloatOrZero(raw: String): Double {
        val cleaned = raw.trim().replace(',', '.')
        if (cleaned.isEmpty()) return 0.0
        val parsed = cleaned.toDoubleOrNull() ?: return 0.0
        return if (parsed.isFinite()) parsed else 0.0
    }

    internal fun parseJsIntOrZero(raw: String): Int {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return 0
        // Mirror JS parseInt(str, 10) || 0 which stops at non-digits after leading sign/digits
        val match = Regex("^[+-]?\\d+").find(cleaned)?.value ?: return 0
        return match.toIntOrNull() ?: 0
    }

    /**
     * Exact replica of JS `Convert.convertUnit(value)` (3 significant digits, no space).
     */
    fun convertUnit(value: Double): String {
        if (!value.isFinite()) return "NaN"
        var unit = ""
        var num = value

        when {
            value >= 1_000_000_000_000.0 -> {
                unit = "T"
                num = value / 1_000_000_000_000.0
            }
            value >= 1_000_000_000.0 -> {
                unit = "G"
                num = value / 1_000_000_000.0
            }
            value >= 1_000_000.0 -> {
                unit = "M"
                num = value / 1_000_000.0
            }
            value >= 1_000.0 -> {
                unit = "K"
                num = value / 1_000.0
            }
        }

        num = when {
            num >= 100.0 -> jsRound(num)
            num >= 10.0 -> jsRound(num * 10.0) / 10.0
            else -> jsRound(num * 100.0) / 100.0
        }

        val numText = if (num == 0.0) {
            "0"
        } else if (num == num.toLong().toDouble() && abs(num) < Long.MAX_VALUE.toDouble()) {
            num.toLong().toString()
        } else {
            BigDecimal.valueOf(num).stripTrailingZeros().toPlainString()
        }

        return "$numText$unit"
    }

    /**
     * Exact replica of JS `fightPrevisionCalcul()`.
     */
    fun calculate(inputs: CombatInputs): CombatOutput {
        val rawAttackerTroops = parseJsFloatOrZero(inputs.attackerTroops)
        val attackerUnitSelected = inputs.attackerUnit.multiplier
        val rawDefenderTroops = parseJsFloatOrZero(inputs.defenderTroops)
        val defenderUnitSelected = inputs.defenderUnit.multiplier

        val attackerSurvivability = parseJsIntOrZero(inputs.attackerSurvivability)
        val defenderSurvivability = parseJsIntOrZero(inputs.defenderSurvivability)
        val attackerPercentage = parseJsIntOrZero(inputs.attackerPercentage)
        val defenderPercentage = parseJsIntOrZero(inputs.defenderPercentage)
        val attackerGoldGainPercentage = parseJsIntOrZero(inputs.attackerGoldPercent)
        val defenderGoldGainPercentage = parseJsIntOrZero(inputs.defenderGoldPercent)
        val targetCityLevel = inputs.targetCityLevel

        val invalidOutput = CombatOutput(
            valid = false,
            winner = FightWinner.DEFENDER,
            attackerTroopLostText = "NaN",
            defenderTroopLostText = "NaN",
            attackerPermanentLostText = "NaN",
            defenderPermanentLostText = "NaN",
            attackerGoldGainText = "NaN",
            defenderGoldGainText = "NaN"
        )

        return try {
            val troopsA = rawAttackerTroops * attackerUnitSelected
            val troopsD = rawDefenderTroops * defenderUnitSelected

            if (troopsA < 0.0 || troopsD < 0.0 || targetCityLevel < 0 ||
                attackerSurvivability < 0 || attackerSurvivability > 90 ||
                defenderSurvivability < 0 || defenderSurvivability > 90 ||
                attackerPercentage < 0 || defenderPercentage < 0 ||
                attackerGoldGainPercentage < 0 || defenderGoldGainPercentage < 0
            ) {
                return invalidOutput
            }

            val pa = 1.0 + attackerPercentage / 100.0
            val pd = 1.0 + defenderPercentage / 100.0
            val city = targetCityLevel.toDouble()
            val m0 = 1.0 + 0.03 * city
            val goldFactor = m0 + (pd - 1.0)
            val k = (175.0 / 3.0) * 1.2.pow(city)

            val winner: FightWinner
            val attackerTroopLost: Double
            val defenderTroopLost: Double
            val attackerGoldGain: Double
            val defenderGoldGain: Double

            if (troopsD <= 0.0) {
                val de = k
                val ae = troopsA * pa
                if (ae > de) {
                    winner = FightWinner.ATTACKER
                    attackerTroopLost = if (ae > 0.0) {
                        floor((0.3 * de + (0.7 * de * de) / ae) / pa)
                    } else {
                        troopsA
                    }
                } else {
                    winner = FightWinner.DEFENDER
                    attackerTroopLost = troopsA
                }
                defenderTroopLost = 0.0
                attackerGoldGain = 0.0
                defenderGoldGain = 0.0
            } else {
                val f = goldFactor + k / troopsD
                val ae = troopsA * pa
                val de = troopsD * f

                if (ae > de) {
                    winner = FightWinner.ATTACKER
                    attackerTroopLost = if (ae > 0.0) {
                        floor((0.3 * de + (0.7 * de * de) / ae) / pa)
                    } else {
                        troopsA
                    }
                    defenderTroopLost = troopsD
                } else {
                    winner = FightWinner.DEFENDER
                    attackerTroopLost = troopsA
                    defenderTroopLost = if (de > 0.0) {
                        floor((0.3 * ae + (0.7 * ae * ae) / de) / f)
                    } else {
                        troopsD
                    }
                }

                attackerGoldGain = floor(defenderTroopLost * attackerGoldGainPercentage / 100.0)
                defenderGoldGain =
                    floor(attackerTroopLost * (goldFactor / f) * defenderGoldGainPercentage / 100.0)
            }

            val attackerPermanentLost =
                floor(attackerTroopLost * (1.0 - attackerSurvivability / 100.0))
            val defenderPermanentLost =
                floor(defenderTroopLost * (1.0 - defenderSurvivability / 100.0))

            CombatOutput(
                valid = true,
                hasCalculation = troopsA > 0.0 || troopsD > 0.0,
                winner = winner,
                attackerTroopLostText = convertUnit(attackerTroopLost),
                defenderTroopLostText = convertUnit(defenderTroopLost),
                attackerPermanentLostText = convertUnit(attackerPermanentLost),
                defenderPermanentLostText = convertUnit(defenderPermanentLost),
                attackerGoldGainText = convertUnit(attackerGoldGain),
                defenderGoldGainText = convertUnit(defenderGoldGain),
                attackerTroopsRaw = troopsA,
                defenderTroopsRaw = troopsD,
                attackerTroopLostRaw = attackerTroopLost,
                defenderTroopLostRaw = defenderTroopLost,
                attackerPermanentLostRaw = attackerPermanentLost,
                defenderPermanentLostRaw = defenderPermanentLost,
                attackerGoldGainRaw = attackerGoldGain,
                defenderGoldGainRaw = defenderGoldGain,
                attackerPercentageInternal = attackerPercentage,
                defenderPercentageInternal = defenderPercentage
            )
        } catch (_: Exception) {
            invalidOutput
        }
    }
}
