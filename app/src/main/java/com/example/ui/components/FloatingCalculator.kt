package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.OverlayMode
import com.example.model.OverlayPosition
import com.example.ui.CalculatorUiState
import com.example.ui.theme.CalcColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val BUBBLE_SIZE = 56.dp
private val EDGE_MARGIN = 10.dp

@Composable
fun FloatingCalculatorOverlay(
    state: CalculatorUiState,
    containerWidthPx: Int,
    containerHeightPx: Int,
    topSafePaddingPx: Int,
    bottomSafePaddingPx: Int,
    onModeChange: (OverlayMode) -> Unit,
    onTropasChange: (String) -> Unit,
    onTropasUnitChange: (com.example.model.UnitKey) -> Unit,
    onDelanteroChange: (String) -> Unit,
    onDefensaChange: (String) -> Unit,
    onExtraChange: (String) -> Unit,
    onExtraUnitChange: (com.example.model.UnitKey) -> Unit,
    onCalculate: () -> Unit,
    onClear: () -> Unit,
    onToggleHistory: () -> Unit,
    onLoadHistoryEntry: (com.example.model.CalculationEntry) -> Unit,
    onClearHistory: () -> Unit,
    onToggleExpand: () -> Unit,
    onBubblePosCommit: (OverlayPosition) -> Unit,
    onWindowPosCommit: (OverlayPosition) -> Unit
) {
    if (state.mode == OverlayMode.CLOSED || containerWidthPx <= 0 || containerHeightPx <= 0) {
        return
    }

    val density = LocalDensity.current
    val edgeMarginPx = with(density) { EDGE_MARGIN.toPx() }
    val bubbleSizePx = with(density) { BUBBLE_SIZE.toPx() }
    val headerTopOffsetPx = topSafePaddingPx + with(density) { 62.dp.toPx() }

    if (state.mode == OverlayMode.BUBBLE) {
        val defaultX = (containerWidthPx - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val defaultY = (containerHeightPx * 0.22f).coerceAtLeast(headerTopOffsetPx)

        var bubbleX by remember { mutableFloatStateOf(state.bubblePos?.x ?: defaultX) }
        var bubbleY by remember { mutableFloatStateOf(state.bubblePos?.y ?: defaultY) }

        LaunchedEffect(state.resetPositionNonce) {
            if (state.resetPositionNonce > 0) {
                bubbleX = defaultX
                bubbleY = defaultY
            }
        }

        LaunchedEffect(state.bubblePos) {
            state.bubblePos?.let {
                bubbleX = it.x
                bubbleY = it.y
            }
        }

        val maxBubbleX = (containerWidthPx - bubbleSizePx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val maxBubbleY = (containerHeightPx - bottomSafePaddingPx - bubbleSizePx - edgeMarginPx)
            .coerceAtLeast(topSafePaddingPx + edgeMarginPx)
        val clampedX = bubbleX.coerceIn(edgeMarginPx, maxBubbleX)
        val clampedY = bubbleY.coerceIn(topSafePaddingPx + edgeMarginPx, maxBubbleY)

        val currentOnCommit by rememberUpdatedState(onBubblePosCommit)
        val openBubbleCd = stringResource(R.string.calc_cd_open_bubble)

        Box(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                .size(BUBBLE_SIZE)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = CalcColors.AmberPrimary,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(CalcColors.BubbleBg)
                .border(2.dp, CalcColors.BorderAmberBubble, CircleShape)
                .testTag("floating_bubble_button")
                .semantics { contentDescription = openBubbleCd }
                .pointerInput(containerWidthPx, containerHeightPx, topSafePaddingPx, bottomSafePaddingPx) {
                    detectDragGestures(
                        onDragEnd = {
                            currentOnCommit(
                                OverlayPosition(
                                    x = bubbleX.coerceIn(edgeMarginPx, maxBubbleX),
                                    y = bubbleY.coerceIn(topSafePaddingPx + edgeMarginPx, maxBubbleY)
                                )
                            )
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        bubbleX = (bubbleX + dragAmount.x).coerceIn(edgeMarginPx, maxBubbleX)
                        bubbleY = (bubbleY + dragAmount.y).coerceIn(
                            topSafePaddingPx + edgeMarginPx,
                            maxBubbleY
                        )
                    }
                }
                .clickable { onModeChange(OverlayMode.OPEN) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = CalcColors.AmberGold,
                modifier = Modifier.size(26.dp)
            )
        }
        return
    }

    // OPEN floating calculator window
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    val maxWindowWidthPx = (containerWidthPx - edgeMarginPx * 2f).coerceAtLeast(240f)
    val preferredWidthPx = if (state.expandedWidth) {
        maxWindowWidthPx
    } else {
        minOf(with(density) { 960.dp.toPx() }, maxWindowWidthPx)
    }
    val targetWidthDp = with(density) { preferredWidthPx.toDp() }
    val useHorizontalRow = targetWidthDp >= 640.dp

    var windowHeightPx by remember { mutableIntStateOf(0) }
    val defaultWinX = ((containerWidthPx - preferredWidthPx) / 2f).coerceAtLeast(edgeMarginPx)
    val defaultWinY = headerTopOffsetPx

    var winX by remember { mutableFloatStateOf(state.windowPos?.x ?: defaultWinX) }
    var winY by remember { mutableFloatStateOf(state.windowPos?.y ?: defaultWinY) }

    LaunchedEffect(state.resetPositionNonce) {
        if (state.resetPositionNonce > 0) {
            winX = defaultWinX
            winY = defaultWinY
        }
    }

    LaunchedEffect(state.expandedWidth, containerWidthPx) {
        if (state.expandedWidth) {
            winX = edgeMarginPx
        }
    }

    val maxWinX = (containerWidthPx - preferredWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
    val maxWinY = (containerHeightPx - bottomSafePaddingPx - windowHeightPx - edgeMarginPx)
        .coerceAtLeast(topSafePaddingPx + edgeMarginPx)
    val clampedWinX = winX.coerceIn(edgeMarginPx, maxWinX)
    val clampedWinY = winY.coerceIn(topSafePaddingPx + edgeMarginPx, maxWinY)

    val maxHeightDp = with(density) {
        (containerHeightPx - topSafePaddingPx - bottomSafePaddingPx - edgeMarginPx * 2f)
            .coerceAtLeast(240f)
            .toDp()
    }

    val windowShape = RoundedCornerShape(16.dp)
    val currentOnWinCommit by rememberUpdatedState(onWindowPosCommit)

    val triggerCalculate = {
        focusManager.clearFocus()
        onCalculate()
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(clampedWinX.roundToInt(), clampedWinY.roundToInt()) }
            .width(targetWidthDp)
            .heightIn(max = maxHeightDp)
            .onSizeChanged { windowHeightPx = it.height }
            .alpha(state.opacity)
            .shadow(
                elevation = 24.dp,
                shape = windowShape,
                ambientColor = CalcColors.OrangeFocus,
                spotColor = Color.Black
            )
            .clip(windowShape)
            .background(CalcColors.OverlayBg)
            .border(1.dp, CalcColors.BorderAmberWindow, windowShape)
            .testTag("floating_calculator_window")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Top warm amber hairline glow + draggable header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x1FF59E0B),
                                Color.Transparent
                            )
                        )
                    )
                    .pointerInput(
                        containerWidthPx,
                        containerHeightPx,
                        preferredWidthPx,
                        windowHeightPx,
                        topSafePaddingPx,
                        bottomSafePaddingPx
                    ) {
                        detectDragGestures(
                            onDragEnd = {
                                currentOnWinCommit(
                                    OverlayPosition(
                                        x = winX.coerceIn(edgeMarginPx, maxWinX),
                                        y = winY.coerceIn(topSafePaddingPx + edgeMarginPx, maxWinY)
                                    )
                                )
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            winX = (winX + dragAmount.x).coerceIn(edgeMarginPx, maxWinX)
                            winY = (winY + dragAmount.y).coerceIn(
                                topSafePaddingPx + edgeMarginPx,
                                maxWinY
                            )
                        }
                    }
            ) {
                // Top-edge amber gradient hairline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    CalcColors.AmberGold.copy(alpha = 0.78f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                ) {
                    // Centered drag pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(end = 10.dp, bottom = 4.dp)
                            .width(44.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(CalcColors.DragHandle)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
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
                                        RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = CalcColors.AmberGold,
                                    modifier = Modifier.size(21.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.calc_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CalcColors.TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.calc_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CalcColors.TextZinc400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onModeChange(OverlayMode.BUBBLE) },
                                modifier = Modifier.testTag("minimize_bubble_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.calc_cd_minimize),
                                    tint = CalcColors.TextZinc400,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = { onModeChange(OverlayMode.CLOSED) },
                                modifier = Modifier.testTag("close_calculator_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xCC27272A))
                                        .border(1.dp, Color(0x993F3F46), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.calc_cd_close),
                                        tint = CalcColors.TextZinc200,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onToggleExpand,
                                modifier = Modifier.testTag("expand_width_button")
                            ) {
                                Icon(
                                    imageVector = if (state.expandedWidth) {
                                        Icons.Rounded.CloseFullscreen
                                    } else {
                                        Icons.Rounded.OpenInFull
                                    },
                                    contentDescription = stringResource(
                                        if (state.expandedWidth) {
                                            R.string.calc_cd_contract
                                        } else {
                                            R.string.calc_cd_expand
                                        }
                                    ),
                                    tint = CalcColors.TextZinc400,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

            // Row 1: 4 fields + golden-orange Calcular button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (useHorizontalRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CalcNumberField(
                            label = stringResource(R.string.field_tropas),
                            icon = Icons.Rounded.Groups,
                            value = state.inputs.tropas,
                            onValueChange = onTropasChange,
                            placeholder = stringResource(R.string.placeholder_tropas),
                            testTag = "input_tropas",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            unitValue = state.inputs.tropasUnit,
                            onUnitChange = onTropasUnitChange,
                            unitContentDescription = stringResource(R.string.calc_cd_tropas_unit),
                            unitTestTag = "unit_tropas",
                            modifier = Modifier.weight(1.18f)
                        )
                        CalcNumberField(
                            label = stringResource(R.string.field_delantero),
                            icon = CrossedSwordsIcon,
                            value = state.inputs.delantero,
                            onValueChange = onDelanteroChange,
                            placeholder = stringResource(R.string.placeholder_delantero),
                            testTag = "input_delantero",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            suffixText = "%",
                            modifier = Modifier.weight(0.96f)
                        )
                        CalcNumberField(
                            label = stringResource(R.string.field_defensa),
                            icon = Icons.Rounded.Shield,
                            value = state.inputs.defensa,
                            onValueChange = onDefensaChange,
                            placeholder = stringResource(R.string.placeholder_defensa),
                            testTag = "input_defensa",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            suffixText = "%",
                            modifier = Modifier.weight(0.96f)
                        )
                        CalcNumberField(
                            label = stringResource(R.string.field_extra),
                            icon = Icons.Rounded.AutoAwesome,
                            value = state.inputs.extra,
                            onValueChange = onExtraChange,
                            placeholder = stringResource(R.string.placeholder_extra),
                            testTag = "input_extra",
                            imeAction = ImeAction.Done,
                            onImeAction = triggerCalculate,
                            unitValue = state.inputs.extraUnit,
                            onUnitChange = onExtraUnitChange,
                            unitContentDescription = stringResource(R.string.calc_cd_extra_unit),
                            unitTestTag = "unit_extra",
                            modifier = Modifier.weight(1.15f)
                        )
                        CalculateButton(onClick = triggerCalculate)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CalcNumberField(
                                label = stringResource(R.string.field_tropas),
                                icon = Icons.Rounded.Groups,
                                value = state.inputs.tropas,
                                onValueChange = onTropasChange,
                                placeholder = stringResource(R.string.placeholder_tropas),
                                testTag = "input_tropas",
                                imeAction = ImeAction.Next,
                                onImeAction = triggerCalculate,
                                unitValue = state.inputs.tropasUnit,
                                onUnitChange = onTropasUnitChange,
                                unitContentDescription = stringResource(R.string.calc_cd_tropas_unit),
                                unitTestTag = "unit_tropas",
                                modifier = Modifier.weight(1f)
                            )
                            CalcNumberField(
                                label = stringResource(R.string.field_delantero),
                                icon = CrossedSwordsIcon,
                                value = state.inputs.delantero,
                                onValueChange = onDelanteroChange,
                                placeholder = stringResource(R.string.placeholder_delantero),
                                testTag = "input_delantero",
                                imeAction = ImeAction.Next,
                                onImeAction = triggerCalculate,
                                suffixText = "%",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CalcNumberField(
                                label = stringResource(R.string.field_defensa),
                                icon = Icons.Rounded.Shield,
                                value = state.inputs.defensa,
                                onValueChange = onDefensaChange,
                                placeholder = stringResource(R.string.placeholder_defensa),
                                testTag = "input_defensa",
                                imeAction = ImeAction.Next,
                                onImeAction = triggerCalculate,
                                suffixText = "%",
                                modifier = Modifier.weight(1f)
                            )
                            CalcNumberField(
                                label = stringResource(R.string.field_extra),
                                icon = Icons.Rounded.AutoAwesome,
                                value = state.inputs.extra,
                                onValueChange = onExtraChange,
                                placeholder = stringResource(R.string.placeholder_extra),
                                testTag = "input_extra",
                                imeAction = ImeAction.Done,
                                onImeAction = triggerCalculate,
                                unitValue = state.inputs.extraUnit,
                                onUnitChange = onExtraUnitChange,
                                unitContentDescription = stringResource(R.string.calc_cd_extra_unit),
                                unitTestTag = "unit_extra",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CalculateButton(
                            onClick = triggerCalculate,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                state.error?.let { ValidationErrorBanner(it) }
            }

            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

            // Row 2: Result left + action buttons right
            ResultActionRow(
                resultText = state.resultText,
                summaryText = state.summaryText,
                copied = copied,
                historyOpen = state.historyOpen,
                onCopy = {
                    state.resultText?.let { value ->
                        clipboard.setText(AnnotatedString(value))
                        copied = true
                    }
                },
                onClear = onClear,
                onToggleHistory = onToggleHistory
            )

            // Expandable history drawer
            HistoryDrawer(
                visible = state.historyOpen,
                history = state.history,
                onLoadEntry = onLoadHistoryEntry,
                onClearHistory = onClearHistory
            )
        }
    }
}
