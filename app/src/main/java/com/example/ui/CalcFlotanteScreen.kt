package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.EXAMPLE_INPUTS
import com.example.model.EXAMPLE_INPUTS_ALT
import com.example.model.MIN_OPACITY
import com.example.model.OverlayMode
import com.example.model.UnitKey
import com.example.ui.components.SocialShareCard
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.roundToInt

@Composable
fun CalcFlotanteScreen(viewModel: CalculatorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val socialState by viewModel.socialState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var pendingStartMode by remember { mutableStateOf<OverlayMode?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val mode = pendingStartMode
        pendingStartMode = null
        if (mode != null && Settings.canDrawOverlays(context)) {
            viewModel.startOverlay(mode)
        }
    }

    val openOverlaySettings = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        Unit
    }

    val startOverlayWithPermissionChecks: (OverlayMode) -> Unit = { targetMode ->
        viewModel.refreshOverlayPermission()
        if (!Settings.canDrawOverlays(context)) {
            openOverlaySettings()
        } else if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingStartMode = targetMode
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startOverlay(targetMode)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshOverlayPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val statusBarInsets = WindowInsets.statusBars.asPaddingValues()
    val navBarInsets = WindowInsets.navigationBars.asPaddingValues()
    val topSafeDp = statusBarInsets.calculateTopPadding()
    val bottomSafeDp = navBarInsets.calculateBottomPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CalcColors.CanvasBg)
            .drawBehind {
                val step = 24.dp.toPx()
                val dotRadius = 1.dp.toPx()
                val dotColor = Color(0x0EFFFFFF)
                var x = step / 2f
                while (x < size.width) {
                    var y = step / 2f
                    while (y < size.height) {
                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                        y += step
                    }
                    x += step
                }
            }
    ) {
        val isWideScreen = maxWidth >= 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Slim sticky top header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CalcColors.CanvasBg.copy(alpha = 0.92f))
                    .padding(top = topSafeDp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1024.dp)
                        .align(Alignment.Center)
                        .height(54.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = CalcColors.AmberPrimary,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )

                    val headerActionLabel = when {
                        !isServiceRunning -> R.string.header_start_overlay
                        state.mode == OverlayMode.OPEN -> R.string.header_minimize_bubble
                        else -> R.string.header_open_calc
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CalcColors.AmberPrimary)
                            .testTag("header_toggle_overlay_button")
                            .clickable {
                                if (!isServiceRunning) {
                                    startOverlayWithPermissionChecks(OverlayMode.OPEN)
                                } else {
                                    viewModel.toggleTopAction()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(headerActionLabel),
                            color = CalcColors.TextDark,
                            fontFamily = DmSansFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                HorizontalDivider(
                    color = CalcColors.BorderOrangeHeader,
                    thickness = 1.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Main dashboard content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 20.dp,
                        bottom = bottomSafeDp + 24.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val onToggleBubbleService = {
                    if (isServiceRunning) {
                        viewModel.stopOverlay()
                    } else {
                        startOverlayWithPermissionChecks(OverlayMode.BUBBLE)
                    }
                }
                val onToggleWindowMode = {
                    if (!isServiceRunning) {
                        startOverlayWithPermissionChecks(OverlayMode.OPEN)
                    } else {
                        viewModel.toggleTopAction()
                    }
                }
                val onPresetClick: (com.example.model.CalculatorInputs) -> Unit = { preset ->
                    viewModel.applyPreset(preset)
                    if (!isServiceRunning && Settings.canDrawOverlays(context)) {
                        startOverlayWithPermissionChecks(OverlayMode.OPEN)
                    }
                }

                if (isWideScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1024.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ControlsCard(
                            state = state,
                            isServiceRunning = isServiceRunning,
                            hasOverlayPermission = hasOverlayPermission,
                            onRequestOverlayPermission = openOverlaySettings,
                            onToggleServiceBubble = onToggleBubbleService,
                            onToggleWindowMode = onToggleWindowMode,
                            onPreset569M = { onPresetClick(EXAMPLE_INPUTS) },
                            onPreset5G = { onPresetClick(EXAMPLE_INPUTS_ALT) },
                            onResetPositions = viewModel::resetPositions,
                            onOpacityChange = viewModel::updateOpacity,
                            modifier = Modifier.weight(7f)
                        )
                        SocialShareCard(
                            socialState = socialState,
                            onRetryAuth = viewModel::retrySocialAuth,
                            onRegisterName = viewModel::registerSocialProfile,
                            onAddCompanion = viewModel::addCompanionByCode,
                            onRemoveCompanion = viewModel::removeCompanion,
                            onClearCompanionMessages = viewModel::clearCompanionMessages,
                            onVibrationChange = viewModel::setVibrationEnabled,
                            onDismissIncoming = viewModel::dismissIncomingMessage,
                            modifier = Modifier.weight(5f)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    UnitsReferenceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1024.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ControlsCard(
                            state = state,
                            isServiceRunning = isServiceRunning,
                            hasOverlayPermission = hasOverlayPermission,
                            onRequestOverlayPermission = openOverlaySettings,
                            onToggleServiceBubble = onToggleBubbleService,
                            onToggleWindowMode = onToggleWindowMode,
                            onPreset569M = { onPresetClick(EXAMPLE_INPUTS) },
                            onPreset5G = { onPresetClick(EXAMPLE_INPUTS_ALT) },
                            onResetPositions = viewModel::resetPositions,
                            onOpacityChange = viewModel::updateOpacity,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SocialShareCard(
                            socialState = socialState,
                            onRetryAuth = viewModel::retrySocialAuth,
                            onRegisterName = viewModel::registerSocialProfile,
                            onAddCompanion = viewModel::addCompanionByCode,
                            onRemoveCompanion = viewModel::removeCompanion,
                            onClearCompanionMessages = viewModel::clearCompanionMessages,
                            onVibrationChange = viewModel::setVibrationEnabled,
                            onDismissIncoming = viewModel::dismissIncomingMessage,
                            modifier = Modifier.fillMaxWidth()
                        )
                        UnitsReferenceCard(modifier = Modifier.fillMaxWidth())
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.footer_overlay_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = CalcColors.TextZinc500,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isWideScreen) 1024.dp else 600.dp)
                        .padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlsCard(
    state: CalculatorUiState,
    isServiceRunning: Boolean,
    hasOverlayPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onToggleServiceBubble: () -> Unit,
    onToggleWindowMode: () -> Unit,
    onPreset569M: () -> Unit,
    onPreset5G: () -> Unit,
    onResetPositions: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(CalcColors.CardBg)
            .border(1.dp, CalcColors.BorderOrangeSubtle, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(CalcColors.IconBoxTop, CalcColors.IconBoxBottom)
                            )
                        )
                        .border(1.dp, CalcColors.BorderAmberIcon, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = CalcColors.AmberGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.workspace_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CalcColors.TextZinc100
                )
            }
            Text(
                text = stringResource(R.string.workspace_description),
                style = MaterialTheme.typography.bodyMedium,
                color = CalcColors.TextZinc400
            )
        }

        // System overlay permission row & request button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CalcColors.InputBg)
                .border(
                    1.dp,
                    if (hasOverlayPermission) CalcColors.BorderAmberDropdown else CalcColors.BorderOrangePreset,
                    RoundedCornerShape(12.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.permission_section_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = CalcColors.TextZinc200
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (hasOverlayPermission) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.WarningAmber
                            },
                            contentDescription = null,
                            tint = if (hasOverlayPermission) CalcColors.AmberGold else CalcColors.ClearIcon,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(
                                if (hasOverlayPermission) {
                                    R.string.permission_granted
                                } else {
                                    R.string.permission_denied
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasOverlayPermission) CalcColors.AmberLight else CalcColors.ClearText
                        )
                    }
                }
            }

            Surface(
                onClick = onRequestOverlayPermission,
                shape = RoundedCornerShape(10.dp),
                color = if (hasOverlayPermission) CalcColors.ControlSecondaryBg else CalcColors.IconBoxTop,
                border = BorderStroke(
                    1.dp,
                    if (hasOverlayPermission) CalcColors.BorderZinc else CalcColors.BorderAmberIcon
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("request_overlay_permission_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = if (hasOverlayPermission) CalcColors.TextZinc200 else CalcColors.AmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (hasOverlayPermission) {
                                R.string.action_manage_overlay_permission
                            } else {
                                R.string.action_request_overlay_permission
                            }
                        ),
                        color = if (hasOverlayPermission) CalcColors.TextZinc100 else CalcColors.AmberGold,
                        fontFamily = DmSansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Background floating bubble service start/stop panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CalcColors.InputBg)
                .border(1.dp, CalcColors.BorderZinc, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.service_section_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = CalcColors.TextZinc200
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isServiceRunning) CalcColors.AmberGold else CalcColors.TextZinc600
                            )
                    )
                    Text(
                        text = stringResource(
                            if (isServiceRunning) {
                                R.string.service_status_running
                            } else {
                                R.string.service_status_stopped
                            }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isServiceRunning) CalcColors.AmberLight else CalcColors.TextZinc400
                    )
                }
            }

            if (isServiceRunning) {
                Surface(
                    onClick = onToggleServiceBubble,
                    shape = RoundedCornerShape(10.dp),
                    color = CalcColors.ClearButtonBg,
                    border = BorderStroke(1.dp, CalcColors.BorderClear),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_background_bubble_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = CalcColors.ClearIcon,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_stop_bubble),
                            color = CalcColors.ClearText,
                            fontFamily = DmSansFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CalcColors.CalcGradStart,
                                    CalcColors.CalcGradMid,
                                    CalcColors.CalcGradEnd
                                )
                            )
                        )
                        .border(1.dp, CalcColors.CalcBorder, RoundedCornerShape(10.dp))
                        .testTag("toggle_background_bubble_button")
                        .clickable(onClick = onToggleServiceBubble)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = CalcColors.TextDark,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_start_bubble),
                            color = CalcColors.TextDark,
                            fontFamily = DmSansFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick actions & presets
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onToggleWindowMode,
                shape = RoundedCornerShape(8.dp),
                color = CalcColors.ControlSecondaryBg,
                border = BorderStroke(1.dp, CalcColors.BorderOrangePreset),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("control_show_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = CalcColors.AmberPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isServiceRunning && state.mode == OverlayMode.OPEN) {
                                R.string.action_show_bubble
                            } else {
                                R.string.action_show_bar
                            }
                        ),
                        color = CalcColors.AmberLight,
                        fontFamily = DmSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            PresetChip(
                label = stringResource(R.string.action_preset_569m),
                onClick = onPreset569M,
                testTag = "preset_569m_button"
            )

            PresetChip(
                label = stringResource(R.string.action_preset_5g),
                onClick = onPreset5G,
                testTag = "preset_5g_button"
            )

            Surface(
                onClick = onResetPositions,
                shape = RoundedCornerShape(8.dp),
                color = CalcColors.ControlSecondaryBg,
                border = BorderStroke(1.dp, CalcColors.BorderZinc),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("center_overlay_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = CalcColors.TextZinc300,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_center),
                        color = CalcColors.TextZinc300,
                        fontFamily = DmSansFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.opacity_label),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = CalcColors.TextZinc300
                )
                Text(
                    text = "${(state.opacity * 100f).roundToInt()}%",
                    color = CalcColors.AmberPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Slider(
                value = state.opacity,
                onValueChange = onOpacityChange,
                valueRange = MIN_OPACITY..1f,
                colors = SliderDefaults.colors(
                    thumbColor = CalcColors.AmberPrimary,
                    activeTrackColor = CalcColors.AmberPrimary,
                    inactiveTrackColor = CalcColors.BorderZinc
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("opacity_slider")
            )
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = CalcColors.ControlSecondaryBg,
        border = BorderStroke(1.dp, CalcColors.BorderOrangePreset),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = CalcColors.AmberLight,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = CalcColors.AmberLight,
                fontFamily = DmSansFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun UnitsReferenceCard(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val unitLabelRes = mapOf(
        UnitKey.U to R.string.unit_u_label,
        UnitKey.K to R.string.unit_k_label,
        UnitKey.M to R.string.unit_m_label,
        UnitKey.G to R.string.unit_g_label,
        UnitKey.T to R.string.unit_t_label
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(CalcColors.CardBg)
            .border(1.dp, CalcColors.BorderOrangeSubtle, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.units_title),
            style = MaterialTheme.typography.titleSmall,
            color = CalcColors.AmberPrimary
        )

        Column {
            UnitKey.entries.forEachIndexed { index, unit ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = unit.code,
                            color = CalcColors.AmberPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.width(20.dp)
                        )
                        Text(
                            text = stringResource(unitLabelRes.getValue(unit)),
                            style = MaterialTheme.typography.bodySmall,
                            color = CalcColors.TextZinc300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = unit.valueText,
                        color = CalcColors.TextZinc400,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
                if (index < UnitKey.entries.lastIndex) {
                    HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)
                }
            }
        }
    }
}
