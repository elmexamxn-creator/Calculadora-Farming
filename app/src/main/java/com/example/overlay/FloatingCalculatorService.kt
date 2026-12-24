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
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.model.BASE_OVERLAY_WIDTH_DP
import com.example.model.MAX_WINDOW_SCALE
import com.example.model.MIN_WINDOW_SCALE
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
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

    private lateinit var windowManager: WindowManager
    private lateinit var clipboardManager: ClipboardManager
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val overlayLifecycleOwner = OverlayLifecycleOwner()

    private var overlayView: ComposeView? = null
    private var currentParams: WindowManager.LayoutParams? = null
    private var lastAppliedMode: OverlayMode? = null
    private var lastAppliedScale: Float = -1f
    private var lastResetNonce: Int = 0
    private var lastPersistedLoadedNonce: Int = 0
    private var isForegroundStarted = false

    private var currentX: Float = 0f
    private var currentY: Float = 0f
    private var currentScale: Float = SCALE_MEDIUM

    override fun onCreate() {
        super.onCreate()
        OverlayStateStore.ensureInitialized(applicationContext)
        windowManager = getSystemService(WindowManager::class.java)
        clipboardManager = getSystemService(ClipboardManager::class.java)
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

        if (overlayView == null) {
            attachOverlayView(requestedMode)
            observeOverlayState()
        } else {
            applyLayoutParamsForState(
                mode = requestedMode,
                scale = OverlayStateStore.uiState.value.windowScale,
                forceUpdate = true
            )
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val state = OverlayStateStore.uiState.value
        if (overlayView != null && state.mode != OverlayMode.CLOSED) {
            applyLayoutParamsForState(
                mode = state.mode,
                scale = state.windowScale,
                forceUpdate = true
            )
        }
    }

    override fun onDestroy() {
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
        currentScale = state.windowScale.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
        val params = createLayoutParams(initialMode, currentScale)
        currentParams = params
        currentX = params.x.toFloat()
        currentY = params.y.toFloat()
        lastAppliedMode = initialMode
        lastAppliedScale = currentScale
        lastResetNonce = state.resetPositionNonce
        lastPersistedLoadedNonce = state.persistedStateLoadedNonce

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(overlayLifecycleOwner)
            setViewTreeSavedStateRegistryOwner(overlayLifecycleOwner)
            setViewTreeViewModelStoreOwner(overlayLifecycleOwner)
            setContent {
                val uiState by OverlayStateStore.uiState.collectAsState()
                val screen = getScreenMetrics()
                val density = resources.displayMetrics.density
                val baseWidthPx = computeBaseWindowWidthPx(screen, density)
                val baseWidthDp = (baseWidthPx / density).dp
                val maxWindowHeightDp = ((screen.height - 28f * density) / density)
                    .coerceAtLeast(120f)
                    .dp
                val effectiveMaxScale = computeEffectiveMaxScale(
                    screen = screen,
                    density = density,
                    currentHeightPx = overlayView?.height?.toFloat() ?: 0f,
                    referenceScale = currentScale
                )
                val effectiveScale = uiState.windowScale.coerceIn(MIN_WINDOW_SCALE, effectiveMaxScale)
                val canShrink = effectiveScale > MIN_WINDOW_SCALE + 0.025f
                val canEnlarge = effectiveScale < effectiveMaxScale - 0.025f

                CalcFlotanteTheme {
                    if (uiState.mode == OverlayMode.BUBBLE) {
                        SystemBubbleContent(
                            onTapOpen = { OverlayStateStore.setMode(OverlayMode.OPEN) },
                            onDragBy = { dx, dy -> dragOverlayBy(dx, dy, isBubble = true) },
                            onDragEnd = { commitOverlayPosition(isBubble = true) }
                        )
                    } else if (uiState.mode == OverlayMode.OPEN) {
                        SystemCalculatorWindowContent(
                            state = uiState,
                            baseWidthDp = baseWidthDp,
                            maxHeightDp = maxWindowHeightDp,
                            effectiveScale = effectiveScale,
                            canShrink = canShrink,
                            canEnlarge = canEnlarge,
                            onHeaderDragBy = { dx, dy -> dragOverlayBy(dx, dy, isBubble = false) },
                            onHeaderDragEnd = { commitOverlayPosition(isBubble = false) },
                            onMinimize = { OverlayStateStore.setMode(OverlayMode.BUBBLE) },
                            onClose = { stopSelf() },
                            onShrink = OverlayStateStore::stepWindowScaleDown,
                            onEnlarge = OverlayStateStore::stepWindowScaleUp,
                            onToggleExpand = OverlayStateStore::toggleExpandedWidth,
                            onResizeDragBy = { dx, dy -> resizeOverlayByDrag(dx, dy) },
                            onResizePinchBy = { zoom -> resizeOverlayByPinch(zoom) },
                            onResizeEnd = { commitWindowScaleAndPosition() },
                            onCopyResult = { value ->
                                val clip = ClipData.newPlainText(
                                    getString(R.string.clipboard_label),
                                    value
                                )
                                clipboardManager.setPrimaryClip(clip)
                            }
                        )
                    }
                }
            }
        }

        overlayView = composeView
        overlayLifecycleOwner.onResume()
        try {
            windowManager.addView(composeView, params)
        } catch (_: Exception) {
            overlayView = null
            stopSelf()
        }
    }

    private fun detachOverlayView() {
        val view = overlayView ?: return
        overlayView = null
        currentParams = null
        overlayLifecycleOwner.onPause()
        runCatching {
            windowManager.removeView(view)
        }
    }

    private data class LayoutTrigger(
        val mode: OverlayMode,
        val scale: Float,
        val resetNonce: Int,
        val persistedLoadedNonce: Int
    )

    private fun observeOverlayState() {
        serviceScope.launch {
            OverlayStateStore.uiState
                .map {
                    LayoutTrigger(
                        mode = it.mode,
                        scale = it.windowScale,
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
                    applyLayoutParamsForState(
                        mode = trigger.mode,
                        scale = trigger.scale,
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
        val view = overlayView ?: return
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val effectiveMaxScale = computeEffectiveMaxScale(
            screen = screen,
            density = density,
            currentHeightPx = view.height.toFloat(),
            referenceScale = currentScale
        )
        val clampedScale = scale.coerceIn(MIN_WINDOW_SCALE, effectiveMaxScale)
        val scaleChanged = abs(clampedScale - lastAppliedScale) > 0.002f
        val modeChanged = mode != lastAppliedMode
        if (!forceUpdate && !modeChanged && !scaleChanged) {
            return
        }

        if (!modeChanged && !forceUpdate && !ignoreSavedPos && mode == OverlayMode.OPEN) {
            // Keep user's current position anchored and re-clamp when only scale changed
            val params = currentParams ?: createLayoutParams(mode, clampedScale)
            val edgeMargin = 6f * density
            val baseWidthPx = computeBaseWindowWidthPx(screen, density)
            val newWidthPx = (baseWidthPx * clampedScale).roundToInt()
            val estHeight = if (view.height > 0) {
                (view.height * (clampedScale / currentScale.coerceAtLeast(0.1f)))
            } else {
                126f * density * clampedScale
            }
            val maxX = (screen.width - newWidthPx - edgeMargin).coerceAtLeast(edgeMargin)
            val maxY = (screen.height - estHeight - edgeMargin).coerceAtLeast(edgeMargin)

            currentScale = clampedScale
            lastAppliedScale = clampedScale
            currentX = currentX.coerceIn(edgeMargin, maxX)
            currentY = currentY.coerceIn(edgeMargin, maxY)
            params.width = newWidthPx
            params.x = currentX.roundToInt()
            params.y = currentY.roundToInt()
            runCatching {
                windowManager.updateViewLayout(view, params)
            }
            return
        }

        val params = createLayoutParams(mode, clampedScale, ignoreSavedPos = ignoreSavedPos)
        currentParams = params
        currentX = params.x.toFloat()
        currentY = params.y.toFloat()
        currentScale = clampedScale
        lastAppliedMode = mode
        lastAppliedScale = clampedScale
        runCatching {
            windowManager.updateViewLayout(view, params)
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
            currentHeightPx = overlayView?.height?.toFloat() ?: 0f,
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
        val posY = (saved?.y?.roundToInt() ?: defaultY).coerceIn(edgeMarginPx, maxY)

        return WindowManager.LayoutParams(
            targetWidthPx,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = posX
            y = posY
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
    }

    private fun dragOverlayBy(dx: Float, dy: Float, isBubble: Boolean) {
        val view = overlayView ?: return
        val params = currentParams ?: return
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val edgeMargin = 6f * density
        val viewWidth = if (view.width > 0) view.width.toFloat() else (if (isBubble) 64f * density else 300f * density)
        val viewHeight = if (view.height > 0) view.height.toFloat() else (if (isBubble) 64f * density else 160f * density)
        val maxX = (screen.width - viewWidth - edgeMargin).coerceAtLeast(edgeMargin)
        val maxY = (screen.height - viewHeight - edgeMargin).coerceAtLeast(edgeMargin)

        currentX = (currentX + dx).coerceIn(edgeMargin, maxX)
        currentY = (currentY + dy).coerceIn(edgeMargin, maxY)
        params.x = currentX.roundToInt()
        params.y = currentY.roundToInt()
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun resizeOverlayByDrag(dx: Float, dy: Float) {
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val baseWidthPx = computeBaseWindowWidthPx(screen, density)
        val desiredWidthPx = (currentScale * baseWidthPx) + dx + (dy * 0.35f)
        applyLiveScale(desiredWidthPx / baseWidthPx, anchorCenter = false)
    }

    private fun resizeOverlayByPinch(zoomFactor: Float) {
        applyLiveScale(currentScale * zoomFactor, anchorCenter = true)
    }

    private fun applyLiveScale(rawScale: Float, anchorCenter: Boolean) {
        val view = overlayView ?: return
        val params = currentParams ?: return
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val edgeMargin = 6f * density
        val baseWidthPx = computeBaseWindowWidthPx(screen, density)
        val currentHeightPx = if (view.height > 0) view.height.toFloat() else (126f * density * currentScale)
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
        lastAppliedScale = nextScale

        params.width = newWidthPx.roundToInt()
        params.x = currentX.roundToInt()
        params.y = currentY.roundToInt()
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
        OverlayStateStore.updateWindowScale(nextScale, persist = false)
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
