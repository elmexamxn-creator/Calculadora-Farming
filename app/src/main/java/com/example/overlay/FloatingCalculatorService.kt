package com.example.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.FirebaseSocialManager
import com.example.model.BASE_OVERLAY_WIDTH_DP
import com.example.model.MAX_WINDOW_SCALE
import com.example.model.MIN_WINDOW_SCALE
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
import com.example.model.SCALE_LARGE
import com.example.model.SCALE_MEDIUM
import com.example.ui.theme.CalcFlotanteTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class FloatingCalculatorService : Service() {

    companion object {
        private const val ACTION_START = "com.example.overlay.ACTION_START"
        private const val ACTION_STOP = "com.example.overlay.ACTION_STOP"
        private const val EXTRA_INITIAL_MODE = "extra_initial_mode"
        private const val CHANNEL_ID = "calc_flotante_overlay"
        private const val NOTIFICATION_ID = 4102

        private const val SCALE_STEP_SINGLE_TAP = 0.10f

        private const val OPEN_FLAGS_NON_FOCUSABLE =
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        private const val OPEN_FLAGS_FOCUSABLE =
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        fun start(context: Context, initialMode: OverlayMode = OverlayMode.BUBBLE) {
            val intent = Intent(context, FloatingCalculatorService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_INITIAL_MODE, initialMode.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingCalculatorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    /**
     * Root overlay container that intercepts bottom-right corner drags and outside touches
     * at the native dispatchTouchEvent level — guaranteeing 1:1 finger tracking with zero
     * Compose interception, zero feedback loop, and immediate stop on ACTION_UP/ACTION_CANCEL.
     */
    private inner class OverlayRootContainer(context: Context) : FrameLayout(context) {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> {
                    if (isInputFocusableState.value) {
                        clearFocusNonceState.intValue += 1
                        hideKeyboardAndReleaseFocus()
                    }
                    return false
                }

                MotionEvent.ACTION_DOWN -> {
                    if (lastAppliedMode == OverlayMode.OPEN && isInBottomRightResizeZone(event.x, event.y)) {
                        hideKeyboardAndReleaseFocus()
                        resizeStartRawX = event.rawX
                        resizeStartRawY = event.rawY
                        resizeStartScale = currentScale
                        isCornerResizing = true
                        return true
                    }
                }

                MotionEvent.ACTION_MOVE -> {
                    if (isCornerResizing) {
                        updateCornerResize(event.rawX, event.rawY)
                        return true
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isCornerResizing) {
                        endCornerResize()
                        return true
                    }
                }
            }
            return super.dispatchTouchEvent(event)
        }

        private fun isInBottomRightResizeZone(localX: Float, localY: Float): Boolean {
            if (width <= 0 || height <= 0) return false
            val density = resources.displayMetrics.density
            // Generous corner grab zone scaled with the window (never swallows Historial taps)
            val zonePx = (30f * density * currentScale).coerceAtLeast(30f * density)
            return localX >= (width - zonePx) && localY >= (height - zonePx)
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var clipboardManager: ClipboardManager
    private lateinit var inputMethodManager: InputMethodManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val overlayLifecycleOwner = OverlayLifecycleOwner()

    private var overlayRoot: OverlayRootContainer? = null
    private var currentParams: WindowManager.LayoutParams? = null
    private var lastAppliedMode: OverlayMode? = null
    private var lastResetNonce: Int = 0
    private var lastPersistedLoadedNonce: Int = 0
    private var isForegroundStarted = false

    private var currentX: Float = 0f
    private var currentY: Float = 0f
    private var currentScale: Float = SCALE_MEDIUM

    // Live Compose states updated synchronously without triggering DataStore/LayoutTrigger loops
    private val liveScaleState = mutableFloatStateOf(SCALE_MEDIUM)
    private val isInputFocusableState = mutableStateOf(false)
    private val clearFocusNonceState = mutableIntStateOf(0)

    // Fixed anchor captured strictly on ACTION_DOWN for absolute 1:1 corner resizing
    private var resizeStartRawX: Float = 0f
    private var resizeStartRawY: Float = 0f
    private var resizeStartScale: Float = SCALE_MEDIUM
    private var isCornerResizing: Boolean = false

    override fun onCreate() {
        super.onCreate()
        OverlayStateStore.ensureInitialized(applicationContext)
        FirebaseSocialManager.attachConsumer(applicationContext)
        windowManager = getSystemService(WindowManager::class.java)
        clipboardManager = getSystemService(ClipboardManager::class.java)
        inputMethodManager = getSystemService(InputMethodManager::class.java)
        overlayLifecycleOwner.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startAsForeground()

        val canDraw = Settings.canDrawOverlays(this)
        OverlayStateStore.setHasOverlayPermission(canDraw)
        if (!canDraw) {
            stopSelf()
            return START_NOT_STICKY
        }

        val requestedMode = intent?.getStringExtra(EXTRA_INITIAL_MODE)
            ?.let { runCatching { OverlayMode.valueOf(it) }.getOrNull() }
            ?: OverlayMode.BUBBLE

        if (requestedMode == OverlayMode.CLOSED) {
            stopSelf()
            return START_NOT_STICKY
        }

        OverlayStateStore.setMode(requestedMode)
        OverlayStateStore.setServiceRunning(true)

        if (overlayRoot == null) {
            attachOverlayView(requestedMode)
            observeOverlayState()
        } else {
            applyLayoutParamsForState(
                mode = requestedMode,
                scale = currentScale,
                forceUpdate = true
            )
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isCornerResizing = false
        val state = OverlayStateStore.uiState.value
        if (overlayRoot != null && state.mode != OverlayMode.CLOSED) {
            applyLayoutParamsForState(
                mode = state.mode,
                scale = currentScale,
                forceUpdate = true
            )
        }
    }

    override fun onDestroy() {
        isCornerResizing = false
        hideKeyboardAndReleaseFocus()
        FirebaseSocialManager.detachConsumer()
        OverlayStateStore.setServiceRunning(false)
        serviceScope.cancel()
        detachOverlayView()
        overlayLifecycleOwner.onDestroy()
        super.onDestroy()
    }

    private fun startAsForeground() {
        if (isForegroundStarted) return
        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        isForegroundStarted = true
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingCalculatorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppPendingIntent)
            .addAction(0, getString(R.string.notif_action_stop), stopPendingIntent)
            .build()
    }

    private fun attachOverlayView(initialMode: OverlayMode) {
        val state = OverlayStateStore.uiState.value
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val effectiveMaxScale = computeEffectiveMaxScale(screen, density, 0f, SCALE_MEDIUM)
        currentScale = state.windowScale.coerceIn(MIN_WINDOW_SCALE, effectiveMaxScale)
        liveScaleState.floatValue = currentScale
        isInputFocusableState.value = false

        val params = createLayoutParams(initialMode, currentScale)
        currentParams = params
        currentX = params.x.toFloat()
        currentY = params.y.toFloat()
        lastAppliedMode = initialMode
        lastResetNonce = state.resetPositionNonce
        lastPersistedLoadedNonce = state.persistedStateLoadedNonce

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val uiState by OverlayStateStore.uiState.collectAsState()
                val socialState by FirebaseSocialManager.socialState.collectAsState()
                val liveScale by liveScaleState
                val isWindowFocusable by isInputFocusableState
                val clearFocusNonce by clearFocusNonceState

                val currentScreen = getScreenMetrics()
                val currentDensity = resources.displayMetrics.density
                val baseWidthPx = computeBaseWindowWidthPx(currentScreen, currentDensity)
                val baseWidthDp = (baseWidthPx / currentDensity).dp
                val maxWindowHeightDp = ((currentScreen.height - 28f * currentDensity) / currentDensity)
                    .coerceAtLeast(120f)
                    .dp
                val maxScaleForScreen = computeEffectiveMaxScale(
                    screen = currentScreen,
                    density = currentDensity,
                    currentHeightPx = overlayRoot?.height?.toFloat() ?: 0f,
                    referenceScale = currentScale
                )
                val effectiveScale = liveScale.coerceIn(MIN_WINDOW_SCALE, maxScaleForScreen)
                val canShrink = effectiveScale > MIN_WINDOW_SCALE + 0.01f
                val canEnlarge = effectiveScale < maxScaleForScreen - 0.01f

                CalcFlotanteTheme {
                    if (uiState.mode == OverlayMode.BUBBLE) {
                        SystemBubbleContent(
                            unreadCount = socialState.pendingMessages.size,
                            onTapOpen = { OverlayStateStore.setMode(OverlayMode.OPEN) },
                            onDragBy = { dx, dy -> dragOverlayBy(dx, dy, isBubble = true) },
                            onDragEnd = { commitOverlayPosition(isBubble = true) }
                        )
                    } else if (uiState.mode == OverlayMode.OPEN) {
                        SystemCalculatorWindowContent(
                            state = uiState,
                            socialState = socialState,
                            baseWidthDp = baseWidthDp,
                            maxHeightDp = maxWindowHeightDp,
                            effectiveScale = effectiveScale,
                            canShrink = canShrink,
                            canEnlarge = canEnlarge,
                            isWindowFocusable = isWindowFocusable,
                            clearFocusNonce = clearFocusNonce,
                            onRequestInputFocus = { enableInputFocus() },
                            onReleaseInputFocus = { hideKeyboardAndReleaseFocus() },
                            onHeaderDragBy = { dx, dy -> dragOverlayBy(dx, dy, isBubble = false) },
                            onHeaderDragEnd = { commitOverlayPosition(isBubble = false) },
                            onMinimize = {
                                hideKeyboardAndReleaseFocus()
                                OverlayStateStore.setMode(OverlayMode.BUBBLE)
                            },
                            onClose = {
                                hideKeyboardAndReleaseFocus()
                                stopSelf()
                            },
                            onShrinkOnce = { stepScaleOnce(-SCALE_STEP_SINGLE_TAP) },
                            onEnlargeOnce = { stepScaleOnce(SCALE_STEP_SINGLE_TAP) },
                            onToggleExpand = {
                                val target = if (effectiveScale >= 1.35f) SCALE_MEDIUM else SCALE_LARGE
                                applyLiveScale(target, anchorCenter = false)
                                commitWindowScaleAndPosition()
                            },
                            onResizePinchBy = { zoom -> resizeOverlayByPinch(zoom) },
                            onResizeEnd = { commitWindowScaleAndPosition() },
                            onCopyResult = { value ->
                                val clip = ClipData.newPlainText(
                                    getString(R.string.clipboard_label),
                                    value
                                )
                                clipboardManager.setPrimaryClip(clip)
                            },
                            onSendToCompanion = { companion ->
                                FirebaseSocialManager.sendResultToCompanion(
                                    companion = companion,
                                    resultText = uiState.resultText
                                )
                            },
                            onClearSendFeedback = {
                                FirebaseSocialManager.clearOverlaySendFeedback()
                            },
                            onDismissIncoming = { messageId ->
                                FirebaseSocialManager.dismissIncomingMessage(messageId)
                            }
                        )
                    }
                }
            }
        }

        val root = OverlayRootContainer(this).apply {
            setViewTreeLifecycleOwner(overlayLifecycleOwner)
            setViewTreeSavedStateRegistryOwner(overlayLifecycleOwner)
            setViewTreeViewModelStoreOwner(overlayLifecycleOwner)
            addView(
                composeView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        overlayRoot = root
        overlayLifecycleOwner.onResume()
        try {
            windowManager.addView(root, params)
        } catch (_: Exception) {
            overlayRoot = null
            stopSelf()
        }
    }

    private fun detachOverlayView() {
        val root = overlayRoot ?: return
        overlayRoot = null
        currentParams = null
        overlayLifecycleOwner.onPause()
        runCatching {
            windowManager.removeView(root)
        }
    }

    private data class LayoutTrigger(
        val mode: OverlayMode,
        val resetNonce: Int,
        val persistedLoadedNonce: Int
    )

    private fun observeOverlayState() {
        serviceScope.launch {
            OverlayStateStore.uiState
                .map {
                    LayoutTrigger(
                        mode = it.mode,
                        resetNonce = it.resetPositionNonce,
                        persistedLoadedNonce = it.persistedStateLoadedNonce
                    )
                }
                .distinctUntilChanged()
                .collectLatest { trigger ->
                    if (trigger.mode == OverlayMode.CLOSED) {
                        stopSelf()
                        return@collectLatest
                    }
                    val forceReset = trigger.resetNonce != lastResetNonce
                    if (forceReset) {
                        lastResetNonce = trigger.resetNonce
                    }
                    val persistedJustLoaded = trigger.persistedLoadedNonce != lastPersistedLoadedNonce
                    if (persistedJustLoaded) {
                        lastPersistedLoadedNonce = trigger.persistedLoadedNonce
                    }
                    val targetScale = if (persistedJustLoaded) {
                        OverlayStateStore.uiState.value.windowScale
                    } else {
                        currentScale
                    }
                    applyLayoutParamsForState(
                        mode = trigger.mode,
                        scale = targetScale,
                        forceUpdate = forceReset || persistedJustLoaded,
                        ignoreSavedPos = forceReset
                    )
                }
        }
    }

    private fun applyLayoutParamsForState(
        mode: OverlayMode,
        scale: Float,
        forceUpdate: Boolean = false,
        ignoreSavedPos: Boolean = false
    ) {
        val root = overlayRoot ?: return
        val modeChanged = mode != lastAppliedMode
        if (!forceUpdate && !modeChanged) {
            return
        }
        if (mode != OverlayMode.OPEN) {
            isCornerResizing = false
            hideKeyboardAndReleaseFocus()
        }

        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val effectiveMaxScale = computeEffectiveMaxScale(
            screen = screen,
            density = density,
            currentHeightPx = root.height.toFloat(),
            referenceScale = currentScale
        )
        val clampedScale = scale.coerceIn(MIN_WINDOW_SCALE, effectiveMaxScale)
        val params = createLayoutParams(mode, clampedScale, ignoreSavedPos = ignoreSavedPos)
        currentParams = params
        currentX = params.x.toFloat()
        currentY = params.y.toFloat()
        currentScale = clampedScale
        liveScaleState.floatValue = clampedScale
        lastAppliedMode = mode
        runCatching {
            windowManager.updateViewLayout(root, params)
        }
    }

    private fun createLayoutParams(
        mode: OverlayMode,
        scale: Float,
        ignoreSavedPos: Boolean = false
    ): WindowManager.LayoutParams {
        val state = OverlayStateStore.uiState.value
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val edgeMarginPx = (6f * density).roundToInt()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        if (mode == OverlayMode.BUBBLE) {
            val bubbleSizePx = (64f * density).roundToInt()
            val defaultX = (screen.width - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val defaultY = (screen.height * 0.22f).roundToInt().coerceAtLeast((56f * density).roundToInt())
            val saved = if (!ignoreSavedPos) state.bubblePos else null
            val maxX = (screen.width - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val maxY = (screen.height - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val posX = (saved?.x?.roundToInt() ?: defaultX).coerceIn(edgeMarginPx, maxX)
            val posY = (saved?.y?.roundToInt() ?: defaultY).coerceIn(edgeMarginPx, maxY)

            return WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = posX
                y = posY
            }
        }

        val baseWidthPx = computeBaseWindowWidthPx(screen, density)
        val effectiveMaxScale = computeEffectiveMaxScale(
            screen = screen,
            density = density,
            currentHeightPx = overlayRoot?.height?.toFloat() ?: 0f,
            referenceScale = currentScale
        )
        val clampedScale = scale.coerceIn(MIN_WINDOW_SCALE, effectiveMaxScale)
        val maxWindowWidthPx = computeMaxAllowedWidthPx(screen, density).roundToInt()
        val targetWidthPx = (baseWidthPx * clampedScale)
            .roundToInt()
            .coerceIn((baseWidthPx * MIN_WINDOW_SCALE).roundToInt(), maxWindowWidthPx)
        val defaultX = ((screen.width - targetWidthPx) / 2).coerceAtLeast(edgeMarginPx)
        val defaultY = if (screen.width > screen.height) {
            (10f * density).roundToInt()
        } else {
            (48f * density).roundToInt()
        }
        val saved = if (!ignoreSavedPos) state.windowPos else null
        val maxX = (screen.width - targetWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val maxY = (screen.height - (120f * density * clampedScale).roundToInt()).coerceAtLeast(edgeMarginPx)
        val posX = (saved?.x?.roundToInt() ?: defaultX).coerceIn(edgeMarginPx, maxX)
        val posY = (saved?.y?.roundToInt() ?: defaultY).coerceAtLeast(edgeMarginPx).coerceAtMost(maxY)

        val flags = if (isInputFocusableState.value) {
            OPEN_FLAGS_FOCUSABLE
        } else {
            OPEN_FLAGS_NON_FOCUSABLE
        }

        return WindowManager.LayoutParams(
            targetWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = posX
            y = posY
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    }

    private fun enableInputFocus() {
        val root = overlayRoot ?: return
        val params = currentParams ?: return
        if (lastAppliedMode != OverlayMode.OPEN) return
        if (isInputFocusableState.value) return

        isInputFocusableState.value = true
        params.flags = OPEN_FLAGS_FOCUSABLE
        runCatching {
            windowManager.updateViewLayout(root, params)
        }
    }

    private fun hideKeyboardAndReleaseFocus() {
        val root = overlayRoot
        if (root != null) {
            runCatching {
                inputMethodManager.hideSoftInputFromWindow(root.windowToken, 0)
            }
        }
        if (!isInputFocusableState.value) return
        isInputFocusableState.value = false
        val params = currentParams ?: return
        if (root != null && lastAppliedMode == OverlayMode.OPEN) {
            params.flags = OPEN_FLAGS_NON_FOCUSABLE
            runCatching {
                windowManager.updateViewLayout(root, params)
            }
        }
    }

    private fun dragOverlayBy(dx: Float, dy: Float, isBubble: Boolean) {
        val root = overlayRoot ?: return
        val params = currentParams ?: return
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val edgeMargin = 6f * density
        val viewWidth = if (root.width > 0) root.width.toFloat() else (if (isBubble) 64f * density else 300f * density)
        val viewHeight = if (root.height > 0) root.height.toFloat() else (if (isBubble) 64f * density else 120f * density)
        val maxX = (screen.width - viewWidth - edgeMargin).coerceAtLeast(edgeMargin)
        val maxY = (screen.height - viewHeight - edgeMargin).coerceAtLeast(edgeMargin)

        currentX = (currentX + dx).coerceIn(edgeMargin, maxX)
        currentY = (currentY + dy).coerceIn(edgeMargin, maxY)
        params.x = currentX.roundToInt()
        params.y = currentY.roundToInt()
        runCatching {
            windowManager.updateViewLayout(root, params)
        }
    }

    private fun updateCornerResize(rawX: Float, rawY: Float) {
        if (!isCornerResizing) return
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val baseWidthPx = computeBaseWindowWidthPx(screen, density)
        // Always calculate from fixed ACTION_DOWN anchor + total finger travel (never cumulative!)
        val totalDx = rawX - resizeStartRawX
        val totalDy = rawY - resizeStartRawY
        val desiredWidthPx = (resizeStartScale * baseWidthPx) + totalDx + (totalDy * 0.4f)
        applyLiveScale(desiredWidthPx / baseWidthPx, anchorCenter = false)
    }

    private fun endCornerResize() {
        if (!isCornerResizing) return
        isCornerResizing = false
        commitWindowScaleAndPosition()
    }

    // Strictly ONE single discrete step per tap — zero timers, zero loops, stops immediately.
    private fun stepScaleOnce(delta: Float) {
        applyLiveScale(currentScale + delta, anchorCenter = false)
        commitWindowScaleAndPosition()
    }

    private fun resizeOverlayByPinch(zoomFactor: Float) {
        applyLiveScale(currentScale * zoomFactor, anchorCenter = true)
    }

    private fun applyLiveScale(rawScale: Float, anchorCenter: Boolean) {
        val root = overlayRoot ?: return
        val params = currentParams ?: return
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val edgeMargin = 6f * density
        val baseWidthPx = computeBaseWindowWidthPx(screen, density)
        val currentHeightPx = if (root.height > 0) root.height.toFloat() else (126f * density * currentScale)
        val effectiveMaxScale = computeEffectiveMaxScale(
            screen = screen,
            density = density,
            currentHeightPx = currentHeightPx,
            referenceScale = currentScale
        )
        val nextScale = rawScale.coerceIn(MIN_WINDOW_SCALE, effectiveMaxScale)
        if (abs(nextScale - currentScale) < 0.002f) return

        val oldWidthPx = baseWidthPx * currentScale
        val newWidthPx = baseWidthPx * nextScale
        val estNewHeightPx = currentHeightPx * (nextScale / currentScale.coerceAtLeast(0.1f))

        if (anchorCenter) {
            currentX -= (newWidthPx - oldWidthPx) / 2f
        }
        val maxX = (screen.width - newWidthPx - edgeMargin).coerceAtLeast(edgeMargin)
        val maxY = (screen.height - estNewHeightPx - edgeMargin).coerceAtLeast(edgeMargin)
        currentX = currentX.coerceIn(edgeMargin, maxX)
        currentY = currentY.coerceIn(edgeMargin, maxY)
        currentScale = nextScale
        liveScaleState.floatValue = nextScale

        params.width = newWidthPx.roundToInt()
        params.x = currentX.roundToInt()
        params.y = currentY.roundToInt()
        runCatching {
            windowManager.updateViewLayout(root, params)
        }
    }

    private fun commitWindowScaleAndPosition() {
        OverlayStateStore.updateWindowPosition(OverlayPosition(currentX, currentY), persist = false)
        OverlayStateStore.updateWindowScale(currentScale, persist = true)
    }

    private fun commitOverlayPosition(isBubble: Boolean) {
        val pos = OverlayPosition(currentX, currentY)
        if (isBubble) {
            OverlayStateStore.updateBubblePosition(pos, persist = true)
        } else {
            OverlayStateStore.updateWindowPosition(pos, persist = true)
        }
    }

    private fun computeBaseWindowWidthPx(screen: ScreenMetrics, density: Float): Float {
        val edgeMarginPx = 6f * density
        val maxAvailablePx = (screen.width - edgeMarginPx * 2f).coerceAtLeast(220f)
        return minOf(BASE_OVERLAY_WIDTH_DP * density, maxAvailablePx)
    }

    private fun computeMaxAllowedWidthPx(screen: ScreenMetrics, density: Float): Float {
        val edgeMarginPx = 6f * density
        val isLandscape = screen.width > screen.height
        return if (isLandscape) {
            (screen.width * 0.80f).coerceAtLeast(220f)
        } else {
            (screen.width - edgeMarginPx * 2f).coerceAtLeast(220f)
        }
    }

    private fun computeEffectiveMaxScale(
        screen: ScreenMetrics,
        density: Float,
        currentHeightPx: Float,
        referenceScale: Float
    ): Float {
        val edgeMargin = 6f * density
        val baseWidthPx = computeBaseWindowWidthPx(screen, density)
        val maxWidthScale = (computeMaxAllowedWidthPx(screen, density) / baseWidthPx)
            .coerceAtMost(MAX_WINDOW_SCALE)
        val maxHeightScale = if (currentHeightPx > 0f && referenceScale > 0f) {
            ((screen.height - edgeMargin * 2f) / currentHeightPx) * referenceScale
        } else {
            MAX_WINDOW_SCALE
        }
        return minOf(maxWidthScale, maxHeightScale).coerceAtLeast(MIN_WINDOW_SCALE)
    }

    private data class ScreenMetrics(val width: Int, val height: Int)

    private fun getScreenMetrics(): ScreenMetrics {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            ScreenMetrics(bounds.width(), bounds.height())
        } else {
            val dm = resources.displayMetrics
            ScreenMetrics(dm.widthPixels, dm.heightPixels)
        }
    }
}
