package com.example.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.OverlayMode
import com.example.model.UnitKey
import com.example.ui.CalculatorUiState
import com.example.ui.components.CalcNumberField
import com.example.ui.components.CalculateButton
import com.example.ui.components.CrossedSwordsIcon
import com.example.ui.components.HistoryDrawer
import com.example.ui.components.ResultActionRow
import com.example.ui.components.ValidationErrorBanner
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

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
    windowWidthDp: Dp,
    maxHeightDp: Dp,
    onHeaderDragBy: (dx: Float, dy: Float) -> Unit,
    onHeaderDragEnd: () -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onToggleExpand: () -> Unit,
    onCopyResult: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var copied by remember { mutableStateOf(false) }
    var activeUnitPicker by remember { mutableStateOf(InlineUnitTarget.NONE) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    val useHorizontalRow = windowWidthDp >= 640.dp
    val windowShape = RoundedCornerShape(16.dp)

    val triggerCalculate = {
        focusManager.clearFocus()
        activeUnitPicker = InlineUnitTarget.NONE
        OverlayStateStore.calculate()
    }

    Box(
        modifier = Modifier
            .width(windowWidthDp)
            .heightIn(max = maxHeightDp)
            .alpha(state.opacity)
            .shadow(
                elevation = 20.dp,
                shape = windowShape,
                ambientColor = CalcColors.OrangeFocus,
                spotColor = Color.Black
            )
            .clip(windowShape)
            .background(CalcColors.OverlayBg)
            .border(1.dp, CalcColors.BorderAmberWindow, windowShape)
            .testTag("system_floating_window")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Draggable header with top warm amber hairline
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
                            onDragEnd = { onHeaderDragEnd() },
                            onDragCancel = { onHeaderDragEnd() }
                        ) { change, dragAmount ->
                            change.consume()
                            onHeaderDragBy(dragAmount.x, dragAmount.y)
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
                            IconButton(onClick = onMinimize) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.calc_cd_minimize),
                                    tint = CalcColors.TextZinc400,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(onClick = onClose) {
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

                            IconButton(onClick = onToggleExpand) {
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

            // Inputs section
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
                            onValueChange = OverlayStateStore::updateTropas,
                            placeholder = stringResource(R.string.placeholder_tropas),
                            testTag = "overlay_input_tropas",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            unitValue = state.inputs.tropasUnit,
                            onUnitChange = OverlayStateStore::updateTropasUnit,
                            unitContentDescription = stringResource(R.string.calc_cd_tropas_unit),
                            unitTestTag = "overlay_unit_tropas",
                            onUnitPickerClick = {
                                activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.TROPAS) {
                                    InlineUnitTarget.NONE
                                } else {
                                    InlineUnitTarget.TROPAS
                                }
                            },
                            modifier = Modifier.weight(1.18f)
                        )
                        CalcNumberField(
                            label = stringResource(R.string.field_delantero),
                            icon = CrossedSwordsIcon,
                            value = state.inputs.delantero,
                            onValueChange = OverlayStateStore::updateDelantero,
                            placeholder = stringResource(R.string.placeholder_delantero),
                            testTag = "overlay_input_delantero",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            suffixText = "%",
                            modifier = Modifier.weight(0.96f)
                        )
                        CalcNumberField(
                            label = stringResource(R.string.field_defensa),
                            icon = Icons.Rounded.Shield,
                            value = state.inputs.defensa,
                            onValueChange = OverlayStateStore::updateDefensa,
                            placeholder = stringResource(R.string.placeholder_defensa),
                            testTag = "overlay_input_defensa",
                            imeAction = ImeAction.Next,
                            onImeAction = triggerCalculate,
                            suffixText = "%",
                            modifier = Modifier.weight(0.96f)
                        )
                        CalcNumberField(
                            label = stringResource(R.string.field_extra),
                            icon = Icons.Rounded.AutoAwesome,
                            value = state.inputs.extra,
                            onValueChange = OverlayStateStore::updateExtra,
                            placeholder = stringResource(R.string.placeholder_extra),
                            testTag = "overlay_input_extra",
                            imeAction = ImeAction.Done,
                            onImeAction = triggerCalculate,
                            unitValue = state.inputs.extraUnit,
                            onUnitChange = OverlayStateStore::updateExtraUnit,
                            unitContentDescription = stringResource(R.string.calc_cd_extra_unit),
                            unitTestTag = "overlay_unit_extra",
                            onUnitPickerClick = {
                                activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.EXTRA) {
                                    InlineUnitTarget.NONE
                                } else {
                                    InlineUnitTarget.EXTRA
                                }
                            },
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
                                onValueChange = OverlayStateStore::updateTropas,
                                placeholder = stringResource(R.string.placeholder_tropas),
                                testTag = "overlay_input_tropas",
                                imeAction = ImeAction.Next,
                                onImeAction = triggerCalculate,
                                unitValue = state.inputs.tropasUnit,
                                onUnitChange = OverlayStateStore::updateTropasUnit,
                                unitContentDescription = stringResource(R.string.calc_cd_tropas_unit),
                                unitTestTag = "overlay_unit_tropas",
                                onUnitPickerClick = {
                                    activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.TROPAS) {
                                        InlineUnitTarget.NONE
                                    } else {
                                        InlineUnitTarget.TROPAS
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CalcNumberField(
                                label = stringResource(R.string.field_delantero),
                                icon = CrossedSwordsIcon,
                                value = state.inputs.delantero,
                                onValueChange = OverlayStateStore::updateDelantero,
                                placeholder = stringResource(R.string.placeholder_delantero),
                                testTag = "overlay_input_delantero",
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
                                onValueChange = OverlayStateStore::updateDefensa,
                                placeholder = stringResource(R.string.placeholder_defensa),
                                testTag = "overlay_input_defensa",
                                imeAction = ImeAction.Next,
                                onImeAction = triggerCalculate,
                                suffixText = "%",
                                modifier = Modifier.weight(1f)
                            )
                            CalcNumberField(
                                label = stringResource(R.string.field_extra),
                                icon = Icons.Rounded.AutoAwesome,
                                value = state.inputs.extra,
                                onValueChange = OverlayStateStore::updateExtra,
                                placeholder = stringResource(R.string.placeholder_extra),
                                testTag = "overlay_input_extra",
                                imeAction = ImeAction.Done,
                                onImeAction = triggerCalculate,
                                unitValue = state.inputs.extraUnit,
                                onUnitChange = OverlayStateStore::updateExtraUnit,
                                unitContentDescription = stringResource(R.string.calc_cd_extra_unit),
                                unitTestTag = "overlay_unit_extra",
                                onUnitPickerClick = {
                                    activeUnitPicker = if (activeUnitPicker == InlineUnitTarget.EXTRA) {
                                        InlineUnitTarget.NONE
                                    } else {
                                        InlineUnitTarget.EXTRA
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        CalculateButton(
                            onClick = triggerCalculate,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Inline unit selector bar — avoids separate child Popup windows inside SYSTEM_ALERT_WINDOW
                AnimatedVisibility(
                    visible = activeUnitPicker != InlineUnitTarget.NONE,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val isTropas = activeUnitPicker == InlineUnitTarget.TROPAS
                    val selectedUnit = if (isTropas) state.inputs.tropasUnit else state.inputs.extraUnit
                    val pickerLabel = stringResource(
                        if (isTropas) R.string.calc_cd_tropas_unit else R.string.calc_cd_extra_unit
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(CalcColors.HistoryBg)
                            .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = pickerLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = CalcColors.TextZinc300
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UnitKey.entries.forEach { unit ->
                                val selected = unit == selectedUnit
                                Surface(
                                    onClick = {
                                        if (isTropas) {
                                            OverlayStateStore.updateTropasUnit(unit)
                                        } else {
                                            OverlayStateStore.updateExtraUnit(unit)
                                        }
                                        activeUnitPicker = InlineUnitTarget.NONE
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) CalcColors.AmberPrimary else CalcColors.DropdownBottom,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) CalcColors.AmberGold else CalcColors.BorderAmberDropdown
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = unit.code,
                                            color = if (selected) CalcColors.TextDark else CalcColors.AmberMid,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                state.error?.let { ValidationErrorBanner(it) }
            }

            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

            ResultActionRow(
                resultText = state.resultText,
                summaryText = state.summaryText,
                copied = copied,
                historyOpen = state.historyOpen,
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
    }
}
