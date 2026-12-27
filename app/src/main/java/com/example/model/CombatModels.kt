package com.example.model

enum class FightWinner {
    ATTACKER,
    DEFENDER
}

data class CombatInputs(
    val attackerTroops: String = "100",
    val attackerUnit: UnitKey = UnitKey.U,
    val attackerSurvivability: String = "0",   // Temerario (0..90)
    val attackerPercentage: String = "",       // Delantero (%)
    val attackerGoldPercent: String = "100",   // Carroñero (%)

    val defenderTroops: String = "100",
    val defenderUnit: UnitKey = UnitKey.U,
    val defenderSurvivability: String = "0",   // Valiente (0..90)
    val defenderPercentage: String = "0",      // Guardián (%)
    val defenderGoldPercent: String = "100",   // Salvador (%)

    val targetCityLevel: Int = 0
)

data class CombatOutput(
    val valid: Boolean = true,
    val winner: FightWinner = FightWinner.DEFENDER,
    val attackerTroopLostText: String = "0",
    val defenderTroopLostText: String = "0",
    val attackerPermanentLostText: String = "0",
    val defenderPermanentLostText: String = "0",
    val attackerGoldGainText: String = "0",
    val defenderGoldGainText: String = "0"
)

data class CombatUiState(
    val inputs: CombatInputs = CombatInputs(),
    val output: CombatOutput = CombatOutput()
) {
    fun toClipboardText(): String {
        if (!output.valid) return "NaN"
        val winnerLabel = if (output.winner == FightWinner.ATTACKER) "ATACANTE" else "DEFENSOR"
        return "Gana: $winnerLabel | Pérdidas: ${output.attackerTroopLostText}/${output.defenderTroopLostText} | Permanentes: ${output.attackerPermanentLostText}/${output.defenderPermanentLostText} | Oro: ${output.attackerGoldGainText}/${output.defenderGoldGainText}"
    }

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
    attackerTroops = "",
    attackerUnit = UnitKey.U,
    attackerSurvivability = "0",
    attackerPercentage = "",
    attackerGoldPercent = "0",
    defenderTroops = "",
    defenderUnit = UnitKey.U,
    defenderSurvivability = "0",
    defenderPercentage = "0",
    defenderGoldPercent = "0",
    targetCityLevel = 0
)
