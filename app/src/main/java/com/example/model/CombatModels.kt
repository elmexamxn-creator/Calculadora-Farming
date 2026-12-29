package com.example.model

const val MIN_COMBAT_CITY_LEVEL = 0
const val MAX_COMBAT_CITY_LEVEL = 999

enum class FightWinner {
    ATTACKER,
    DEFENDER
}

data class CombatInputs(
    val attackerTroops: String = "100",
    val attackerUnit: UnitKey = UnitKey.U,
    val attackerSurvivability: String = "0",   // Temerario (0..90)
    val attackerPercentage: String = "0",      // Delantero (%)
    val attackerGoldPercent: String = "100",   // Carroñero (%)

    val defenderTroops: String = "100",
    val defenderUnit: UnitKey = UnitKey.U,
    val defenderSurvivability: String = "0",   // Valiente (0..90)
    val defenderPercentage: String = "0",      // Guardián (%)
    val defenderGoldPercent: String = "100",   // Salvador (%)

    val targetCityLevel: Int = MIN_COMBAT_CITY_LEVEL
)

data class CombatOutput(
    val valid: Boolean = true,
    val hasCalculation: Boolean = false,
    val winner: FightWinner = FightWinner.DEFENDER,
    val attackerTroopLostText: String = "0",
    val defenderTroopLostText: String = "0",
    val attackerPermanentLostText: String = "0",
    val defenderPermanentLostText: String = "0",
    val attackerGoldGainText: String = "0",
    val defenderGoldGainText: String = "0",
    // Internal numeric values used by the Actualizar button (never parsed from visible text)
    val attackerTroopsRaw: Double = 0.0,
    val defenderTroopsRaw: Double = 0.0,
    val attackerTroopLostRaw: Double = 0.0,
    val defenderTroopLostRaw: Double = 0.0,
    val attackerPermanentLostRaw: Double = 0.0,
    val defenderPermanentLostRaw: Double = 0.0,
    val attackerGoldGainRaw: Double = 0.0,
    val defenderGoldGainRaw: Double = 0.0,
    val attackerPercentageInternal: Int = 0,
    val defenderPercentageInternal: Int = 0
)

data class CombatUiState(
    val inputs: CombatInputs = CombatInputs(),
    val output: CombatOutput = CombatOutput()
) {
    /**
     * Compact <= 20 char payload matching Realtime Database security rules for Enviar.
     */
    fun toShareableResult(): String {
        if (!output.valid) return ""
        val winnerTag = if (output.winner == FightWinner.ATTACKER) "ATA" else "DEF"
        return "$winnerTag ${output.attackerTroopLostText}/${output.defenderTroopLostText}".take(MAX_RESULT_LENGTH)
    }
}

val EMPTY_COMBAT_INPUTS = CombatInputs(
    attackerTroops = "0",
    attackerUnit = UnitKey.U,
    attackerSurvivability = "0",
    attackerPercentage = "0",
    attackerGoldPercent = "0",
    defenderTroops = "0",
    defenderUnit = UnitKey.U,
    defenderSurvivability = "0",
    defenderPercentage = "0",
    defenderGoldPercent = "0",
    targetCityLevel = MIN_COMBAT_CITY_LEVEL
)
