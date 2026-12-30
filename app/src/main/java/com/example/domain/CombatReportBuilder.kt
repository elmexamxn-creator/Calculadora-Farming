package com.example.domain

import com.example.model.CombatInputs
import com.example.model.CombatOutput
import com.example.model.FightWinner
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor
import kotlin.math.pow

data class ReportInputEntry(
    val label: String,
    val value: String
)

data class ReportStep(
    val term: String,
    val meaning: String,
    val formula: String,
    val substituted: String,
    val result: String,
    val note: String? = null
)

data class ReportResultEntry(
    val label: String,
    val internalName: String,
    val formula: String,
    val substituted: String,
    val result: String,
    val note: String? = null,
    val accentRole: ResultAccentRole
)

enum class ResultAccentRole {
    NEUTRAL,
    PERMANENT,
    ATK_GOLD,
    DEF_GREEN
}

data class ReportSurvivalEntry(
    val side: String,
    val formula: String,
    val substituted: String,
    val result: String,
    val capNote: String
)

data class CombatCalculationReport(
    val attackerInputs: List<ReportInputEntry>,
    val defenderInputs: List<ReportInputEntry>,
    val cityLevelInput: ReportInputEntry,
    val steps: List<ReportStep>,
    val attackerFinalLabel: String,
    val defenderFinalLabel: String,
    val comparisonExpression: String,
    val winner: FightWinner,
    val winnerReason: String,
    val attackerResults: List<ReportResultEntry>,
    val defenderResults: List<ReportResultEntry>,
    val survivalEntries: List<ReportSurvivalEntry>
)

/**
 * Generates an exact, read-only step-by-step report mirroring every variable, branch,
 * condition, cap, and floor() rounding executed by CombatEngine.calculate().
 */
object CombatReportBuilder {

    fun formatExact(value: Double, maxDecimals: Int = 6): String {
        if (!value.isFinite()) return "NaN"
        if (value == 0.0) return "0"
        val bd = BigDecimal.valueOf(value)
        val rounded = if (bd.scale() > maxDecimals) {
            bd.setScale(maxDecimals, RoundingMode.HALF_UP)
        } else {
            bd
        }
        val plain = rounded.stripTrailingZeros().toPlainString()
        val parts = plain.split('.')
        val rawInt = parts[0]
        val negative = rawInt.startsWith('-')
        val digits = if (negative) rawInt.substring(1) else rawInt
        val grouped = buildString {
            for (i in digits.indices) {
                if (i > 0 && (digits.length - i) % 3 == 0) append(',')
                append(digits[i])
            }
        }
        val intPart = if (negative) "-$grouped" else grouped
        return if (parts.size > 1 && parts[1].isNotEmpty()) "$intPart.${parts[1]}" else intPart
    }

    fun formatQty(value: Double): String {
        if (!value.isFinite()) return "NaN"
        val safe = if (value == 0.0) 0.0 else value
        return "${CombatEngine.convertUnit(safe)} (${formatExact(safe)})"
    }

    fun formatPct(value: Int): String = "$value%"

    private fun floorNote(before: Double, after: Double): String {
        return if (before != after) {
            "Redondeo floor() aplicado: ${formatExact(before)} → ${formatExact(after)}."
        } else {
            "Redondeo floor() sin cambio (ya era entero: ${formatExact(after)})."
        }
    }

    fun build(inputs: CombatInputs, output: CombatOutput): CombatCalculationReport? {
        if (!output.valid || !output.hasCalculation) return null

        val rawAttackerTroops = CombatEngine.parseJsFloatOrZero(inputs.attackerTroops)
        val attackerUnitSelected = inputs.attackerUnit.multiplier
        val rawDefenderTroops = CombatEngine.parseJsFloatOrZero(inputs.defenderTroops)
        val defenderUnitSelected = inputs.defenderUnit.multiplier

        val attackerSurvivability = CombatEngine.parseJsIntOrZero(inputs.attackerSurvivability)
        val defenderSurvivability = CombatEngine.parseJsIntOrZero(inputs.defenderSurvivability)
        val attackerPercentage = CombatEngine.parseJsIntOrZero(inputs.attackerPercentage)
        val defenderPercentage = CombatEngine.parseJsIntOrZero(inputs.defenderPercentage)
        val attackerGoldGainPercentage = CombatEngine.parseJsIntOrZero(inputs.attackerGoldPercent)
        val defenderGoldGainPercentage = CombatEngine.parseJsIntOrZero(inputs.defenderGoldPercent)
        val targetCityLevel = inputs.targetCityLevel

        val troopsA = rawAttackerTroops * attackerUnitSelected
        val troopsD = rawDefenderTroops * defenderUnitSelected
        if (troopsA <= 0.0 && troopsD <= 0.0) return null

        // Modifiers and city-level terms (exact order in CombatEngine.calculate)
        val pa = 1.0 + attackerPercentage / 100.0
        val pd = 1.0 + defenderPercentage / 100.0
        val city = targetCityLevel.toDouble()
        val m0 = 1.0 + 0.03 * city
        val goldFactor = m0 + (pd - 1.0)
        val cityPow = 1.2.pow(city)
        val k = (175.0 / 3.0) * cityPow

        val steps = mutableListOf<ReportStep>()

        steps += ReportStep(
            term = "Validación de límites",
            meaning = "Verifica rangos permitidos antes de calcular.",
            formula = "troopsA ≥ 0, troopsD ≥ 0, city ≥ 0, 0% ≤ Temerario/Valiente ≤ 90%, demás % ≥ 0%",
            substituted = "${formatExact(troopsA)} ≥ 0, ${formatExact(troopsD)} ≥ 0, $targetCityLevel ≥ 0, " +
                "Temerario=${formatPct(attackerSurvivability)}, Valiente=${formatPct(defenderSurvivability)}, " +
                "Delantero=${formatPct(attackerPercentage)}, Guardián=${formatPct(defenderPercentage)}, " +
                "Carroñero=${formatPct(attackerGoldGainPercentage)}, Salvador=${formatPct(defenderGoldGainPercentage)}",
            result = "Válido",
            note = "Condición cumplida: ningún valor superó el tope máximo (90% en Temerario/Valiente) ni el mínimo (0)."
        )

        steps += ReportStep(
            term = "troopsA",
            meaning = "Tropas totales del Atacante convertidas con su unidad (${inputs.attackerUnit.code}).",
            formula = "rawAttackerTroops × attackerUnitSelected",
            substituted = "${formatExact(rawAttackerTroops)} × ${formatExact(attackerUnitSelected)}",
            result = formatQty(troopsA)
        )

        steps += ReportStep(
            term = "troopsD",
            meaning = "Tropas totales del Defensor convertidas con su unidad (${inputs.defenderUnit.code}).",
            formula = "rawDefenderTroops × defenderUnitSelected",
            substituted = "${formatExact(rawDefenderTroops)} × ${formatExact(defenderUnitSelected)}",
            result = formatQty(troopsD)
        )

        steps += ReportStep(
            term = "pa",
            meaning = "Multiplicador de poder del Atacante según Delantero %.",
            formula = "1 + Delantero% / 100",
            substituted = "1 + ${formatPct(attackerPercentage)} / 100",
            result = formatExact(pa),
            note = "Aquí entra Delantero %."
        )

        steps += ReportStep(
            term = "pd",
            meaning = "Multiplicador de defensa del Defensor según Guardián %.",
            formula = "1 + Guardián% / 100",
            substituted = "1 + ${formatPct(defenderPercentage)} / 100",
            result = formatExact(pd),
            note = "Aquí entra Guardián % (se usa en goldFactor y en f)."
        )

        steps += ReportStep(
            term = "m0",
            meaning = "Bonificación base de la ciudad por Nivel ciudad (+3% por nivel).",
            formula = "1 + 0.03 × city",
            substituted = "1 + 0.03 × $targetCityLevel",
            result = formatExact(m0),
            note = "Primer lugar donde entra Nivel ciudad."
        )

        steps += ReportStep(
            term = "goldFactor",
            meaning = "Factor combinado de Nivel ciudad (m0) más el bono de Guardián % (pd − 1).",
            formula = "m0 + (pd − 1)",
            substituted = "${formatExact(m0)} + (${formatExact(pd)} − 1)",
            result = formatExact(goldFactor),
            note = "Incluye Nivel ciudad y Guardián %. Se usa en f y en Salvador."
        )

        steps += ReportStep(
            term = "k",
            meaning = "Fuerza defensiva base de la ciudad escalada exponencialmente con Nivel ciudad.",
            formula = "(175 / 3) × 1.2^city",
            substituted = "${formatExact(175.0 / 3.0)} × 1.2^$targetCityLevel (${formatExact(cityPow)})",
            result = formatQty(k),
            note = "Segundo lugar donde entra Nivel ciudad."
        )

        val winner: FightWinner
        val ae: Double
        val de: Double
        val fUsed: Double?
        val attackerTroopLost: Double
        val defenderTroopLost: Double
        val attackerGoldGain: Double
        val defenderGoldGain: Double

        val atkLossFormula: String
        val atkLossSubstituted: String
        val atkLossNote: String
        val defLossFormula: String
        val defLossSubstituted: String
        val defLossNote: String
        val atkGoldFormula: String
        val atkGoldSubstituted: String
        val atkGoldNote: String
        val defGoldFormula: String
        val defGoldSubstituted: String
        val defGoldNote: String

        if (troopsD <= 0.0) {
            fUsed = null
            de = k
            ae = troopsA * pa

            steps += ReportStep(
                term = "Condición tropas defensoras",
                meaning = "Comprueba si hay tropas defendiendo la ciudad.",
                formula = "si troopsD ≤ 0",
                substituted = "${formatExact(troopsD)} ≤ 0",
                result = "Verdadero (rama sin defensor)",
                note = "No se calcula f; se asigna de = k directamente y Carroñero/Salvador = 0."
            )

            steps += ReportStep(
                term = "ae",
                meaning = "Fuerza efectiva final del Atacante.",
                formula = "troopsA × pa",
                substituted = "${formatExact(troopsA)} × ${formatExact(pa)}",
                result = formatQty(ae)
            )

            steps += ReportStep(
                term = "de",
                meaning = "Fuerza efectiva final de la ciudad sin tropas defensoras.",
                formula = "k",
                substituted = formatExact(k),
                result = formatQty(de)
            )

            if (ae > de) {
                winner = FightWinner.ATTACKER
                if (ae > 0.0) {
                    val numerator = 0.3 * de + (0.7 * de * de) / ae
                    val beforeFloor = numerator / pa
                    attackerTroopLost = floor(beforeFloor)
                    atkLossFormula = "floor((0.3 × de + (0.7 × de²) / ae) / pa)"
                    atkLossSubstituted = "floor((0.3 × ${formatExact(de)} + (0.7 × ${formatExact(de)}²) / ${formatExact(ae)}) / ${formatExact(pa)})"
                    atkLossNote = "Condición ae > 0 cumplida. ${floorNote(beforeFloor, attackerTroopLost)}"
                } else {
                    attackerTroopLost = troopsA
                    atkLossFormula = "troopsA"
                    atkLossSubstituted = formatExact(troopsA)
                    atkLossNote = "Condición ae > 0 no cumplida: pierde todas sus tropas."
                }
            } else {
                winner = FightWinner.DEFENDER
                attackerTroopLost = troopsA
                atkLossFormula = "troopsA"
                atkLossSubstituted = formatExact(troopsA)
                atkLossNote = "Gana Defensor (ae ≤ de): el Atacante pierde todas sus tropas."
            }

            defenderTroopLost = 0.0
            defLossFormula = "0"
            defLossSubstituted = "0"
            defLossNote = "Condición troopsD ≤ 0: no hay tropas defensoras que perder."

            attackerGoldGain = 0.0
            atkGoldFormula = "0"
            atkGoldSubstituted = "0 (Carroñero ${formatPct(attackerGoldGainPercentage)} no se aplica con troopsD ≤ 0)"
            atkGoldNote = "Condición troopsD ≤ 0: ganancia forzada a 0."

            defenderGoldGain = 0.0
            defGoldFormula = "0"
            defGoldSubstituted = "0 (Salvador ${formatPct(defenderGoldGainPercentage)} no se aplica con troopsD ≤ 0)"
            defGoldNote = "Condición troopsD ≤ 0: ganancia forzada a 0."
        } else {
            val f = goldFactor + k / troopsD
            fUsed = f
            ae = troopsA * pa
            de = troopsD * f

            steps += ReportStep(
                term = "Condición tropas defensoras",
                meaning = "Comprueba si hay tropas defendiendo la ciudad.",
                formula = "si troopsD ≤ 0",
                substituted = "${formatExact(troopsD)} ≤ 0",
                result = "Falso (rama con defensor)",
                note = "Se calcula el factor defensivo f y se evalúan las ganancias Carroñero % y Salvador %."
            )

            steps += ReportStep(
                term = "f",
                meaning = "Factor defensivo total por tropa (ciudad + Guardián % + k repartida entre troopsD).",
                formula = "goldFactor + k / troopsD",
                substituted = "${formatExact(goldFactor)} + ${formatExact(k)} / ${formatExact(troopsD)}",
                result = formatExact(f)
            )

            steps += ReportStep(
                term = "ae",
                meaning = "Fuerza efectiva final del Atacante.",
                formula = "troopsA × pa",
                substituted = "${formatExact(troopsA)} × ${formatExact(pa)}",
                result = formatQty(ae)
            )

            steps += ReportStep(
                term = "de",
                meaning = "Fuerza efectiva final del Defensor.",
                formula = "troopsD × f",
                substituted = "${formatExact(troopsD)} × ${formatExact(f)}",
                result = formatQty(de)
            )

            if (ae > de) {
                winner = FightWinner.ATTACKER
                if (ae > 0.0) {
                    val numerator = 0.3 * de + (0.7 * de * de) / ae
                    val beforeFloor = numerator / pa
                    attackerTroopLost = floor(beforeFloor)
                    atkLossFormula = "floor((0.3 × de + (0.7 × de²) / ae) / pa)"
                    atkLossSubstituted = "floor((0.3 × ${formatExact(de)} + (0.7 × ${formatExact(de)}²) / ${formatExact(ae)}) / ${formatExact(pa)})"
                    atkLossNote = "Condición ae > 0 cumplida. ${floorNote(beforeFloor, attackerTroopLost)}"
                } else {
                    attackerTroopLost = troopsA
                    atkLossFormula = "troopsA"
                    atkLossSubstituted = formatExact(troopsA)
                    atkLossNote = "Condición ae > 0 no cumplida: pierde todas sus tropas."
                }
                defenderTroopLost = troopsD
                defLossFormula = "troopsD"
                defLossSubstituted = formatExact(troopsD)
                defLossNote = "Gana Atacante (ae > de): el Defensor pierde todas sus tropas."
            } else {
                winner = FightWinner.DEFENDER
                attackerTroopLost = troopsA
                atkLossFormula = "troopsA"
                atkLossSubstituted = formatExact(troopsA)
                atkLossNote = "Gana Defensor (ae ≤ de): el Atacante pierde todas sus tropas."

                if (de > 0.0) {
                    val numerator = 0.3 * ae + (0.7 * ae * ae) / de
                    val beforeFloor = numerator / f
                    defenderTroopLost = floor(beforeFloor)
                    defLossFormula = "floor((0.3 × ae + (0.7 × ae²) / de) / f)"
                    defLossSubstituted = "floor((0.3 × ${formatExact(ae)} + (0.7 × ${formatExact(ae)}²) / ${formatExact(de)}) / ${formatExact(f)})"
                    defLossNote = "Condición de > 0 cumplida. ${floorNote(beforeFloor, defenderTroopLost)}"
                } else {
                    defenderTroopLost = troopsD
                    defLossFormula = "troopsD"
                    defLossSubstituted = formatExact(troopsD)
                    defLossNote = "Condición de > 0 no cumplida: pierde todas sus tropas."
                }
            }

            val rawAtkGold = defenderTroopLost * attackerGoldGainPercentage / 100.0
            attackerGoldGain = floor(rawAtkGold)
            atkGoldFormula = "floor(defenderTroopLost × Carroñero% / 100)"
            atkGoldSubstituted = "floor(${formatExact(defenderTroopLost)} × ${formatPct(attackerGoldGainPercentage)} / 100)"
            atkGoldNote = "Aquí entra Carroñero %. ${floorNote(rawAtkGold, attackerGoldGain)}"

            val ratio = goldFactor / f
            val rawDefGold = attackerTroopLost * ratio * defenderGoldGainPercentage / 100.0
            defenderGoldGain = floor(rawDefGold)
            defGoldFormula = "floor(attackerTroopLost × (goldFactor / f) × Salvador% / 100)"
            defGoldSubstituted = "floor(${formatExact(attackerTroopLost)} × (${formatExact(goldFactor)} / ${formatExact(f)}) × ${formatPct(defenderGoldGainPercentage)} / 100)"
            defGoldNote = "Aquí entra Salvador % (con goldFactor / f = ${formatExact(ratio)}). ${floorNote(rawDefGold, defenderGoldGain)}"
        }

        // Permanent losses (always executed after branch)
        val rawAtkPerm = attackerTroopLost * (1.0 - attackerSurvivability / 100.0)
        val attackerPermanentLost = floor(rawAtkPerm)
        val rawDefPerm = defenderTroopLost * (1.0 - defenderSurvivability / 100.0)
        val defenderPermanentLost = floor(rawDefPerm)

        steps += ReportStep(
            term = "Porcentajes posteriores a la comparación",
            meaning = "Los porcentajes restantes se aplican directamente en los resultados finales (ver sección 4).",
            formula = "Carroñero % → attackerGoldGain | Salvador % → defenderGoldGain | Temerario % → attackerPermanentLost | Valiente % → defenderPermanentLost",
            substituted = "Carroñero=${formatPct(attackerGoldGainPercentage)}, Salvador=${formatPct(defenderGoldGainPercentage)}, " +
                "Temerario=${formatPct(attackerSurvivability)}, Valiente=${formatPct(defenderSurvivability)}" +
                (if (fUsed != null) ", f=${formatExact(fUsed)}" else ", sin f"),
            result = "Aplicados en sección 4"
        )

        val comparisonExpression = when {
            ae > de -> "${formatQty(ae)} > ${formatQty(de)}"
            ae < de -> "${formatQty(ae)} < ${formatQty(de)}"
            else -> "${formatQty(ae)} = ${formatQty(de)}"
        }
        val winnerReason = when {
            ae > de -> "Como ae > de se cumple, gana ATACANTE."
            ae < de -> "Como ae > de NO se cumple (ae < de), gana DEFENSOR."
            else -> "Como ae y de son iguales, la condición estricta ae > de es falsa; en empate gana DEFENSOR."
        }

        // Surviving troops (informational only — never written to any field)
        val atkSurvRaw = troopsA - attackerTroopLost
        val atkSurvClamped = atkSurvRaw.coerceAtLeast(0.0)
        val defSurvRaw = troopsD - defenderTroopLost
        val defSurvClamped = defSurvRaw.coerceAtLeast(0.0)

        return CombatCalculationReport(
            attackerInputs = listOf(
                ReportInputEntry("Tropas", "${formatQty(troopsA)} [${inputs.attackerUnit.code}]"),
                ReportInputEntry("Temerario %", formatPct(attackerSurvivability)),
                ReportInputEntry("Delantero %", formatPct(attackerPercentage)),
                ReportInputEntry("Carroñero %", formatPct(attackerGoldGainPercentage))
            ),
            defenderInputs = listOf(
                ReportInputEntry("Tropas", "${formatQty(troopsD)} [${inputs.defenderUnit.code}]"),
                ReportInputEntry("Valiente %", formatPct(defenderSurvivability)),
                ReportInputEntry("Guardián %", formatPct(defenderPercentage)),
                ReportInputEntry("Salvador %", formatPct(defenderGoldGainPercentage))
            ),
            cityLevelInput = ReportInputEntry("Nivel ciudad", targetCityLevel.toString()),
            steps = steps,
            attackerFinalLabel = "Atacante (ae) = ${formatQty(ae)}",
            defenderFinalLabel = "Defensor (de) = ${formatQty(de)}",
            comparisonExpression = comparisonExpression,
            winner = winner,
            winnerReason = winnerReason,
            attackerResults = listOf(
                ReportResultEntry(
                    label = "Temerario",
                    internalName = "attackerTroopLost",
                    formula = atkLossFormula,
                    substituted = atkLossSubstituted,
                    result = formatQty(attackerTroopLost),
                    note = atkLossNote,
                    accentRole = ResultAccentRole.NEUTRAL
                ),
                ReportResultEntry(
                    label = "Permanentes",
                    internalName = "attackerPermanentLost",
                    formula = "floor(attackerTroopLost × (1 − Temerario% / 100))",
                    substituted = "floor(${formatExact(attackerTroopLost)} × (1 − ${formatPct(attackerSurvivability)} / 100))",
                    result = formatQty(attackerPermanentLost),
                    note = "Aquí entra Temerario %. ${floorNote(rawAtkPerm, attackerPermanentLost)}",
                    accentRole = ResultAccentRole.PERMANENT
                ),
                ReportResultEntry(
                    label = "Carroñero",
                    internalName = "attackerGoldGain",
                    formula = atkGoldFormula,
                    substituted = atkGoldSubstituted,
                    result = formatQty(attackerGoldGain),
                    note = atkGoldNote,
                    accentRole = ResultAccentRole.ATK_GOLD
                )
            ),
            defenderResults = listOf(
                ReportResultEntry(
                    label = "Valiente",
                    internalName = "defenderTroopLost",
                    formula = defLossFormula,
                    substituted = defLossSubstituted,
                    result = formatQty(defenderTroopLost),
                    note = defLossNote,
                    accentRole = ResultAccentRole.NEUTRAL
                ),
                ReportResultEntry(
                    label = "Permanentes",
                    internalName = "defenderPermanentLost",
                    formula = "floor(defenderTroopLost × (1 − Valiente% / 100))",
                    substituted = "floor(${formatExact(defenderTroopLost)} × (1 − ${formatPct(defenderSurvivability)} / 100))",
                    result = formatQty(defenderPermanentLost),
                    note = "Aquí entra Valiente %. ${floorNote(rawDefPerm, defenderPermanentLost)}",
                    accentRole = ResultAccentRole.PERMANENT
                ),
                ReportResultEntry(
                    label = "Salvador",
                    internalName = "defenderGoldGain",
                    formula = defGoldFormula,
                    substituted = defGoldSubstituted,
                    result = formatQty(defenderGoldGain),
                    note = defGoldNote,
                    accentRole = ResultAccentRole.DEF_GREEN
                )
            ),
            survivalEntries = listOf(
                ReportSurvivalEntry(
                    side = "Atacante",
                    formula = "max(0, Tropas − Temerario)",
                    substituted = "max(0, ${formatExact(troopsA)} − ${formatExact(attackerTroopLost)})",
                    result = formatQty(atkSurvClamped),
                    capNote = if (atkSurvRaw < 0.0) {
                        "Tope mínimo 0 aplicado (diferencia previa: ${formatExact(atkSurvRaw)})."
                    } else {
                        "Tope mínimo 0 no aplicado (resultado ≥ 0)."
                    }
                ),
                ReportSurvivalEntry(
                    side = "Defensor",
                    formula = "max(0, Tropas − Valiente)",
                    substituted = "max(0, ${formatExact(troopsD)} − ${formatExact(defenderTroopLost)})",
                    result = formatQty(defSurvClamped),
                    capNote = if (defSurvRaw < 0.0) {
                        "Tope mínimo 0 aplicado (diferencia previa: ${formatExact(defSurvRaw)})."
                    } else {
                        "Tope mínimo 0 no aplicado (resultado ≥ 0)."
                    }
                )
            )
        )
    }
}
