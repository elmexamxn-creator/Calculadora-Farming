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
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
import com.example.ui.theme.CalcFlotanteTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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
    private var lastAppliedExpanded: Boolean? = null
    private var lastResetNonce: Int = 0
    private var isForegroundStarted = false

    private var currentX: Float = 0f
    private var currentY: Float = 0f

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
            applyLayoutParamsForState(requestedMode, OverlayStateStore.uiState.value.expandedWidth)
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val state = OverlayStateStore.uiState.value
        if (overlayView != null && state.mode != OverlayMode.CLOSED) {
            applyLayoutParamsForState(state.mode, state.expandedWidth, forceUpdate = true)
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
        val params = createLayoutParams(initialMode, state.expandedWidth)
        currentParams = params
        currentX = params.x.toFloat()
        currentY = params.y.toFloat()
        lastAppliedMode = initialMode
        lastAppliedExpanded = state.expandedWidth
        lastResetNonce = state.resetPositionNonce

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(overlayLifecycleOwner)
            setViewTreeSavedStateRegistryOwner(overlayLifecycleOwner)
            setViewTreeViewModelStoreOwner(overlayLifecycleOwner)
            setContent {
                val uiState by OverlayStateStore.uiState.collectAsState()
                val screen = getScreenMetrics()
                val density = resources.displayMetrics.density
                val edgeMarginPx = (10f * density)
                val maxWindowWidthPx = (screen.width - edgeMarginPx * 2f).coerceAtLeast(240f)
                val targetWidthPx = if (uiState.expandedWidth) {
                    maxWindowWidthPx
                } else {
                    minOf(960f * density, maxWindowWidthPx)
                }
                val maxWindowHeightDp = ((screen.height - 96f * density) / density)
                    .coerceAtLeast(260f)
                    .dp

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
                            windowWidthDp = (targetWidthPx / density).dp,
                            maxHeightDp = maxWindowHeightDp,
                            onHeaderDragBy = { dx, dy -> dragOverlayBy(dx, dy, isBubble = false) },
                            onHeaderDragEnd = { commitOverlayPosition(isBubble = false) },
                            onMinimize = { OverlayStateStore.setMode(OverlayMode.BUBBLE) },
                            onClose = { stopSelf() },
                            onToggleExpand = OverlayStateStore::toggleExpandedWidth,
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

    private fun observeOverlayState() {
        serviceScope.launch {
            OverlayStateStore.uiState
                .map { Triple(it.mode, it.expandedWidth, it.resetPositionNonce) }
                .distinctUntilChanged()
                .collectLatest { (mode, expanded, resetNonce) ->
                    if (mode == OverlayMode.CLOSED) {
                        stopSelf()
                        return@collectLatest
                    }
                    val forceReset = resetNonce != lastResetNonce
                    if (forceReset) {
                        lastResetNonce = resetNonce
                    }
                    applyLayoutParamsForState(mode, expanded, forceUpdate = forceReset)
                }
        }
    }

    private fun applyLayoutParamsForState(
        mode: OverlayMode,
        expanded: Boolean,
        forceUpdate: Boolean = false
    ) {
        val view = overlayView ?: return
        if (!forceUpdate && mode == lastAppliedMode && expanded == lastAppliedExpanded) {
            return
        }
        val params = createLayoutParams(mode, expanded, ignoreSavedPos = forceUpdate)
        currentParams = params
        currentX = params.x.toFloat()
        currentY = params.y.toFloat()
        lastAppliedMode = mode
        lastAppliedExpanded = expanded
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun createLayoutParams(
        mode: OverlayMode,
        expanded: Boolean,
        ignoreSavedPos: Boolean = false
    ): WindowManager.LayoutParams {
        val state = OverlayStateStore.uiState.value
        val screen = getScreenMetrics()
        val density = resources.displayMetrics.density
        val edgeMarginPx = (10f * density).roundToInt()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        if (mode == OverlayMode.BUBBLE) {
            val bubbleSizePx = (64f * density).roundToInt()
            val defaultX = (screen.width - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
            val defaultY = (screen.height * 0.22f).roundToInt().coerceAtLeast((72f * density).roundToInt())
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

        val maxWindowWidthPx = (screen.width - edgeMarginPx * 2).coerceAtLeast(240)
        val targetWidthPx = if (expanded) {
            maxWindowWidthPx
        } else {
            minOf((960f * density).roundToInt(), maxWindowWidthPx)
        }
        val defaultX = ((screen.width - targetWidthPx) / 2).coerceAtLeast(edgeMarginPx)
        val defaultY = (76f * density).roundToInt()
        val saved = if (!ignoreSavedPos && !expanded) state.windowPos else null
        val maxX = (screen.width - targetWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val maxY = (screen.height - (200f * density).roundToInt()).coerceAtLeast(edgeMarginPx)
        val posX = if (expanded) edgeMarginPx else (saved?.x?.roundToInt() ?: defaultX).coerceIn(edgeMarginPx, maxX)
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
        val edgeMargin = (10f * density)
        val viewWidth = if (view.width > 0) view.width.toFloat() else (if (isBubble) 64f * density else 300f * density)
        val viewHeight = if (view.height > 0) view.height.toFloat() else (if (isBubble) 64f * density else 240f * density)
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

    private fun commitOverlayPosition(isBubble: Boolean) {
        val pos = OverlayPosition(currentX, currentY)
        if (isBubble) {
            OverlayStateStore.updateBubblePosition(pos, persist = true)
        } else {
            OverlayStateStore.updateWindowPosition(pos, persist = true)
        }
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
