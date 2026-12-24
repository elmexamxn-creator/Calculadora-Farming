package com.example.model

import java.util.Locale

data class UserProfile(
    val uid: String,
    val nombre: String,
    val codigo: String
)

data class CompanionEntry(
    val codigo: String,
    val nombre: String,
    val uid: String
)

data class IncomingResultMessage(
    val id: String,
    val de: String,
    val deUid: String,
    val resultado: String,
    val timestamp: Long
)

data class SocialStatusFeedback(
    val text: String,
    val isError: Boolean,
    val nonce: Long = System.currentTimeMillis()
)

data class SocialUiState(
    val initialized: Boolean = false,
    val firebaseAvailable: Boolean = true,
    val isAuthenticating: Boolean = false,
    val authError: String? = null,
    val currentUid: String? = null,
    val myProfile: UserProfile? = null,
    val isRegisteringProfile: Boolean = false,
    val profileError: String? = null,
    val companions: List<CompanionEntry> = emptyList(),
    val lastCompanionCode: String? = null,
    val isAddingCompanion: Boolean = false,
    val companionError: String? = null,
    val companionAddedMessage: String? = null,
    val isSending: Boolean = false,
    val overlaySendFeedback: SocialStatusFeedback? = null,
    val pendingMessages: List<IncomingResultMessage> = emptyList(),
    val vibrationEnabled: Boolean = true
) {
    val activeIncomingMessage: IncomingResultMessage?
        get() = pendingMessages.firstOrNull()

    val lastCompanion: CompanionEntry?
        get() = companions.firstOrNull { it.codigo == lastCompanionCode }
}

const val MAX_GAME_NAME_LENGTH = 30
const val MAX_RESULT_LENGTH = 20
const val MAX_SEEN_MESSAGE_IDS = 120

private val SAFE_CODE_REGEX = Regex("^[A-Z0-9-]{3,20}$")
private val NON_ALNUM_REGEX = Regex("[^A-Z0-9]")

fun sanitizeGameName(raw: String): String =
    raw.trim().replace(Regex("\\s+"), " ").take(MAX_GAME_NAME_LENGTH)

fun isValidGameName(raw: String): Boolean {
    val clean = sanitizeGameName(raw)
    return clean.isNotEmpty() && clean.length <= MAX_GAME_NAME_LENGTH
}

fun buildCodePrefix(name: String): String {
    val normalized = name
        .uppercase(Locale.ROOT)
        .replace('Á', 'A')
        .replace('É', 'E')
        .replace('Í', 'I')
        .replace('Ó', 'O')
        .replace('Ú', 'U')
        .replace('Ü', 'U')
        .replace('Ñ', 'N')
    val clean = NON_ALNUM_REGEX.replace(normalized, "").take(10)
    return clean.ifEmpty { "USER" }
}

fun normalizeCompanionCode(raw: String): String =
    raw.trim().uppercase(Locale.ROOT)

fun isValidFirebaseCodeKey(code: String): Boolean =
    SAFE_CODE_REGEX.matches(code)
