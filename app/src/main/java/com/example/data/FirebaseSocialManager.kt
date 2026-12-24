package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.CompanionEntry
import com.example.model.IncomingResultMessage
import com.example.model.MAX_GAME_NAME_LENGTH
import com.example.model.MAX_RESULT_LENGTH
import com.example.model.MAX_SEEN_MESSAGE_IDS
import com.example.model.SocialStatusFeedback
import com.example.model.SocialUiState
import com.example.model.UserProfile
import com.example.model.buildCodePrefix
import com.example.model.isValidFirebaseCodeKey
import com.example.model.isValidGameName
import com.example.model.normalizeCompanionCode
import com.example.model.sanitizeGameName
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.ktx.auth
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.random.Random

/**
 * Coordinates private peer-to-peer result sharing via Firebase Anonymous Auth
 * and Realtime Database strictly honoring the project's security rules:
 * - Reads ONLY exact path `codigos/{codigo}` (never lists root `codigos`)
 * - Writes ONLY `{ uid, nombre }` under `codigos/{codigo}`
 * - Pushes ONLY `{ de, deUid, resultado, timestamp }` to `bandejas/{uidDestino}`
 * - Listens/deletes ONLY inside own inbox `bandejas/{miUid}`
 */
object FirebaseSocialManager {

    private const val NODE_CODIGOS = "codigos"
    private const val NODE_BANDEJAS = "bandejas"
    private const val MAX_CODE_ATTEMPTS = 12
    private const val SEND_TIMEOUT_MS = 10_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var prefsRepo: SocialPreferencesRepository? = null

    @Volatile
    private var initialized = false

    private var activeConsumers = 0
    private var inboxRef: DatabaseReference? = null
    private var inboxListener: ChildEventListener? = null
    private var listeningUid: String? = null

    private val seenMessageIds = LinkedHashSet<String>()

    private val _socialState = MutableStateFlow(SocialUiState())
    val socialState: StateFlow<SocialUiState> = _socialState.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val ctx = context.applicationContext
            appContext = ctx
            val repo = SocialPreferencesRepository(ctx)
            prefsRepo = repo
            initialized = true

            val firebaseReady = runCatching {
                FirebaseApp.initializeApp(ctx) != null || FirebaseApp.getApps(ctx).isNotEmpty()
            }.getOrDefault(false)

            _socialState.update {
                it.copy(
                    firebaseAvailable = firebaseReady,
                    authError = if (!firebaseReady) {
                        "Falta configurar app/google-services.json para usar el envío privado."
                    } else {
                        null
                    }
                )
            }

            scope.launch {
                val persisted = repo.load()
                seenMessageIds.clear()
                seenMessageIds.addAll(persisted.seenMessageIds)
                _socialState.update {
                    it.copy(
                        initialized = true,
                        myProfile = persisted.profile,
                        currentUid = persisted.profile?.uid,
                        companions = persisted.companions,
                        lastCompanionCode = persisted.lastCompanionCode,
                        vibrationEnabled = persisted.vibrationEnabled
                    )
                }
                if (firebaseReady) {
                    authenticateSilently()
                }
            }
        }
    }

    fun attachConsumer(context: Context) {
        ensureInitialized(context)
        activeConsumers += 1
        startInboxListenerIfReady()
    }

    fun detachConsumer() {
        activeConsumers = (activeConsumers - 1).coerceAtLeast(0)
        if (activeConsumers == 0) {
            stopInboxListener()
        }
    }

    fun retryAuth() {
        val ctx = appContext ?: return
        val ready = runCatching {
            FirebaseApp.initializeApp(ctx) != null || FirebaseApp.getApps(ctx).isNotEmpty()
        }.getOrDefault(false)
        if (!ready) {
            _socialState.update {
                it.copy(
                    firebaseAvailable = false,
                    authError = "Falta configurar app/google-services.json para usar el envío privado."
                )
            }
            return
        }
        _socialState.update { it.copy(firebaseAvailable = true, authError = null) }
        authenticateSilently()
    }

    private fun authenticateSilently() {
        val auth = runCatching { Firebase.auth }.getOrNull() ?: run {
            _socialState.update {
                it.copy(authError = "No se pudo inicializar Firebase Auth.")
            }
            return
        }

        val existingUser = auth.currentUser
        if (existingUser != null) {
            onAuthenticated(existingUser.uid)
            return
        }

        if (_socialState.value.isAuthenticating) return
        _socialState.update { it.copy(isAuthenticating = true, authError = null) }

        auth.signInAnonymously()
            .addOnSuccessListener { result ->
                val uid = result.user?.uid
                if (uid != null) {
                    onAuthenticated(uid)
                } else {
                    _socialState.update {
                        it.copy(
                            isAuthenticating = false,
                            authError = "No se pudo obtener tu sesión anónima."
                        )
                    }
                }
            }
            .addOnFailureListener {
                _socialState.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = "No se pudo conectar con Firebase Auth. Revisa internet y que Auth Anónimo esté activo."
                    )
                }
            }
    }

    private fun onAuthenticated(uid: String) {
        _socialState.update { state ->
            // If user reinstalled or session rotated vs stored profile, keep uid synced cleanly
            val profileNeedsReset = state.myProfile != null && state.myProfile.uid != uid
            state.copy(
                isAuthenticating = false,
                authError = null,
                currentUid = uid,
                myProfile = if (profileNeedsReset) null else state.myProfile
            )
        }
        startInboxListenerIfReady()
    }

    fun registerProfile(rawName: String) {
        if (!isValidGameName(rawName)) {
            _socialState.update {
                it.copy(profileError = "Escribe un nombre de 1 a $MAX_GAME_NAME_LENGTH caracteres.")
            }
            return
        }
        val ctx = appContext ?: return
        if (!_socialState.value.firebaseAvailable) {
            _socialState.update {
                it.copy(profileError = "Falta configurar app/google-services.json.")
            }
            return
        }
        if (!hasInternetConnection(ctx)) {
            _socialState.update { it.copy(profileError = "Sin internet. Intenta nuevamente.") }
            return
        }
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid == null) {
            _socialState.update { it.copy(profileError = "Conectando con Firebase, espera un momento...") }
            authenticateSilently()
            return
        }

        val cleanName = sanitizeGameName(rawName)
        val prefix = buildCodePrefix(cleanName)
        _socialState.update { it.copy(isRegisteringProfile = true, profileError = null) }

        scope.launch {
            val db = runCatching { Firebase.database.reference }.getOrNull()
            if (db == null) {
                _socialState.update {
                    it.copy(
                        isRegisteringProfile = false,
                        profileError = "No se pudo conectar con Realtime Database."
                    )
                }
                return@launch
            }

            var chosenCode: String? = null
            for (attempt in 0 until MAX_CODE_ATTEMPTS) {
                val candidate = "$prefix-${Random.nextInt(1000, 10000)}"
                val exists = checkCodeExists(db, candidate)
                if (exists == null) {
                    _socialState.update {
                        it.copy(
                            isRegisteringProfile = false,
                            profileError = "Error de conexión o permisos en Firebase."
                        )
                    }
                    return@launch
                }
                if (!exists) {
                    chosenCode = candidate
                    break
                }
            }

            if (chosenCode == null) {
                _socialState.update {
                    it.copy(
                        isRegisteringProfile = false,
                        profileError = "No se pudo generar un código libre. Intenta de nuevo."
                    )
                }
                return@launch
            }

            val payload = mapOf<String, Any>(
                "uid" to uid,
                "nombre" to cleanName
            )
            val saved = writeExactCode(db, chosenCode, payload)
            if (!saved) {
                _socialState.update {
                    it.copy(
                        isRegisteringProfile = false,
                        profileError = "No se pudo registrar tu código en Firebase."
                    )
                }
                return@launch
            }

            val profile = UserProfile(uid = uid, nombre = cleanName, codigo = chosenCode)
            prefsRepo?.saveProfile(profile)
            _socialState.update {
                it.copy(
                    isRegisteringProfile = false,
                    profileError = null,
                    currentUid = uid,
                    myProfile = profile
                )
            }
            startInboxListenerIfReady()
        }
    }

    fun addCompanionByCode(rawCode: String) {
        val code = normalizeCompanionCode(rawCode)
        if (!isValidFirebaseCodeKey(code)) {
            _socialState.update {
                it.copy(
                    companionError = "Código inválido. Ejemplo: PEDRO-7390",
                    companionAddedMessage = null
                )
            }
            return
        }
        val myCode = _socialState.value.myProfile?.codigo
        if (myCode != null && code == myCode) {
            _socialState.update {
                it.copy(
                    companionError = "Ese es tu propio código.",
                    companionAddedMessage = null
                )
            }
            return
        }
        if (_socialState.value.companions.any { it.codigo == code }) {
            _socialState.update {
                it.copy(
                    companionError = "Ese compañero ya está en tu lista.",
                    companionAddedMessage = null
                )
            }
            return
        }
        val ctx = appContext ?: return
        if (!_socialState.value.firebaseAvailable) {
            _socialState.update {
                it.copy(
                    companionError = "Falta configurar app/google-services.json.",
                    companionAddedMessage = null
                )
            }
            return
        }
        if (!hasInternetConnection(ctx)) {
            _socialState.update {
                it.copy(
                    companionError = "Sin internet. No se pudo verificar el código.",
                    companionAddedMessage = null
                )
            }
            return
        }
        if (runCatching { Firebase.auth.currentUser?.uid }.getOrNull() == null) {
            _socialState.update {
                it.copy(
                    companionError = "Sesión aún conectándose. Intenta en unos segundos.",
                    companionAddedMessage = null
                )
            }
            authenticateSilently()
            return
        }

        _socialState.update {
            it.copy(
                isAddingCompanion = true,
                companionError = null,
                companionAddedMessage = null
            )
        }

        val db = runCatching { Firebase.database.reference }.getOrNull() ?: run {
            _socialState.update {
                it.copy(
                    isAddingCompanion = false,
                    companionError = "No se pudo conectar con Realtime Database."
                )
            }
            return
        }

        // Read strictly the exact path `codigos/{codigo}` (never the root `codigos` node).
        db.child(NODE_CODIGOS).child(code).get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.exists()) {
                    _socialState.update {
                        it.copy(
                            isAddingCompanion = false,
                            companionError = "Ese código no existe",
                            companionAddedMessage = null
                        )
                    }
                    return@addOnSuccessListener
                }
                val destUid = snapshot.child("uid").getValue(String::class.java)?.trim().orEmpty()
                val destName = snapshot.child("nombre").getValue(String::class.java)?.trim().orEmpty()
                if (destUid.isEmpty() || destName.isEmpty()) {
                    _socialState.update {
                        it.copy(
                            isAddingCompanion = false,
                            companionError = "Ese código no existe",
                            companionAddedMessage = null
                        )
                    }
                    return@addOnSuccessListener
                }

                val entry = CompanionEntry(
                    codigo = code,
                    nombre = destName.take(MAX_GAME_NAME_LENGTH),
                    uid = destUid
                )
                val updatedList = (_socialState.value.companions + entry)
                    .distinctBy { it.codigo }
                val updatedLast = _socialState.value.lastCompanionCode ?: entry.codigo

                _socialState.update {
                    it.copy(
                        isAddingCompanion = false,
                        companionError = null,
                        companionAddedMessage = "Agregado: ${entry.nombre}",
                        companions = updatedList,
                        lastCompanionCode = updatedLast
                    )
                }
                scope.launch {
                    prefsRepo?.saveCompanions(updatedList)
                    prefsRepo?.saveLastCompanionCode(updatedLast)
                }
            }
            .addOnFailureListener {
                _socialState.update {
                    it.copy(
                        isAddingCompanion = false,
                        companionError = "No se pudo consultar el código. Revisa tu conexión.",
                        companionAddedMessage = null
                    )
                }
            }
    }

    fun removeCompanion(code: String) {
        val updatedList = _socialState.value.companions.filterNot { it.codigo == code }
        val updatedLast = if (_socialState.value.lastCompanionCode == code) {
            updatedList.firstOrNull()?.codigo
        } else {
            _socialState.value.lastCompanionCode
        }
        _socialState.update {
            it.copy(
                companions = updatedList,
                lastCompanionCode = updatedLast,
                companionError = null,
                companionAddedMessage = null
            )
        }
        scope.launch {
            prefsRepo?.saveCompanions(updatedList)
            prefsRepo?.saveLastCompanionCode(updatedLast)
        }
    }

    fun clearCompanionMessages() {
        _socialState.update {
            it.copy(companionError = null, companionAddedMessage = null)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _socialState.update { it.copy(vibrationEnabled = enabled) }
        scope.launch {
            prefsRepo?.saveVibrationEnabled(enabled)
        }
    }

    fun clearOverlaySendFeedback() {
        _socialState.update { it.copy(overlaySendFeedback = null) }
    }

    /**
     * Sends ONLY the 4 required fields (`de`, `deUid`, `resultado`, `timestamp`)
     * using `.push()` under `bandejas/{destUid}`. Never includes calculator inputs.
     */
    fun sendResultToCompanion(companion: CompanionEntry, resultText: String?) {
        val cleanResult = resultText?.trim().orEmpty()
        if (cleanResult.isEmpty()) {
            postFeedback("Calcula un resultado primero", isError = true)
            return
        }
        if (cleanResult.length > MAX_RESULT_LENGTH) {
            postFeedback("Resultado demasiado largo", isError = true)
            return
        }
        val profile = _socialState.value.myProfile
        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: profile?.uid
        if (profile == null || myUid.isNullOrBlank()) {
            postFeedback("Crea tu código en la app primero", isError = true)
            return
        }
        if (!_socialState.value.firebaseAvailable) {
            postFeedback("Falta google-services.json", isError = true)
            return
        }
        val ctx = appContext ?: return
        if (!hasInternetConnection(ctx)) {
            postFeedback("Sin internet, no se envió", isError = true)
            return
        }

        // Remember last chosen companion for one-tap direct sending next time
        _socialState.update {
            it.copy(
                lastCompanionCode = companion.codigo,
                isSending = true,
                overlaySendFeedback = null
            )
        }
        scope.launch {
            prefsRepo?.saveLastCompanionCode(companion.codigo)
        }

        val db = runCatching { Firebase.database.reference }.getOrNull()
        if (db == null) {
            _socialState.update { it.copy(isSending = false) }
            postFeedback("Sin internet, no se envió", isError = true)
            return
        }

        val payload = mapOf<String, Any>(
            "de" to profile.nombre.take(MAX_GAME_NAME_LENGTH),
            "deUid" to myUid,
            "resultado" to cleanResult,
            "timestamp" to ServerValue.TIMESTAMP
        )

        scope.launch {
            val sent = withTimeoutOrNull(SEND_TIMEOUT_MS) {
                pushMessageToInbox(db, companion.uid, payload)
            } ?: false

            _socialState.update { it.copy(isSending = false) }
            if (sent) {
                postFeedback("Enviado a ${companion.nombre} ✓", isError = false)
            } else {
                postFeedback("Sin internet, no se envió", isError = true)
            }
        }
    }

    fun dismissIncomingMessage(messageId: String) {
        seenMessageIds.add(messageId)
        trimSeenMessageIds()
        _socialState.update { state ->
            state.copy(pendingMessages = state.pendingMessages.filterNot { it.id == messageId })
        }
        scope.launch {
            prefsRepo?.saveSeenMessageIds(seenMessageIds.toList())
        }
        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            ?: _socialState.value.currentUid
            ?: return
        runCatching {
            Firebase.database.reference
                .child(NODE_BANDEJAS)
                .child(myUid)
                .child(messageId)
                .removeValue()
        }
    }

    private fun startInboxListenerIfReady() {
        if (activeConsumers <= 0) return
        if (!_socialState.value.firebaseAvailable) return
        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        if (listeningUid == myUid && inboxListener != null) return

        stopInboxListener()

        val ref = runCatching {
            Firebase.database.reference.child(NODE_BANDEJAS).child(myUid)
        }.getOrNull() ?: return

        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val id = snapshot.key ?: return
                if (seenMessageIds.contains(id)) {
                    // Clean up already-handled message silently so it never lingers
                    runCatching { ref.child(id).removeValue() }
                    return
                }
                val de = snapshot.child("de").getValue(String::class.java)
                    ?.trim()
                    ?.take(MAX_GAME_NAME_LENGTH)
                    .orEmpty()
                val deUid = snapshot.child("deUid").getValue(String::class.java)?.trim().orEmpty()
                val resultado = snapshot.child("resultado").getValue(String::class.java)
                    ?.trim()
                    ?.take(MAX_RESULT_LENGTH)
                    .orEmpty()
                val timestamp = snapshot.child("timestamp").getValue(Long::class.java) ?: 0L

                if (de.isEmpty() || resultado.isEmpty()) return

                val msg = IncomingResultMessage(
                    id = id,
                    de = de,
                    deUid = deUid,
                    resultado = resultado,
                    timestamp = timestamp
                )
                var added = false
                _socialState.update { state ->
                    if (state.pendingMessages.any { it.id == id }) {
                        state
                    } else {
                        added = true
                        state.copy(pendingMessages = state.pendingMessages + msg)
                    }
                }
                if (added && _socialState.value.vibrationEnabled) {
                    vibrateShort()
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) = Unit

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val id = snapshot.key ?: return
                _socialState.update { state ->
                    state.copy(pendingMessages = state.pendingMessages.filterNot { it.id == id })
                }
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) = Unit

            override fun onCancelled(error: DatabaseError) {
                // Keep UI calm; will re-attach on next resume/start
            }
        }

        inboxRef = ref
        inboxListener = listener
        listeningUid = myUid
        ref.addChildEventListener(listener)
    }

    private fun stopInboxListener() {
        val ref = inboxRef
        val listener = inboxListener
        if (ref != null && listener != null) {
            runCatching { ref.removeEventListener(listener) }
        }
        inboxRef = null
        inboxListener = null
        listeningUid = null
    }

    private fun postFeedback(text: String, isError: Boolean) {
        _socialState.update {
            it.copy(overlaySendFeedback = SocialStatusFeedback(text = text, isError = isError))
        }
    }

    private fun trimSeenMessageIds() {
        while (seenMessageIds.size > MAX_SEEN_MESSAGE_IDS) {
            val first = seenMessageIds.firstOrNull() ?: break
            seenMessageIds.remove(first)
        }
    }

    private suspend fun checkCodeExists(db: DatabaseReference, code: String): Boolean? =
        suspendCancellableCoroutine { cont ->
            db.child(NODE_CODIGOS).child(code).get()
                .addOnSuccessListener { snapshot ->
                    if (cont.isActive) cont.resume(snapshot.exists())
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    private suspend fun writeExactCode(
        db: DatabaseReference,
        code: String,
        payload: Map<String, Any>
    ): Boolean = suspendCancellableCoroutine { cont ->
        db.child(NODE_CODIGOS).child(code).setValue(payload)
            .addOnSuccessListener {
                if (cont.isActive) cont.resume(true)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(false)
            }
    }

    private suspend fun pushMessageToInbox(
        db: DatabaseReference,
        destUid: String,
        payload: Map<String, Any>
    ): Boolean = suspendCancellableCoroutine { cont ->
        db.child(NODE_BANDEJAS).child(destUid).push().setValue(payload)
            .addOnSuccessListener {
                if (cont.isActive) cont.resume(true)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(false)
            }
    }

    private fun hasInternetConnection(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun vibrateShort() {
        val ctx = appContext ?: return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Vibrator::class.java)
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(85L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(85L)
            }
        }
    }
}
