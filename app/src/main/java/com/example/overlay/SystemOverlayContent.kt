package com.example.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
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
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MAX_WINDOW_SCALE
import com.example.model.MIN_WINDOW_SCALE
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

@Composable
fun SystemBubbleContent(
    onTapOpen: () -> Unit,
    onDragBy: (dx: Float, dy: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val openBubbleCd = stringResource(R.string.calc_cd_open_bubble)
    Box(
        modifier = Modifier
            .padding(4.dp)
            .size(56.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = CalcColors.AmberPrimary,
                spotColor = Color.Black
            )
            .clip(CircleShape)
            .background(CalcColors.BubbleBg)
            .border(2.dp, CalcColors.BorderAmberBubble, CircleShape)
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
            .clickable(onClick = onTapOpen),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = CalcColors.AmberGold,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun SystemCalculatorWindowContent(
    state: CalculatorUiState,
    baseWidthDp: Dp,
    maxHeightDp: Dp,
    onHeaderDragBy: (dx: Float, dy: Float) -> Unit,
    onHeaderDragEnd: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onShrink: () -> Unit,
    onEnlarge: () -> Unit,
    onToggleExpand: () -> Unit,
    onResizeDragBy: (dx: Float, dy: Float) -> Unit,
    onResizePinchBy: (zoomFactor: Float) -> Unit,
    onResizeEnd: () -> Unit,
    onCopyResult: (String) -> Unit
) {
    val baseDensity = LocalDensity.current
    val effectiveScale = state.windowScale.coerceIn(MIN_WINDOW_SCALE, MAX_WINDOW_SCALE)
    // Scaling LocalDensity uniformly scales every field, text, icon, padding, border, button,
    // and touch target proportionally as crisp native vectors while preserving exact aspect ratio.
    val scaledDensity = remember(baseDensity, effectiveScale) {
        Density(
            density = baseDensity.density * effectiveScale,
            fontScale = baseDensity.fontScale
        )
    }
    val maxHeightInScaledDp = (maxHeightDp.value / effectiveScale).dp

    val currentOnPinch by rememberUpdatedState(onResizePinchBy)
    val currentOnResizeDrag by rememberUpdatedState(onResizeDragBy)
    val currentOnResizeEnd by rememberUpdatedState(onResizeEnd)
    val currentOnHeaderDrag by rememberUpdatedState(onHeaderDragBy)
    val currentOnHeaderDragEnd by rememberUpdatedState(onHeaderDragEnd)

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        val focusManager = LocalFocusManager.current
        var copied by remember { mutableStateOf(false) }
        var activeUnitPicker by remember { mutableStateOf(InlineUnitTarget.NONE) }

        LaunchedEffect(copied) {
            if (copied) {
                delay(1600)
                copied = false
            }
        }

        val isWide = baseWidthDp >= 560.dp
        val windowShape = RoundedCornerShape(14.dp)
        val horizontalPadding = if (isWide) 12.dp else 8.dp
        val fieldGap = if (isWide) 8.dp else 4.dp
        val canShrink = effectiveScale > MIN_WINDOW_SCALE + 0.025f
        val canEnlarge = effectiveScale < MAX_WINDOW_SCALE - 0.025f

        val triggerCalculate = {
            focusManager.clearFocus()
            activeUnitPicker = InlineUnitTarget.NONE
            OverlayStateStore.calculate()
        }

        Box(
            modifier = Modifier
                .width(baseWidthDp)
                .heightIn(max = maxHeightInScaledDp)
                .alpha(state.opacity)
                .shadow(
                    elevation = 18.dp,
                    shape = windowShape,
                    ambientColor = CalcColors.OrangeFocus,
                    spotColor = Color.Black
                )
                .clip(windowShape)
                .background(CalcColors.OverlayBg)
                .border(1.dp, CalcColors.BorderAmberWindow, windowShape)
                .testTag("system_floating_window")
                // Two-finger pinch zoom anywhere on the overlay without interfering with 1-finger taps/drags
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
                // Ultra-compact draggable panoramic header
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

                    // Centered tiny drag handle pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .width(34.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(CalcColors.DragHandle)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = horizontalPadding,
                                end = 4.dp,
                                top = 7.dp,
                                bottom = 4.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isWide) 28.dp else 24.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                CalcColors.IconBoxTop,
                                                CalcColors.IconBoxBottom
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        CalcColors.BorderAmberIcon,
                                        RoundedCornerShape(7.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = CalcColors.AmberGold,
                                    modifier = Modifier.size(if (isWide) 16.dp else 14.dp)
                                )
                            }

                            if (isWide) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.calc_title),
                                        color = CalcColors.TextWhite,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = stringResource(R.string.calc_subtitle),
                                        color = CalcColors.TextZinc400,
                                        fontFamily = DmSansFontFamily,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.calc_title),
                                    color = CalcColors.TextWhite,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // Quick step size buttons: [ − ] and [ + ] (Chica / Mediana / Grande)
                            SizeStepButton(
                                onClick = onShrink,
                                enabled = canShrink,
                                contentDescription = stringResource(R.string.calc_cd_shrink),
                                icon = Icons.Rounded.Remove,
                                testTag = "overlay_shrink_button"
                            )
                            SizeStepButton(
                                onClick = onEnlarge,
                                enabled = canEnlarge,
                                contentDescription = stringResource(R.string.calc_cd_enlarge),
                                icon = Icons.Rounded.Add,
                                testTag = "overlay_enlarge_button"
                            )

                            CompactHeaderIconButton(
                                onClick = onMinimize,
                                contentDescription = stringResource(R.string.calc_cd_minimize),
                                icon = Icons.Rounded.KeyboardArrowDown,
                                tint = CalcColors.TextZinc400,
                                circleBg = false
                            )
                            CompactHeaderIconButton(
                                onClick = onClose,
                                contentDescription = stringResource(R.string.calc_cd_close),
                                icon = Icons.Rounded.Close,
                                tint = CalcColors.TextZinc200,
                                circleBg = true
                            )
                            CompactHeaderIconButton(
                                onClick = onToggleExpand,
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

                // ROW 1: Always ONE horizontal panoramic row (4 fields + Calcular button)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 7.dp)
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
                            isWide = isWide,
                            unitValue = state.inputs.tropasUnit,
                            unitContentDescription = stringResource(R.string.calc_cd_tropas_unit),
                            onUnitClick = {
                                activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.TROPAS) {
                                    InlineUnitTarget.NONE
                                } else {
                                    InlineUnitTarget.TROPAS
                                }
                            },
                            modifier = Modifier.weight(if (isWide) 1.2f else 1.28f)
                        )

                        CompactCalcField(
                            label = if (isWide) stringResource(R.string.field_delantero) else "Del. %",
                            icon = CrossedSwordsIcon,
                            value = state.inputs.delantero,
                            onValueChange = OverlayStateStore::updateDelantero,
                            placeholder = stringResource(R.string.placeholder_delantero),
                            testTag = "overlay_input_delantero",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            isWide = isWide,
                            suffixText = "%",
                            modifier = Modifier.weight(if (isWide) 0.96f else 0.92f)
                        )

                        CompactCalcField(
                            label = if (isWide) stringResource(R.string.field_defensa) else "Def. %",
                            icon = Icons.Rounded.Shield,
                            value = state.inputs.defensa,
                            onValueChange = OverlayStateStore::updateDefensa,
                            placeholder = stringResource(R.string.placeholder_defensa),
                            testTag = "overlay_input_defensa",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            isWide = isWide,
                            suffixText = "%",
                            modifier = Modifier.weight(if (isWide) 0.96f else 0.92f)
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
                            isWide = isWide,
                            unitValue = state.inputs.extraUnit,
                            unitContentDescription = stringResource(R.string.calc_cd_extra_unit),
                            onUnitClick = {
                                activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.EXTRA) {
                                    InlineUnitTarget.NONE
                                } else {
                                    InlineUnitTarget.EXTRA
                                }
                            },
                            modifier = Modifier.weight(if (isWide) 1.15f else 1.22f)
                        )

                        CompactCalculateButton(
                            isWide = isWide,
                            onClick = triggerCalculate
                        )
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
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CalcColors.HistoryBg)
                                .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = pickerLabel,
                                color = CalcColors.TextZinc400,
                                fontFamily = DmSansFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            UnitKey.entries.forEach { unit ->
                                val selected = unit == selectedUnit
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (selected) CalcColors.AmberPrimary else CalcColors.DropdownBottom
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) CalcColors.AmberGold else CalcColors.BorderAmberDropdown,
                                            RoundedCornerShape(6.dp)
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    state.error?.let { ValidationErrorBanner(it) }
                }

                HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

                // ROW 2: Always ONE inline horizontal row (Resultado left + Copiar / Limpiar / Historial right)
                CompactResultActionRow(
                    resultText = state.resultText,
                    summaryText = state.summaryText,
                    copied = copied,
                    historyOpen = state.historyOpen,
                    isWide = isWide,
                    horizontalPadding = horizontalPadding,
                    onCopy = {
                        state.resultText?.let { value ->
                            onCopyResult(value)
                            copied = true
                        }
                    },
                    onClear = {
                        activeUnitPicker = InlineUnitTarget.NONE
                        OverlayStateStore.clear()
                    },
                    onToggleHistory = OverlayStateStore::toggleHistory
                )

                // Expandable history drawer directly below Row 2
                HistoryDrawer(
                    visible = state.historyOpen,
                    history = state.history,
                    onLoadEntry = { entry ->
                        activeUnitPicker = InlineUnitTarget.NONE
                        OverlayStateStore.loadHistoryEntry(entry)
                    },
                    onClearHistory = OverlayStateStore::clearHistory
                )
            }

            // Visible diagonal resize handle (↘) anchored in the bottom-right corner
            val resizeCd = stringResource(R.string.calc_cd_resize_corner)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .testTag("overlay_resize_corner")
                    .semantics { contentDescription = resizeCd }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { currentOnResizeEnd() },
                            onDragCancel = { currentOnResizeEnd() }
                        ) { change, dragAmount ->
                            change.consume()
                            currentOnResizeDrag(dragAmount.x, dragAmount.y)
                        }
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                ) {
                    val arrowColor = CalcColors.AmberGold.copy(alpha = 0.85f)
                    val tickColor = CalcColors.AmberPrimary.copy(alpha = 0.45f)
                    val w = size.width
                    val h = size.height
                    val stroke = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )

                    // Subtle diagonal grip line behind the arrow
                    drawLine(
                        color = tickColor,
                        start = Offset(w * 0.22f, h * 0.92f),
                        end = Offset(w * 0.92f, h * 0.22f),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Crisp ↘ corner arrow
                    drawLine(
                        color = arrowColor,
                        start = Offset(w * 0.46f, h * 0.46f),
                        end = Offset(w * 0.90f, h * 0.90f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val head = Path().apply {
                        moveTo(w * 0.56f, h * 0.90f)
                        lineTo(w * 0.90f, h * 0.90f)
                        lineTo(w * 0.90f, h * 0.56f)
                    }
                    drawPath(head, color = arrowColor, style = stroke)
                }
            }
        }
    }
}

@Composable
private fun SizeStepButton(
    onClick: () -> Unit,
    enabled: Boolean,
    contentDescription: String,
    icon: ImageVector,
    testTag: String
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier
            .size(width = 24.dp, height = 22.dp)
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
            modifier = Modifier.size(13.dp)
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
            .size(width = 26.dp, height = 26.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        if (circleBg) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC27272A))
                    .border(1.dp, Color(0x993F3F46), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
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
    isWide: Boolean,
    modifier: Modifier = Modifier,
    unitValue: UnitKey? = null,
    unitContentDescription: String = "",
    onUnitClick: (() -> Unit)? = null,
    suffixText: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(9.dp)
    val borderColor = if (focused) CalcColors.OrangeFocus else CalcColors.BorderInput
    val fieldHeight = if (isWide) 42.dp else 36.dp
    val textSize = if (isWide) 16.sp else 13.sp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CalcColors.AmberPrimary,
                modifier = Modifier.size(if (isWide) 13.dp else 11.dp)
            )
            Text(
                text = label,
                color = CalcColors.TextZinc200,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = if (isWide) 11.sp else 10.sp,
                lineHeight = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight)
                .clip(shape)
                .background(CalcColors.InputBg)
                .border(1.dp, borderColor, shape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (isWide) 10.dp else 6.dp, end = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = CalcColors.TextZinc600,
                        fontFamily = DmSansFontFamily,
                        fontSize = textSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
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
                        .testTag(testTag)
                        .onFocusChanged { focused = it.isFocused }
                )
            }

            if (unitValue != null && onUnitClick != null) {
                Row(
                    modifier = Modifier
                        .padding(end = 3.dp)
                        .height(if (isWide) 30.dp else 26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(CalcColors.DropdownTop, CalcColors.DropdownBottom)
                            )
                        )
                        .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(6.dp))
                        .semantics { contentDescription = "$unitContentDescription: ${unitValue.code}" }
                        .clickable(onClick = onUnitClick)
                        .padding(horizontal = if (isWide) 7.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = unitValue.code,
                        color = CalcColors.AmberMid,
                        fontFamily = DmSansFontFamily,
                        fontSize = if (isWide) 12.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = CalcColors.TextZinc300,
                        modifier = Modifier.size(if (isWide) 13.dp else 11.dp)
                    )
                }
            } else if (suffixText != null) {
                Text(
                    text = suffixText,
                    color = CalcColors.TextZinc400,
                    fontFamily = DmSansFontFamily,
                    fontSize = if (isWide) 14.sp else 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = if (isWide) 9.dp else 5.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactCalculateButton(
    isWide: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(9.dp)
    val calculateCd = stringResource(R.string.action_calculate)
    Box(
        modifier = Modifier
            .height(if (isWide) 42.dp else 36.dp)
            .widthIn(min = if (isWide) 98.dp else 44.dp)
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
            .padding(horizontal = if (isWide) 14.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = CalcColors.TextDark,
                modifier = Modifier.size(if (isWide) 17.dp else 18.dp)
            )
            if (isWide) {
                Text(
                    text = calculateCd,
                    color = CalcColors.TextDark,
                    fontFamily = DmSansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun CompactResultActionRow(
    resultText: String?,
    summaryText: String?,
    copied: Boolean,
    historyOpen: Boolean,
    isWide: Boolean,
    horizontalPadding: Dp,
    onCopy: () -> Unit,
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
                end = horizontalPadding + 14.dp,
                top = if (isWide) 8.dp else 6.dp,
                bottom = if (isWide) 9.dp else 7.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Resultado + value + compact summary
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (isWide) 12.dp else 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = CalcColors.AmberMid,
                    modifier = Modifier.size(if (isWide) 13.dp else 11.dp)
                )
                Text(
                    text = stringResource(R.string.result_label),
                    color = CalcColors.TextZinc300,
                    fontFamily = DmSansFontFamily,
                    fontSize = if (isWide) 11.sp else 10.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 11.sp,
                    maxLines = 1
                )
            }
            Text(
                text = resultText ?: stringResource(R.string.result_empty),
                color = if (resultText != null) CalcColors.AmberGold else CalcColors.TextZinc600,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isWide) 30.sp else 21.sp,
                lineHeight = if (isWide) 32.sp else 23.sp,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("overlay_result_value")
            )
            Text(
                text = summaryText ?: stringResource(R.string.result_empty_hint),
                color = CalcColors.TextZinc400,
                fontFamily = DmSansFontFamily,
                fontSize = if (isWide) 11.sp else 9.sp,
                lineHeight = if (isWide) 13.sp else 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right: Copiar + Limpiar + Historial > strictly inline on ONE row
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isWide) 8.dp else 4.dp)
        ) {
            val btnHeight = if (isWide) 36.dp else 32.dp
            val btnFontSize = if (isWide) 12.sp else 10.sp
            val btnIconSize = if (isWide) 15.dp else 13.dp
            val btnPadH = if (isWide) 12.dp else 7.dp

            // Copiar
            Surface(
                onClick = onCopy,
                enabled = resultText != null,
                shape = RoundedCornerShape(8.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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

            // Limpiar
            Surface(
                onClick = onClear,
                shape = RoundedCornerShape(8.dp),
                color = CalcColors.ClearButtonBg,
                border = BorderStroke(1.dp, CalcColors.BorderClear),
                modifier = Modifier
                    .height(btnHeight)
                    .testTag("overlay_clear_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = btnPadH),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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

            // Historial >
            Row(
                modifier = Modifier
                    .height(btnHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .testTag("overlay_history_toggle_button")
                    .clickable(onClick = onToggleHistory)
                    .padding(horizontal = if (isWide) 6.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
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
