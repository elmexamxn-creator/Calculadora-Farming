package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CalculationEntry
import com.example.model.UnitKey
import com.example.model.ValidationError
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
fun CalcNumberField(
    label: String,
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    unitValue: UnitKey? = null,
    onUnitChange: ((UnitKey) -> Unit)? = null,
    unitContentDescription: String = "",
    unitTestTag: String = "",
    onUnitPickerClick: (() -> Unit)? = null,
    suffixText: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (focused) CalcColors.OrangeFocus else CalcColors.BorderInput

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CalcColors.AmberPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = CalcColors.TextZinc200,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .then(
                    if (focused) {
                        Modifier.shadow(
                            elevation = 8.dp,
                            shape = shape,
                            ambientColor = CalcColors.OrangeFocus,
                            spotColor = CalcColors.OrangeFocus
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(shape)
                .background(CalcColors.InputBg)
                .border(1.dp, borderColor, shape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = CalcColors.TextZinc600,
                        fontFamily = DmSansFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = CalcColors.TextWhite,
                        fontFamily = DmSansFontFamily,
                        fontSize = 19.sp,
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

            if (unitValue != null && onUnitChange != null) {
                UnitDropdown(
                    value = unitValue,
                    onChange = onUnitChange,
                    contentDescriptionText = unitContentDescription,
                    testTag = unitTestTag,
                    onExternalPickerClick = onUnitPickerClick
                )
            } else if (suffixText != null) {
                Text(
                    text = suffixText,
                    color = CalcColors.TextZinc400,
                    fontFamily = DmSansFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = 14.dp)
                )
            }
        }
    }
}

@Composable
fun CalculateButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = CalcColors.AmberPrimary,
                spotColor = CalcColors.AmberPrimary
            )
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
            .testTag("calculate_button")
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Calculate,
                contentDescription = null,
                tint = CalcColors.TextDark,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = stringResource(R.string.action_calculate),
                color = CalcColors.TextDark,
                fontFamily = DmSansFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ValidationErrorBanner(error: ValidationError) {
    val message = when (error) {
        ValidationError.TropasRange -> stringResource(R.string.error_tropas_range)
        ValidationError.DelanteroInvalid -> stringResource(R.string.error_delantero_invalid)
        ValidationError.DefensaInvalid -> stringResource(R.string.error_defensa_invalid)
        ValidationError.ExtraRange -> stringResource(R.string.error_extra_range)
        ValidationError.ExtraFraction -> stringResource(R.string.error_extra_fraction)
        ValidationError.DefensaFactor -> stringResource(R.string.error_defensa_factor)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(CalcColors.ErrorBg)
            .border(1.dp, CalcColors.ErrorBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("error_banner")
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = CalcColors.ErrorText
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultActionRow(
    resultText: String?,
    summaryText: String?,
    copied: Boolean,
    historyOpen: Boolean,
    onCopy: () -> Unit,
    onClear: () -> Unit,
    onToggleHistory: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (historyOpen) 90f else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "history_chevron_rotation"
    )

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(end = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = CalcColors.AmberMid,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.result_label),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = CalcColors.TextZinc300
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = resultText ?: stringResource(R.string.result_empty),
                color = if (resultText != null) CalcColors.AmberGold else CalcColors.TextZinc600,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                lineHeight = 38.sp,
                letterSpacing = (-0.8).sp,
                modifier = Modifier.testTag("result_value_text")
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = summaryText ?: stringResource(R.string.result_empty_hint),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = CalcColors.TextZinc400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCopy,
                enabled = resultText != null,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CalcColors.CopyButtonBg,
                    contentColor = CalcColors.TextWhite,
                    disabledContainerColor = CalcColors.CopyButtonBg.copy(alpha = 0.45f),
                    disabledContentColor = CalcColors.TextWhite.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, CalcColors.BorderCopy),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("copy_button")
            ) {
                Icon(
                    imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = if (copied) CalcColors.AmberGold else CalcColors.TextWhite,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(if (copied) R.string.action_copied else R.string.action_copy),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }

            Surface(
                onClick = onClear,
                shape = RoundedCornerShape(12.dp),
                color = CalcColors.ClearButtonBg,
                border = BorderStroke(1.dp, CalcColors.BorderClear),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clear_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        tint = CalcColors.ClearIcon,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_clear),
                        style = MaterialTheme.typography.labelMedium,
                        color = CalcColors.ClearText,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .testTag("history_toggle_button")
                    .clickable(onClick = onToggleHistory)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = CalcColors.AmberTextSoft,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.action_history),
                    style = MaterialTheme.typography.labelMedium,
                    color = CalcColors.AmberTextSoft,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = CalcColors.AmberTextSoft,
                    modifier = Modifier
                        .size(17.dp)
                        .rotate(chevronRotation)
                )
            }
        }
    }
}

@Composable
fun HistoryDrawer(
    visible: Boolean,
    history: List<CalculationEntry>,
    onLoadEntry: (CalculationEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
    ) {
        val shape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                .clip(shape)
                .background(CalcColors.HistoryBg)
                .border(1.dp, CalcColors.BorderZinc, shape)
                .testTag("history_drawer")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.history_recent_count, history.size),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = CalcColors.TextZinc300
                )
                if (history.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .testTag("clear_history_button")
                            .clickable(onClick = onClearHistory)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = CalcColors.TextZinc400,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.history_clear),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = CalcColors.TextZinc400
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(36.dp))
                }
            }

            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

            if (history.isEmpty()) {
                Text(
                    text = stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = CalcColors.TextZinc500,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    history.forEachIndexed { index, entry ->
                        val extraPart = if (entry.extraDisplay != "0") " · +${entry.extraDisplay}" else ""
                        val summary = "${entry.tropasDisplay} tropas · ${entry.delantero} Del. · ${entry.defensa} Def.$extraPart"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("history_entry_$index")
                                .clickable { onLoadEntry(entry) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = CalcColors.TextZinc300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            )
                            Text(
                                text = entry.resultText,
                                color = CalcColors.AmberGold,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        if (index < history.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xB327272A),
                                thickness = 1.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
