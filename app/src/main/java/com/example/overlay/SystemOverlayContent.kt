package com.example.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FirebaseSocialManager
import com.example.domain.CombatReportBuilder
import com.example.model.CompanionEntry
import com.example.model.SocialUiState
import com.example.model.UnitKey
import com.example.ui.CalculatorUiState
import com.example.ui.components.CrossedSwordsIcon
import com.example.ui.components.HistoryDrawer
import com.example.ui.components.ValidationErrorBanner
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class InlineUnitTarget {
    NONE,
    TROPAS,
    EXTRA
}

private enum class InputFieldId {
    NONE,
    TROPAS,
    DELANTERO,
    DEFENSA,
    EXTRA
}

@Composable
fun SystemBubbleContent(
    unreadCount: Int = 0,
    onTapOpen: () -> Unit,
    onDragBy: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val openBubbleCd = stringResource(R.string.calc_cd_open_bubble)
    Box(
        modifier = Modifier
            .padding(4.dp)
            .size(56.dp)
            .semantics { contentDescription = openBubbleCd }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                ) { change, dragAmount ->
                    change.consume()
                    onDragBy(dragAmount.x, dragAmount.y)
                }
            }
            .clickable(onClick = onTapOpen)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = CalcColors.AmberPrimary,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(CalcColors.BubbleBg)
                .border(2.dp, CalcColors.BorderAmberBubble, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = CalcColors.AmberGold,
                modifier = Modifier.size(26.dp)
            )
        }

        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444))
                    .border(1.5.dp, CalcColors.BubbleBg, CircleShape)
                    .testTag("bubble_unread_badge"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                    color = Color.White,
                    fontFamily = DmSansFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SystemCalculatorWindowContent(
    state: CalculatorUiState,
    socialState: SocialUiState,
    baseWidthDp: Dp,
    maxHeightDp: Dp,
    effectiveScale: Float,
    canShrink: Boolean,
    canEnlarge: Boolean,
    isWindowFocusable: Boolean,
    clearFocusNonce: Int,
    onRequestInputFocus: () -> Unit,
    onReleaseInputFocus: () -> Unit,
    onHeaderDragBy: (dx: Float, dy: Float) -> Unit,
    onHeaderDragEnd: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onShrinkOnce: () -> Unit,
    onEnlargeOnce: () -> Unit,
    onToggleExpand: () -> Unit,
    onResizePinchBy: (zoomFactor: Float) -> Unit,
    onResizeEnd: () -> Unit,
    onCopyResult: (String) -> Unit,
    onSendToCompanion: (CompanionEntry) -> Unit,
    onClearSendFeedback: () -> Unit,
    onDismissIncoming: (String) -> Unit
) {
    val baseDensity = LocalDensity.current
    val safeScale = effectiveScale.coerceAtLeast(0.5f)
    // Uniform vector scaling via LocalDensity ensures every field, digit, icon, button, padding,
    // and border scales identically together while matching WindowManager.LayoutParams.width 1:1.
    val scaledDensity = remember(baseDensity, safeScale) {
        Density(
            density = baseDensity.density * safeScale,
            fontScale = baseDensity.fontScale
        )
    }
    val maxHeightInScaledDp = (maxHeightDp.value / safeScale).dp

    val currentOnPinch by rememberUpdatedState(onResizePinchBy)
    val currentOnResizeEnd by rememberUpdatedState(onResizeEnd)
    val currentOnHeaderDrag by rememberUpdatedState(onHeaderDragBy)
    val currentOnHeaderDragEnd by rememberUpdatedState(onHeaderDragEnd)
    val currentOnRequestFocus by rememberUpdatedState(onRequestInputFocus)
    val currentOnReleaseFocus by rememberUpdatedState(onReleaseInputFocus)

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        var copied by remember { mutableStateOf(false) }
        var pestanaSeleccionada by remember { mutableStateOf("Farming") }
        val combatState by OverlayStateStore.combatState.collectAsState()
        var activeUnitPicker by remember { mutableStateOf(InlineUnitTarget.NONE) }
        var sendPickerOpen by remember { mutableStateOf(false) }
        var combatReportOpen by remember { mutableStateOf(false) }
        var pendingFocusField by remember { mutableStateOf(InputFieldId.NONE) }
        var pendingCombatFocusField by remember { mutableStateOf(CombatFieldId.NONE) }

        val tropasFocus = remember { FocusRequester() }
        val delanteroFocus = remember { FocusRequester() }
        val defensaFocus = remember { FocusRequester() }
        val extraFocus = remember { FocusRequester() }
        val combatFocusRequesters = remember { CombatFocusRequesters() }

        LaunchedEffect(copied) {
            if (copied) {
                delay(1600)
                copied = false
            }
        }

        LaunchedEffect(socialState.overlaySendFeedback?.nonce) {
            if (socialState.overlaySendFeedback != null) {
                delay(2600)
                onClearSendFeedback()
            }
        }

        // Clear Compose field focus whenever an outside touch cancels typing
        LaunchedEffect(clearFocusNonce) {
            if (clearFocusNonce > 0) {
                pendingFocusField = InputFieldId.NONE
                pendingCombatFocusField = CombatFieldId.NONE
                focusManager.clearFocus(force = true)
            }
        }

        // Once WindowManager removes FLAG_NOT_FOCUSABLE, focus the tapped input and open keyboard
        LaunchedEffect(isWindowFocusable, pendingFocusField, pendingCombatFocusField) {
            if (isWindowFocusable && pendingFocusField != InputFieldId.NONE) {
                delay(24)
                val target = when (pendingFocusField) {
                    InputFieldId.TROPAS -> tropasFocus
                    InputFieldId.DELANTERO -> delanteroFocus
                    InputFieldId.DEFENSA -> defensaFocus
                    InputFieldId.EXTRA -> extraFocus
                    InputFieldId.NONE -> null
                }
                pendingFocusField = InputFieldId.NONE
                runCatching { target?.requestFocus() }
                keyboardController?.show()
            } else if (isWindowFocusable && pendingCombatFocusField != CombatFieldId.NONE) {
                delay(24)
                val target = combatFocusRequesters.get(pendingCombatFocusField)
                pendingCombatFocusField = CombatFieldId.NONE
                runCatching { target?.requestFocus() }
                keyboardController?.show()
            }
        }

        val requestFieldFocus: (InputFieldId) -> Unit = { fieldId ->
            activeUnitPicker = InlineUnitTarget.NONE
            pendingCombatFocusField = CombatFieldId.NONE
            pendingFocusField = fieldId
            currentOnRequestFocus()
        }

        val requestCombatFieldFocus: (CombatFieldId) -> Unit = { fieldId ->
            pendingFocusField = InputFieldId.NONE
            pendingCombatFocusField = fieldId
            currentOnRequestFocus()
        }

        val releaseFocusAndKeyboard: () -> Unit = {
            pendingFocusField = InputFieldId.NONE
            pendingCombatFocusField = CombatFieldId.NONE
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            currentOnReleaseFocus()
        }

        val windowShape = RoundedCornerShape(10.dp)
        val horizontalPadding = 6.dp
        val fieldGap = 4.dp

        val triggerCalculate = {
            releaseFocusAndKeyboard()
            activeUnitPicker = InlineUnitTarget.NONE
            OverlayStateStore.calculate()
        }

        Box(
            modifier = Modifier
                .width(baseWidthDp)
                .heightIn(max = maxHeightInScaledDp)
                .alpha(state.opacity)
                .shadow(
                    elevation = 14.dp,
                    shape = windowShape,
                    ambientColor = CalcColors.OrangeFocus,
                    spotColor = Color.Black
                )
                .clip(windowShape)
                .background(CalcColors.OverlayBg)
                .border(1.5.dp, CalcColors.BorderAmberWindow, windowShape)
                .testTag("system_floating_window")
                // Two-finger pinch zoom anywhere on the overlay without blocking 1-finger taps/drags
                .pointerInput(Unit) {
                    awaitEachGesture {
                        var wasPinching = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val zoom = event.calculateZoom()
                                if (zoom.isFinite() && abs(zoom - 1f) > 0.004f) {
                                    wasPinching = true
                                    currentOnPinch(zoom)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        if (wasPinching) {
                            currentOnResizeEnd()
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Ultra-thin draggable header: single compact title line + tight controls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x1FF59E0B), Color.Transparent)
                            )
                        )
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { releaseFocusAndKeyboard() },
                                onDragEnd = { currentOnHeaderDragEnd() },
                                onDragCancel = { currentOnHeaderDragEnd() }
                            ) { change, dragAmount ->
                                change.consume()
                                currentOnHeaderDrag(dragAmount.x, dragAmount.y)
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        CalcColors.AmberGold.copy(alpha = 0.8f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Tiny centered drag indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp)
                            .width(24.dp)
                            .height(2.dp)
                            .clip(CircleShape)
                            .background(CalcColors.DragHandle)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = horizontalPadding,
                                end = 3.dp,
                                top = 4.dp,
                                bottom = 2.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start)
                        ) {
                            OverlayTabButton(
                                label = stringResource(R.string.tab_farming),
                                iconRes = R.drawable.ic_farming_tab,
                                selected = pestanaSeleccionada == "Farming",
                                testTag = "overlay_tab_farming",
                                onClick = {
                                    if (pestanaSeleccionada != "Farming") {
                                        releaseFocusAndKeyboard()
                                        sendPickerOpen = false
                                        combatReportOpen = false
                                        activeUnitPicker = InlineUnitTarget.NONE
                                        pestanaSeleccionada = "Farming"
                                    }
                                }
                            )
                            OverlayTabButton(
                                label = stringResource(R.string.tab_combate),
                                iconRes = R.drawable.ic_combate_tab,
                                selected = pestanaSeleccionada == "Combate",
                                testTag = "overlay_tab_combate",
                                onClick = {
                                    if (pestanaSeleccionada != "Combate") {
                                        releaseFocusAndKeyboard()
                                        sendPickerOpen = false
                                        activeUnitPicker = InlineUnitTarget.NONE
                                        pestanaSeleccionada = "Combate"
                                    }
                                }
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Strictly 1 click = 1 single ~10% step, zero timers/loops/auto-repeat
                            SizeStepButton(
                                enabled = canShrink,
                                contentDescription = stringResource(R.string.calc_cd_shrink),
                                icon = Icons.Rounded.Remove,
                                testTag = "overlay_shrink_button",
                                onClick = onShrinkOnce
                            )
                            SizeStepButton(
                                enabled = canEnlarge,
                                contentDescription = stringResource(R.string.calc_cd_enlarge),
                                icon = Icons.Rounded.Add,
                                testTag = "overlay_enlarge_button",
                                onClick = onEnlargeOnce
                            )
                            CompactHeaderIconButton(
                                onClick = {
                                    releaseFocusAndKeyboard()
                                    onMinimize()
                                },
                                contentDescription = stringResource(R.string.calc_cd_minimize),
                                icon = Icons.Rounded.KeyboardArrowDown,
                                tint = CalcColors.TextZinc400,
                                circleBg = false
                            )
                            CompactHeaderIconButton(
                                onClick = {
                                    releaseFocusAndKeyboard()
                                    onClose()
                                },
                                contentDescription = stringResource(R.string.calc_cd_close),
                                icon = Icons.Rounded.Close,
                                tint = CalcColors.TextZinc200,
                                circleBg = true
                            )
                            CompactHeaderIconButton(
                                onClick = {
                                    releaseFocusAndKeyboard()
                                    onToggleExpand()
                                },
                                contentDescription = stringResource(
                                    if (state.expandedWidth) {
                                        R.string.calc_cd_contract
                                    } else {
                                        R.string.calc_cd_expand
                                    }
                                ),
                                icon = if (state.expandedWidth) {
                                    Icons.Rounded.CloseFullscreen
                                } else {
                                    Icons.Rounded.OpenInFull
                                },
                                tint = CalcColors.TextZinc400,
                                circleBg = false
                            )
                        }
                    }
                }

                HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

                // Compact incoming message banner (only visible when a private result arrived)
                socialState.activeIncomingMessage?.let { incoming ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xE6261A06))
                            .border(
                                width = 1.dp,
                                color = CalcColors.AmberGold.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(0.dp)
                            )
                            .padding(horizontal = horizontalPadding, vertical = 3.dp)
                            .testTag("overlay_incoming_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkEmailUnread,
                            contentDescription = null,
                            tint = CalcColors.AmberGold,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.social_incoming_format,
                                incoming.de,
                                incoming.resultado
                            ),
                            color = CalcColors.TextWhite,
                            fontFamily = DmSansFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                onCopyResult(incoming.resultado)
                                onDismissIncoming(incoming.id)
                            },
                            shape = RoundedCornerShape(4.dp),
                            color = CalcColors.AmberPrimary,
                            modifier = Modifier
                                .height(19.dp)
                                .testTag("overlay_incoming_copy_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.action_copy),
                                    color = CalcColors.TextDark,
                                    fontFamily = DmSansFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            onClick = { onDismissIncoming(incoming.id) },
                            shape = RoundedCornerShape(4.dp),
                            color = CalcColors.CopyButtonBg,
                            border = BorderStroke(1.dp, CalcColors.BorderCopy),
                            modifier = Modifier
                                .height(19.dp)
                                .testTag("overlay_incoming_close_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Cerrar",
                                    color = CalcColors.TextZinc200,
                                    fontFamily = DmSansFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                when (pestanaSeleccionada) {
                    "Combate" -> {
                        CombatTabContent(
                            state = combatState,
                            focusRequesters = combatFocusRequesters,
                            canSend = combatState.output.valid &&
                                combatState.toShareableResult().isNotEmpty() &&
                                !socialState.isSending,
                            sendPickerOpen = sendPickerOpen,
                            onRequestFieldFocus = requestCombatFieldFocus,
                            onReleaseFocus = releaseFocusAndKeyboard,
                            onUpdateFromResult = {
                                if (combatState.output.valid && combatState.output.hasCalculation) {
                                    sendPickerOpen = false
                                    combatReportOpen = true
                                }
                            },
                            onToggleSend = {
                                combatReportOpen = false
                                sendPickerOpen = !sendPickerOpen
                            },
                            onClear = {
                                sendPickerOpen = false
                                combatReportOpen = false
                                OverlayStateStore.clearCombat()
                            }
                        )
                    }

                    else -> {
                        // ROW 1: Tight horizontal inputs row with right-aligned numbers hugging unit/`%`
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPadding, vertical = 4.dp)
                        ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(fieldGap)
                    ) {
                        CompactCalcField(
                            label = stringResource(R.string.field_tropas),
                            icon = Icons.Rounded.Groups,
                            value = state.inputs.tropas,
                            onValueChange = OverlayStateStore::updateTropas,
                            placeholder = stringResource(R.string.placeholder_tropas),
                            testTag = "overlay_input_tropas",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            focusRequester = tropasFocus,
                            onRequestFocus = { requestFieldFocus(InputFieldId.TROPAS) },
                            unitValue = state.inputs.tropasUnit,
                            unitContentDescription = stringResource(R.string.calc_cd_tropas_unit),
                            onUnitClick = {
                                releaseFocusAndKeyboard()
                                activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.TROPAS) {
                                    InlineUnitTarget.NONE
                                } else {
                                    InlineUnitTarget.TROPAS
                                }
                            },
                            modifier = Modifier.weight(88f)
                        )

                        CompactCalcField(
                            label = "Del. %",
                            icon = CrossedSwordsIcon,
                            value = state.inputs.delantero,
                            onValueChange = OverlayStateStore::updateDelantero,
                            placeholder = stringResource(R.string.placeholder_delantero),
                            testTag = "overlay_input_delantero",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            focusRequester = delanteroFocus,
                            onRequestFocus = { requestFieldFocus(InputFieldId.DELANTERO) },
                            suffixText = "%",
                            modifier = Modifier.weight(62f)
                        )

                        CompactCalcField(
                            label = "Def. %",
                            icon = Icons.Rounded.Shield,
                            value = state.inputs.defensa,
                            onValueChange = OverlayStateStore::updateDefensa,
                            placeholder = stringResource(R.string.placeholder_defensa),
                            testTag = "overlay_input_defensa",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            focusRequester = defensaFocus,
                            onRequestFocus = { requestFieldFocus(InputFieldId.DEFENSA) },
                            suffixText = "%",
                            modifier = Modifier.weight(62f)
                        )

                        CompactCalcField(
                            label = stringResource(R.string.field_extra),
                            icon = Icons.Rounded.AutoAwesome,
                            value = state.inputs.extra,
                            onValueChange = OverlayStateStore::updateExtra,
                            placeholder = stringResource(R.string.placeholder_extra),
                            testTag = "overlay_input_extra",
                            imeAction = ImeAction.Done,
                            onImeAction = triggerCalculate,
                            focusRequester = extraFocus,
                            onRequestFocus = { requestFieldFocus(InputFieldId.EXTRA) },
                            unitValue = state.inputs.extraUnit,
                            unitContentDescription = stringResource(R.string.calc_cd_extra_unit),
                            onUnitClick = {
                                releaseFocusAndKeyboard()
                                activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.EXTRA) {
                                    InlineUnitTarget.NONE
                                } else {
                                    InlineUnitTarget.EXTRA
                                }
                            },
                            modifier = Modifier.weight(88f)
                        )

                        CompactCalculateButton(onClick = triggerCalculate)
                    }

                    // Inline unit selector bar — zero child Popup windows inside SYSTEM_ALERT_WINDOW
                    AnimatedVisibility(
                        visible = activeUnitPicker != InlineUnitTarget.NONE,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val isTropas = activeUnitPicker == InlineUnitTarget.TROPAS
                        val selectedUnit =
                            if (isTropas) state.inputs.tropasUnit else state.inputs.extraUnit
                        val pickerLabel = stringResource(
                            if (isTropas) R.string.calc_cd_tropas_unit else R.string.calc_cd_extra_unit
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CalcColors.HistoryBg)
                                .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = pickerLabel,
                                color = CalcColors.TextZinc400,
                                fontFamily = DmSansFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                            UnitKey.entries.forEach { unit ->
                                val selected = unit == selectedUnit
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(24.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            if (selected) CalcColors.AmberPrimary else CalcColors.DropdownBottom
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) CalcColors.AmberGold else CalcColors.BorderAmberDropdown,
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable {
                                            if (isTropas) {
                                                OverlayStateStore.updateTropasUnit(unit)
                                            } else {
                                                OverlayStateStore.updateExtraUnit(unit)
                                            }
                                            activeUnitPicker = InlineUnitTarget.NONE
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unit.code,
                                        color = if (selected) CalcColors.TextDark else CalcColors.AmberMid,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    state.error?.let { ValidationErrorBanner(it) }
                }

                HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

                // ROW 2: Resultado tightly paired next to Copiar / Enviar / Limpiar / Historial >
                CompactResultActionRow(
                    resultText = state.resultText,
                    summaryText = state.summaryText,
                    copied = copied,
                    canSend = state.resultText != null && !socialState.isSending,
                    sendPickerOpen = sendPickerOpen,
                    historyOpen = state.historyOpen,
                    horizontalPadding = horizontalPadding,
                    onCopy = {
                        releaseFocusAndKeyboard()
                        state.resultText?.let { value ->
                            onCopyResult(value)
                            copied = true
                        }
                    },
                    onToggleSend = {
                        releaseFocusAndKeyboard()
                        activeUnitPicker = InlineUnitTarget.NONE
                        sendPickerOpen = !sendPickerOpen
                    },
                    onClear = {
                        releaseFocusAndKeyboard()
                        activeUnitPicker = InlineUnitTarget.NONE
                        sendPickerOpen = false
                        OverlayStateStore.clear()
                    },
                    onToggleHistory = {
                        releaseFocusAndKeyboard()
                        sendPickerOpen = false
                        OverlayStateStore.toggleHistory()
                    }
                )
                    }
                }

                // Inline quick companion selector — zero child Popup windows inside SYSTEM_ALERT_WINDOW
                AnimatedVisibility(
                    visible = sendPickerOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val lastComp = socialState.lastCompanion
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = horizontalPadding, end = 18.dp, bottom = 4.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CalcColors.HistoryBg)
                            .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (socialState.companions.isEmpty()) {
                                    stringResource(R.string.social_no_companions_overlay)
                                } else {
                                    stringResource(R.string.social_send_to_title)
                                },
                                color = CalcColors.TextZinc300,
                                fontFamily = DmSansFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.calc_cd_close),
                                tint = CalcColors.TextZinc400,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { sendPickerOpen = false }
                            )
                        }

                        if (socialState.companions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Show last used companion first highlighted for instant 1-tap repeat send
                                val ordered = if (lastComp != null) {
                                    listOf(lastComp) + socialState.companions.filterNot {
                                        it.codigo == lastComp.codigo
                                    }
                                } else {
                                    socialState.companions
                                }
                                ordered.forEach { comp ->
                                    val isLast = comp.codigo == socialState.lastCompanionCode
                                    Surface(
                                        onClick = {
                                            sendPickerOpen = false
                                            if (pestanaSeleccionada == "Combate") {
                                                FirebaseSocialManager.sendResultToCompanion(
                                                    comp,
                                                    combatState.toShareableResult()
                                                )
                                            } else {
                                                onSendToCompanion(comp)
                                            }
                                        },
                                        shape = RoundedCornerShape(5.dp),
                                        color = if (isLast) CalcColors.AmberPrimary else CalcColors.DropdownBottom,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isLast) CalcColors.AmberGold else CalcColors.BorderAmberDropdown
                                        ),
                                        modifier = Modifier
                                            .height(22.dp)
                                            .testTag("overlay_send_to_${comp.codigo}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Send,
                                                contentDescription = null,
                                                tint = if (isLast) CalcColors.TextDark else CalcColors.AmberGold,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = comp.nombre,
                                                color = if (isLast) CalcColors.TextDark else CalcColors.AmberLight,
                                                fontFamily = DmSansFontFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tiny inline send confirmation / offline error toast
                socialState.overlaySendFeedback?.let { feedback ->
                    Text(
                        text = feedback.text,
                        color = if (feedback.isError) CalcColors.ClearText else CalcColors.AmberLight,
                        fontFamily = DmSansFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = horizontalPadding, end = 20.dp, bottom = 3.dp)
                            .testTag("overlay_send_feedback_text")
                    )
                }

                // Expandable history drawer directly below Row 2 (Farming tab only)
                HistoryDrawer(
                    visible = pestanaSeleccionada == "Farming" && state.historyOpen,
                    history = state.history,
                    onLoadEntry = { entry ->
                        releaseFocusAndKeyboard()
                        activeUnitPicker = InlineUnitTarget.NONE
                        OverlayStateStore.loadHistoryEntry(entry)
                    },
                    onClearHistory = {
                        releaseFocusAndKeyboard()
                        OverlayStateStore.clearHistory()
                    }
                )
            }

            // Full calculation report modal over the Combate tab (no resize/deformation)
            if (combatReportOpen && pestanaSeleccionada == "Combate") {
                val combatReport = remember(combatState.inputs, combatState.output) {
                    CombatReportBuilder.build(combatState.inputs, combatState.output)
                }
                LaunchedEffect(combatReport) {
                    if (combatReport == null) {
                        combatReportOpen = false
                    }
                }
                if (combatReport != null) {
                    CombatReportDialogOverlay(
                        report = combatReport,
                        onClose = { combatReportOpen = false },
                        modifier = Modifier.matchParentSize()
                    )
                }
            }

            // Visual diagonal resize indicator (↘).
            // All touch interception is handled natively at OverlayRootContainer.dispatchTouchEvent
            // so dragging follows the finger 1:1 from ACTION_DOWN without any feedback loop.
            val resizeCd = stringResource(R.string.calc_cd_resize_corner)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .testTag("overlay_resize_corner")
                    .semantics { contentDescription = resizeCd },
                contentAlignment = Alignment.BottomEnd
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                ) {
                    val arrowColor = CalcColors.AmberGold.copy(alpha = 0.85f)
                    val tickColor = CalcColors.AmberPrimary.copy(alpha = 0.4f)
                    val w = size.width
                    val h = size.height
                    val stroke = Stroke(
                        width = 1.3.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )

                    drawLine(
                        color = tickColor,
                        start = Offset(w * 0.20f, h * 0.90f),
                        end = Offset(w * 0.90f, h * 0.20f),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = arrowColor,
                        start = Offset(w * 0.44f, h * 0.44f),
                        end = Offset(w * 0.88f, h * 0.88f),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val head = Path().apply {
                        moveTo(w * 0.56f, h * 0.88f)
                        lineTo(w * 0.88f, h * 0.88f)
                        lineTo(w * 0.88f, h * 0.56f)
                    }
                    drawPath(head, color = arrowColor, style = stroke)
                }
            }
        }
    }
}

@Composable
private fun SizeStepButton(
    enabled: Boolean,
    contentDescription: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(width = 19.dp, height = 17.dp)
            .clip(shape)
            .background(if (enabled) CalcColors.DropdownBottom else Color(0x66121215))
            .border(
                1.dp,
                if (enabled) CalcColors.BorderAmberDropdown else CalcColors.BorderZinc,
                shape
            )
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) CalcColors.AmberGold else CalcColors.TextZinc600,
            modifier = Modifier.size(11.dp)
        )
    }
}

@Composable
private fun CompactHeaderIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    tint: Color,
    circleBg: Boolean
) {
    Box(
        modifier = Modifier
            .size(width = 19.dp, height = 18.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        if (circleBg) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC27272A))
                    .border(1.dp, Color(0x993F3F46), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(10.dp)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun CompactCalcField(
    label: String,
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    focusRequester: FocusRequester,
    onRequestFocus: () -> Unit,
    modifier: Modifier = Modifier,
    unitValue: UnitKey? = null,
    unitContentDescription: String = "",
    onUnitClick: (() -> Unit)? = null,
    suffixText: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(6.dp)
    val borderColor = if (focused) CalcColors.OrangeFocus else CalcColors.BorderInput
    val textSize = 11.5.sp
    val currentOnRequestFocus by rememberUpdatedState(onRequestFocus)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CalcColors.AmberPrimary,
                modifier = Modifier.size(9.5.dp)
            )
            Text(
                text = label,
                color = CalcColors.TextZinc200,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 8.5.sp,
                lineHeight = 9.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(shape)
                .background(CalcColors.InputBg)
                .border(1.dp, borderColor, shape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = if (unitValue != null) 2.dp else 1.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            currentOnRequestFocus()
                        }
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = CalcColors.TextZinc600,
                        fontFamily = DmSansFontFamily,
                        fontSize = textSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = CalcColors.TextWhite,
                        fontFamily = DmSansFontFamily,
                        fontSize = textSize,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        fontFeatureSettings = "tnum"
                    ),
                    cursorBrush = SolidColor(CalcColors.AmberGold),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onImeAction() },
                        onGo = { onImeAction() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag(testTag)
                        .onFocusChanged { focused = it.isFocused }
                )
            }

            if (unitValue != null && onUnitClick != null) {
                Row(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(CalcColors.DropdownTop, CalcColors.DropdownBottom)
                            )
                        )
                        .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(4.dp))
                        .semantics { contentDescription = "$unitContentDescription: ${unitValue.code}" }
                        .clickable(onClick = onUnitClick)
                        .padding(horizontal = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text(
                        text = unitValue.code,
                        color = CalcColors.AmberMid,
                        fontFamily = DmSansFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = CalcColors.TextZinc300,
                        modifier = Modifier.size(10.dp)
                    )
                }
            } else if (suffixText != null) {
                Text(
                    text = suffixText,
                    color = CalcColors.TextZinc400,
                    fontFamily = DmSansFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactCalculateButton(
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val calculateCd = stringResource(R.string.action_calculate)
    Box(
        modifier = Modifier
            .height(28.dp)
            .width(72.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CalcColors.CalcGradStart,
                        CalcColors.CalcGradMid,
                        CalcColors.CalcGradEnd
                    )
                )
            )
            .border(1.dp, CalcColors.CalcBorder, shape)
            .testTag("overlay_calculate_button")
            .semantics { contentDescription = calculateCd }
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = CalcColors.TextDark,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = calculateCd,
                color = CalcColors.TextDark,
                fontFamily = DmSansFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CompactResultActionRow(
    resultText: String?,
    summaryText: String?,
    copied: Boolean,
    canSend: Boolean,
    sendPickerOpen: Boolean,
    historyOpen: Boolean,
    horizontalPadding: Dp,
    onCopy: () -> Unit,
    onToggleSend: () -> Unit,
    onClear: () -> Unit,
    onToggleHistory: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (historyOpen) 90f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "compact_history_chevron"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = 18.dp,
                top = 4.dp,
                bottom = 5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Left: Resultado + value + summary stacked tightly (no weight push!)
        Column(
            modifier = Modifier.weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = CalcColors.AmberMid,
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = stringResource(R.string.result_label),
                    color = CalcColors.TextZinc300,
                    fontFamily = DmSansFontFamily,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 9.sp,
                    maxLines = 1
                )
            }
            Text(
                text = resultText ?: stringResource(R.string.result_empty),
                color = if (resultText != null) CalcColors.AmberGold else CalcColors.TextZinc600,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 19.sp,
                letterSpacing = (-0.4).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("overlay_result_value")
            )
            Text(
                text = summaryText ?: stringResource(R.string.result_empty_hint),
                color = CalcColors.TextZinc400,
                fontFamily = DmSansFontFamily,
                fontSize = 7.5.sp,
                lineHeight = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right: Copiar + Enviar + Limpiar + Historial > sitting directly next to Resultado
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val btnHeight = 23.dp
            val btnFontSize = 8.5.sp
            val btnIconSize = 10.dp
            val btnPadH = 4.dp

            Surface(
                onClick = onCopy,
                enabled = resultText != null,
                shape = RoundedCornerShape(5.dp),
                color = if (resultText != null) {
                    CalcColors.CopyButtonBg
                } else {
                    CalcColors.CopyButtonBg.copy(alpha = 0.45f)
                },
                border = BorderStroke(1.dp, CalcColors.BorderCopy),
                modifier = Modifier
                    .height(btnHeight)
                    .testTag("overlay_copy_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = btnPadH),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = if (copied) CalcColors.AmberGold else CalcColors.TextWhite,
                        modifier = Modifier.size(btnIconSize)
                    )
                    Text(
                        text = stringResource(if (copied) R.string.action_copied else R.string.action_copy),
                        color = if (resultText != null) CalcColors.TextWhite else CalcColors.TextZinc500,
                        fontFamily = DmSansFontFamily,
                        fontSize = btnFontSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                onClick = onToggleSend,
                enabled = canSend,
                shape = RoundedCornerShape(5.dp),
                color = when {
                    sendPickerOpen -> CalcColors.AmberPrimary
                    canSend -> CalcColors.IconBoxTop
                    else -> CalcColors.IconBoxTop.copy(alpha = 0.4f)
                },
                border = BorderStroke(
                    1.dp,
                    if (canSend) CalcColors.BorderAmberDropdown else CalcColors.BorderZinc
                ),
                modifier = Modifier
                    .height(btnHeight)
                    .testTag("overlay_send_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = btnPadH),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        tint = when {
                            sendPickerOpen -> CalcColors.TextDark
                            canSend -> CalcColors.AmberGold
                            else -> CalcColors.TextZinc500
                        },
                        modifier = Modifier.size(btnIconSize)
                    )
                    Text(
                        text = stringResource(R.string.action_send),
                        color = when {
                            sendPickerOpen -> CalcColors.TextDark
                            canSend -> CalcColors.AmberLight
                            else -> CalcColors.TextZinc500
                        },
                        fontFamily = DmSansFontFamily,
                        fontSize = btnFontSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                onClick = onClear,
                shape = RoundedCornerShape(5.dp),
                color = CalcColors.ClearButtonBg,
                border = BorderStroke(1.dp, CalcColors.BorderClear),
                modifier = Modifier
                    .height(btnHeight)
                    .testTag("overlay_clear_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = btnPadH),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        tint = CalcColors.ClearIcon,
                        modifier = Modifier.size(btnIconSize)
                    )
                    Text(
                        text = stringResource(R.string.action_clear),
                        color = CalcColors.ClearText,
                        fontFamily = DmSansFontFamily,
                        fontSize = btnFontSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier
                    .height(btnHeight)
                    .clip(RoundedCornerShape(5.dp))
                    .testTag("overlay_history_toggle_button")
                    .clickable(onClick = onToggleHistory)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = CalcColors.AmberTextSoft,
                    modifier = Modifier.size(btnIconSize)
                )
                Text(
                    text = stringResource(R.string.action_history),
                    color = CalcColors.AmberTextSoft,
                    fontFamily = DmSansFontFamily,
                    fontSize = btnFontSize,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = CalcColors.AmberTextSoft,
                    modifier = Modifier
                        .size(btnIconSize)
                        .rotate(chevronRotation)
                )
            }
        }
    }
}

@Composable
private fun OverlayTabButton(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
    val bgBrush = if (selected) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF47300A), Color(0xFF231705))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF141B29), Color(0xFF0E131D))
        )
    }
    val borderColor = if (selected) CalcColors.AmberGold else Color(0xFF2E3B55)
    val contentColor = if (selected) Color.White else CalcColors.TextZinc200
    val underlineColor = CalcColors.AmberGold

    Row(
        modifier = Modifier
            .height(22.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderColor, shape)
            .drawBehind {
                if (selected) {
                    val strokePx = 2.dp.toPx()
                    drawRect(
                        color = underlineColor,
                        topLeft = Offset(0f, size.height - strokePx),
                        size = androidx.compose.ui.geometry.Size(size.width, strokePx)
                    )
                }
            }
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontFamily = OutfitFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 9.5.sp,
            lineHeight = 10.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

