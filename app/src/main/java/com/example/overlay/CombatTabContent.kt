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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CombatUiState
import com.example.model.FightWinner
import com.example.model.UnitKey
import com.example.ui.components.CrossedSwordsIcon
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

enum class CombatFieldId {
    NONE,
    ATK_TROOPS,
    ATK_SURV,
    ATK_PCT,
    ATK_GOLD,
    DEF_TROOPS,
    DEF_SURV,
    DEF_PCT,
    DEF_GOLD
}

private enum class CombatUnitTarget {
    NONE,
    ATTACKER,
    DEFENDER
}

// Palette tuned directly to the Combate reference card design
private object CombatPalette {
    val AtkBorder = Color(0xFFEF4444)
    val AtkHeaderTop = Color(0xFFB91C1C)
    val AtkHeaderBottom = Color(0xFF7F1D1D)
    val AtkBodyTop = Color(0xFF2D0A0E)
    val AtkBodyBottom = Color(0xFF140406)
    val AtkInputBg = Color(0xFF470D13)
    val AtkInputBorder = Color(0xFFB91C1C)
    val AtkInputFocus = Color(0xFFFCA5A5)

    val DefBorder = Color(0xFF3B82F6)
    val DefHeaderTop = Color(0xFF2563EB)
    val DefHeaderBottom = Color(0xFF1E3A8A)
    val DefBodyTop = Color(0xFF0D2047)
    val DefBodyBottom = Color(0xFF060E20)
    val DefInputBg = Color(0xFF112654)
    val DefInputBorder = Color(0xFF2563EB)
    val DefInputFocus = Color(0xFF93C5FD)

    val PanelBg = Color(0xFF090D16)
    val PanelBorder = Color(0xFF25324C)
    val TableDivider = Color(0xFF1E293B)

    val LossAtkText = Color(0xFFF87171)
    val LossDefText = Color(0xFFA78BFA)
    val PermAtkText = Color(0xFFEF4444)
    val PermDefText = Color(0xFFFB7185)
    val GoldAtkText = Color(0xFFFBBF24)
    val GoldDefText = Color(0xFF34D399)

    val BadgeBlue = Color(0xFF2563EB)
    val BadgeRose = Color(0xFFDB2777)
    val BadgeRed = Color(0xFFDC2626)
    val BadgeAmber = Color(0xFFD97706)
    val BadgePurple = Color(0xFF7C3AED)
    val BadgeSky = Color(0xFF0284C7)
    val BadgeGreen = Color(0xFF16A34A)
}

private val HexagonShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w, h * 0.25f)
    lineTo(w, h * 0.75f)
    lineTo(w * 0.5f, h)
    lineTo(0f, h * 0.75f)
    lineTo(0f, h * 0.25f)
    close()
}

data class CombatFocusRequesters(
    val atkTroops: FocusRequester = FocusRequester(),
    val atkSurv: FocusRequester = FocusRequester(),
    val atkPct: FocusRequester = FocusRequester(),
    val atkGold: FocusRequester = FocusRequester(),
    val defTroops: FocusRequester = FocusRequester(),
    val defSurv: FocusRequester = FocusRequester(),
    val defPct: FocusRequester = FocusRequester(),
    val defGold: FocusRequester = FocusRequester()
) {
    fun get(id: CombatFieldId): FocusRequester? = when (id) {
        CombatFieldId.ATK_TROOPS -> atkTroops
        CombatFieldId.ATK_SURV -> atkSurv
        CombatFieldId.ATK_PCT -> atkPct
        CombatFieldId.ATK_GOLD -> atkGold
        CombatFieldId.DEF_TROOPS -> defTroops
        CombatFieldId.DEF_SURV -> defSurv
        CombatFieldId.DEF_PCT -> defPct
        CombatFieldId.DEF_GOLD -> defGold
        CombatFieldId.NONE -> null
    }
}

@Composable
fun CombatTabContent(
    state: CombatUiState,
    focusRequesters: CombatFocusRequesters,
    canSend: Boolean,
    sendPickerOpen: Boolean,
    onRequestFieldFocus: (CombatFieldId) -> Unit,
    onReleaseFocus: () -> Unit,
    onCopyResult: (String) -> Unit,
    onToggleSend: () -> Unit,
    onClear: () -> Unit
) {
    var copied by remember { mutableStateOf(false) }
    var activeUnitPicker by remember { mutableStateOf(CombatUnitTarget.NONE) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600)
            copied = false
        }
    }

    val inputs = state.inputs
    val output = state.output
    val horizontalPadding = 6.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp, bottom = 5.dp)
            .testTag("combat_tab_content"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Side-by-side ATACANTE (crimson) & DEFENSOR (royal blue) cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CombatSideCard(
                title = stringResource(R.string.combat_attacker),
                headerIcon = CrossedSwordsIcon,
                borderColor = CombatPalette.AtkBorder,
                headerTop = CombatPalette.AtkHeaderTop,
                headerBottom = CombatPalette.AtkHeaderBottom,
                bodyTop = CombatPalette.AtkBodyTop,
                bodyBottom = CombatPalette.AtkBodyBottom,
                modifier = Modifier.weight(1f)
            ) {
                CombatFieldRow(
                    label = stringResource(R.string.combat_troops),
                    icon = Icons.Rounded.Groups,
                    badgeColor = CombatPalette.BadgeBlue,
                    value = inputs.attackerTroops,
                    onValueChange = OverlayStateStore::updateCombatAttackerTroops,
                    bgColor = CombatPalette.AtkInputBg,
                    borderColor = CombatPalette.AtkInputBorder,
                    focusColor = CombatPalette.AtkInputFocus,
                    focusRequester = focusRequesters.atkTroops,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.ATK_TROOPS)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_atk_troops",
                    unitValue = inputs.attackerUnit,
                    unitCd = stringResource(R.string.combat_cd_atk_unit),
                    onUnitClick = {
                        onReleaseFocus()
                        activeUnitPicker = if (activeUnitPicker == CombatUnitTarget.ATTACKER) {
                            CombatUnitTarget.NONE
                        } else {
                            CombatUnitTarget.ATTACKER
                        }
                    }
                )
                CombatFieldRow(
                    label = stringResource(R.string.combat_temerario),
                    icon = Icons.Rounded.FlashOn,
                    badgeColor = CombatPalette.BadgeRose,
                    value = inputs.attackerSurvivability,
                    onValueChange = OverlayStateStore::updateCombatAttackerSurvivability,
                    bgColor = CombatPalette.AtkInputBg,
                    borderColor = CombatPalette.AtkInputBorder,
                    focusColor = CombatPalette.AtkInputFocus,
                    focusRequester = focusRequesters.atkSurv,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.ATK_SURV)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_atk_surv"
                )
                CombatFieldRow(
                    label = stringResource(R.string.combat_delantero),
                    icon = CrossedSwordsIcon,
                    badgeColor = CombatPalette.BadgeRed,
                    value = inputs.attackerPercentage,
                    onValueChange = OverlayStateStore::updateCombatAttackerPercentage,
                    bgColor = CombatPalette.AtkInputBg,
                    borderColor = CombatPalette.AtkInputBorder,
                    focusColor = CombatPalette.AtkInputFocus,
                    focusRequester = focusRequesters.atkPct,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.ATK_PCT)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_atk_pct"
                )
                CombatFieldRow(
                    label = stringResource(R.string.combat_carronero),
                    icon = Icons.Rounded.MonetizationOn,
                    badgeColor = CombatPalette.BadgeAmber,
                    value = inputs.attackerGoldPercent,
                    onValueChange = OverlayStateStore::updateCombatAttackerGoldPercent,
                    bgColor = CombatPalette.AtkInputBg,
                    borderColor = CombatPalette.AtkInputBorder,
                    focusColor = CombatPalette.AtkInputFocus,
                    focusRequester = focusRequesters.atkGold,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.ATK_GOLD)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_atk_gold"
                )
            }

            CombatSideCard(
                title = stringResource(R.string.combat_defender),
                headerIcon = Icons.Rounded.Shield,
                borderColor = CombatPalette.DefBorder,
                headerTop = CombatPalette.DefHeaderTop,
                headerBottom = CombatPalette.DefHeaderBottom,
                bodyTop = CombatPalette.DefBodyTop,
                bodyBottom = CombatPalette.DefBodyBottom,
                modifier = Modifier.weight(1f)
            ) {
                CombatFieldRow(
                    label = stringResource(R.string.combat_troops),
                    icon = Icons.Rounded.Groups,
                    badgeColor = CombatPalette.BadgeSky,
                    value = inputs.defenderTroops,
                    onValueChange = OverlayStateStore::updateCombatDefenderTroops,
                    bgColor = CombatPalette.DefInputBg,
                    borderColor = CombatPalette.DefInputBorder,
                    focusColor = CombatPalette.DefInputFocus,
                    focusRequester = focusRequesters.defTroops,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.DEF_TROOPS)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_def_troops",
                    unitValue = inputs.defenderUnit,
                    unitCd = stringResource(R.string.combat_cd_def_unit),
                    onUnitClick = {
                        onReleaseFocus()
                        activeUnitPicker = if (activeUnitPicker == CombatUnitTarget.DEFENDER) {
                            CombatUnitTarget.NONE
                        } else {
                            CombatUnitTarget.DEFENDER
                        }
                    }
                )
                CombatFieldRow(
                    label = stringResource(R.string.combat_valiente),
                    icon = Icons.Rounded.AutoAwesome,
                    badgeColor = CombatPalette.BadgePurple,
                    value = inputs.defenderSurvivability,
                    onValueChange = OverlayStateStore::updateCombatDefenderSurvivability,
                    bgColor = CombatPalette.DefInputBg,
                    borderColor = CombatPalette.DefInputBorder,
                    focusColor = CombatPalette.DefInputFocus,
                    focusRequester = focusRequesters.defSurv,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.DEF_SURV)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_def_surv"
                )
                CombatFieldRow(
                    label = stringResource(R.string.combat_guardian),
                    icon = Icons.Rounded.Shield,
                    badgeColor = CombatPalette.BadgeSky,
                    value = inputs.defenderPercentage,
                    onValueChange = OverlayStateStore::updateCombatDefenderPercentage,
                    bgColor = CombatPalette.DefInputBg,
                    borderColor = CombatPalette.DefInputBorder,
                    focusColor = CombatPalette.DefInputFocus,
                    focusRequester = focusRequesters.defPct,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.DEF_PCT)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_def_pct"
                )
                CombatFieldRow(
                    label = stringResource(R.string.combat_salvador),
                    icon = Icons.Rounded.MonetizationOn,
                    badgeColor = CombatPalette.BadgeGreen,
                    value = inputs.defenderGoldPercent,
                    onValueChange = OverlayStateStore::updateCombatDefenderGoldPercent,
                    bgColor = CombatPalette.DefInputBg,
                    borderColor = CombatPalette.DefInputBorder,
                    focusColor = CombatPalette.DefInputFocus,
                    focusRequester = focusRequesters.defGold,
                    onRequestFocus = {
                        activeUnitPicker = CombatUnitTarget.NONE
                        onRequestFieldFocus(CombatFieldId.DEF_GOLD)
                    },
                    onDone = onReleaseFocus,
                    testTag = "combat_def_gold"
                )
            }
        }

        // Inline unit picker row (no Popup window inside SYSTEM_ALERT_WINDOW)
        AnimatedVisibility(
            visible = activeUnitPicker != CombatUnitTarget.NONE,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val isAttacker = activeUnitPicker == CombatUnitTarget.ATTACKER
            val selectedUnit = if (isAttacker) inputs.attackerUnit else inputs.defenderUnit
            val accent = if (isAttacker) CombatPalette.AtkBorder else CombatPalette.DefBorder
            val pickerLabel = stringResource(
                if (isAttacker) R.string.combat_cd_atk_unit else R.string.combat_cd_def_unit
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .clip(RoundedCornerShape(6.dp))
                    .background(CombatPalette.PanelBg)
                    .border(1.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = pickerLabel,
                    color = CalcColors.TextZinc300,
                    fontFamily = DmSansFontFamily,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(end = 2.dp)
                )
                UnitKey.entries.forEach { unit ->
                    val selected = unit == selectedUnit
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) accent else Color(0xFF151E30))
                            .border(
                                1.dp,
                                if (selected) Color.White.copy(alpha = 0.6f) else CombatPalette.PanelBorder,
                                RoundedCornerShape(4.dp)
                            )
                            .testTag("combat_unit_${unit.code}")
                            .clickable {
                                if (isAttacker) {
                                    OverlayStateStore.updateCombatAttackerUnit(unit)
                                } else {
                                    OverlayStateStore.updateCombatDefenderUnit(unit)
                                }
                                activeUnitPicker = CombatUnitTarget.NONE
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = unit.code,
                            color = if (selected) Color.White else CalcColors.TextZinc200,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom control bar + Gana card + Pérdidas/Permanentes/Oro table
        // Right padding = 18.dp keeps the bottom-right ↘ resize handle clear of table digits.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizontalPadding, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Left stack: Nivel ciudad stepper + Copiar / Enviar / Limpiar
            Column(
                modifier = Modifier.weight(1.18f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(25.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CombatPalette.PanelBg)
                        .border(1.dp, CombatPalette.PanelBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Color(0x33F59E0B))
                                .border(1.dp, CalcColors.AmberPrimary.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = CalcColors.AmberGold,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.combat_city_level),
                            color = CalcColors.TextZinc200,
                            fontFamily = DmSansFontFamily,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CityStepButton(
                            icon = Icons.Rounded.Remove,
                            enabled = inputs.targetCityLevel > 0,
                            contentDescription = stringResource(R.string.combat_cd_city_minus),
                            testTag = "combat_city_minus",
                            onClick = {
                                onReleaseFocus()
                                OverlayStateStore.stepCombatCityLevel(-1)
                            }
                        )
                        Text(
                            text = inputs.targetCityLevel.toString(),
                            color = CalcColors.TextWhite,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .width(18.dp)
                                .testTag("combat_city_level_value")
                        )
                        CityStepButton(
                            icon = Icons.Rounded.Add,
                            enabled = true,
                            contentDescription = stringResource(R.string.combat_cd_city_plus),
                            testTag = "combat_city_plus",
                            onClick = {
                                onReleaseFocus()
                                OverlayStateStore.stepCombatCityLevel(1)
                            }
                        )
                    }
                }

                // Action buttons row: Copiar / Enviar / Limpiar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CombatActionPill(
                        label = stringResource(if (copied) R.string.action_copied else R.string.action_copy),
                        icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        bgColor = CalcColors.CopyButtonBg,
                        borderColor = CalcColors.BorderCopy,
                        iconTint = if (copied) CalcColors.AmberGold else CalcColors.TextZinc200,
                        textColor = CalcColors.TextWhite,
                        enabled = output.valid,
                        testTag = "combat_copy_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onReleaseFocus()
                            onCopyResult(state.toClipboardText())
                            copied = true
                        }
                    )
                    CombatActionPill(
                        label = stringResource(R.string.action_send),
                        icon = Icons.Rounded.Send,
                        bgColor = when {
                            sendPickerOpen -> CalcColors.AmberLight
                            canSend -> CalcColors.AmberPrimary
                            else -> Color(0xFF31220B)
                        },
                        borderColor = if (canSend) CalcColors.AmberLight else CalcColors.BorderZinc,
                        iconTint = if (canSend) CalcColors.TextDark else CalcColors.TextZinc500,
                        textColor = if (canSend) CalcColors.TextDark else CalcColors.TextZinc500,
                        enabled = canSend,
                        testTag = "combat_send_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onReleaseFocus()
                            activeUnitPicker = CombatUnitTarget.NONE
                            onToggleSend()
                        }
                    )
                    CombatActionPill(
                        label = stringResource(R.string.action_clear),
                        icon = Icons.Rounded.CleaningServices,
                        bgColor = CalcColors.ClearButtonBg,
                        borderColor = CalcColors.BorderClear,
                        iconTint = CalcColors.ClearIcon,
                        textColor = CalcColors.ClearText,
                        enabled = true,
                        testTag = "combat_clear_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onReleaseFocus()
                            activeUnitPicker = CombatUnitTarget.NONE
                            onClear()
                        }
                    )
                }
            }

            // Middle: Gana ATACANTE / DEFENSOR banner with trophy
            val isAtkWin = output.winner == FightWinner.ATTACKER
            val winBorder = if (isAtkWin) CombatPalette.AtkBorder else CombatPalette.DefBorder
            val winBgStart = if (isAtkWin) Color(0xFF3A0E12) else Color(0xFF0E2554)
            val winBgEnd = if (isAtkWin) Color(0xFF1A0608) else Color(0xFF071128)
            val winIcon = if (isAtkWin) CrossedSwordsIcon else Icons.Rounded.Shield
            val winText = stringResource(
                if (isAtkWin) R.string.combat_attacker else R.string.combat_defender
            )

            Row(
                modifier = Modifier
                    .weight(0.92f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Brush.horizontalGradient(listOf(winBgStart, winBgEnd)))
                    .border(1.3.dp, winBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 4.dp)
                    .testTag("combat_winner_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(winBorder.copy(alpha = 0.25f))
                        .border(1.dp, winBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = winIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.combat_winner_label),
                        color = CalcColors.TextZinc200,
                        fontFamily = DmSansFontFamily,
                        fontSize = 7.5.sp,
                        lineHeight = 8.sp,
                        maxLines = 1
                    )
                    Text(
                        text = winText,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        lineHeight = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.testTag("combat_winner_text")
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = CalcColors.AmberGold,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Right: Pérdidas / Permanentes / Oro table
            Column(
                modifier = Modifier
                    .weight(1.20f)
                    .clip(RoundedCornerShape(7.dp))
                    .background(CombatPalette.PanelBg)
                    .border(1.dp, CombatPalette.PanelBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(1.5.dp)
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1.18f))
                    Text(
                        text = stringResource(R.string.combat_attacker),
                        color = CombatPalette.LossAtkText,
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 5.2.sp,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(0.86f)
                    )
                    Text(
                        text = stringResource(R.string.combat_defender),
                        color = Color(0xFF60A5FA),
                        fontFamily = DmSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 5.2.sp,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(0.86f)
                    )
                }
                CombatResultTableRow(
                    icon = CrossedSwordsIcon,
                    iconTint = CalcColors.TextZinc200,
                    label = stringResource(R.string.combat_losses),
                    atkValue = output.attackerTroopLostText,
                    defValue = output.defenderTroopLostText,
                    atkColor = CombatPalette.LossAtkText,
                    defColor = CombatPalette.LossDefText,
                    tagPrefix = "combat_loss"
                )
                HorizontalDivider(color = CombatPalette.TableDivider, thickness = 0.5.dp)
                CombatResultTableRow(
                    icon = Icons.Rounded.Dangerous,
                    iconTint = CalcColors.TextZinc300,
                    label = stringResource(R.string.combat_permanent),
                    atkValue = output.attackerPermanentLostText,
                    defValue = output.defenderPermanentLostText,
                    atkColor = CombatPalette.PermAtkText,
                    defColor = CombatPalette.PermDefText,
                    tagPrefix = "combat_perm"
                )
                HorizontalDivider(color = CombatPalette.TableDivider, thickness = 0.5.dp)
                CombatResultTableRow(
                    icon = Icons.Rounded.MonetizationOn,
                    iconTint = CalcColors.AmberGold,
                    label = stringResource(R.string.combat_gold),
                    atkValue = output.attackerGoldGainText,
                    defValue = output.defenderGoldGainText,
                    atkColor = CombatPalette.GoldAtkText,
                    defColor = CombatPalette.GoldDefText,
                    tagPrefix = "combat_gold"
                )
            }
        }
    }
}

@Composable
private fun CombatSideCard(
    title: String,
    headerIcon: ImageVector,
    borderColor: Color,
    headerTop: Color,
    headerBottom: Color,
    bodyTop: Color,
    bodyBottom: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bodyTop, bodyBottom)))
            .border(1.2.dp, borderColor, shape)
    ) {
        // Colored title banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(21.dp)
                .background(Brush.verticalGradient(listOf(headerTop, headerBottom)))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = headerIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
            Box(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun CombatFieldRow(
    label: String,
    icon: ImageVector,
    badgeColor: Color,
    value: String,
    onValueChange: (String) -> Unit,
    bgColor: Color,
    borderColor: Color,
    focusColor: Color,
    focusRequester: FocusRequester,
    onRequestFocus: () -> Unit,
    onDone: () -> Unit,
    testTag: String,
    unitValue: UnitKey? = null,
    unitCd: String = "",
    onUnitClick: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val currentOnRequestFocus by rememberUpdatedState(onRequestFocus)
    val inputShape = RoundedCornerShape(6.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(HexagonShape)
                    .background(badgeColor.copy(alpha = 0.42f))
                    .border(1.dp, badgeColor.copy(alpha = 0.95f), HexagonShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.5.dp)
                )
            }
            Text(
                text = label,
                color = CalcColors.TextWhite,
                fontFamily = DmSansFontFamily,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .width(74.dp)
                .height(21.dp)
                .clip(inputShape)
                .background(bgColor)
                .border(1.dp, if (focused) focusColor else borderColor, inputShape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp, end = if (unitValue != null) 1.dp else 4.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            currentOnRequestFocus()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum"
                    ),
                    cursorBrush = SolidColor(focusColor),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onDone() },
                        onGo = { onDone() }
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
                        .height(19.dp)
                        .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                        .background(Color.Black.copy(alpha = 0.25f))
                        .semantics { contentDescription = "$unitCd: ${unitValue.code}" }
                        .clickable(onClick = onUnitClick)
                        .padding(horizontal = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = unitValue.code,
                        color = CalcColors.TextZinc200,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = CalcColors.TextZinc300,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CityStepButton(
    icon: ImageVector,
    enabled: Boolean,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(shape)
            .background(if (enabled) Color(0xFF1A2438) else Color(0xFF0E131E))
            .border(
                1.dp,
                if (enabled) CombatPalette.PanelBorder else Color(0xFF182032),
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
            tint = if (enabled) CalcColors.TextWhite else CalcColors.TextZinc600,
            modifier = Modifier.size(10.dp)
        )
    }
}

@Composable
private fun CombatActionPill(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    borderColor: Color,
    iconTint: Color,
    textColor: Color,
    enabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(5.dp),
        color = if (enabled) bgColor else bgColor.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(20.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(8.5.dp)
            )
            Box(modifier = Modifier.width(1.5.dp))
            Text(
                text = label,
                color = textColor,
                fontFamily = DmSansFontFamily,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun CombatResultTableRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    atkValue: String,
    defValue: String,
    atkColor: Color,
    defColor: Color,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1.18f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(8.5.dp)
            )
            Text(
                text = label,
                color = CalcColors.TextWhite,
                fontFamily = DmSansFontFamily,
                fontSize = 6.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = atkValue,
            color = atkColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.6.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .weight(0.86f)
                .testTag("${tagPrefix}_atk")
        )
        Text(
            text = defValue,
            color = defColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.6.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .weight(0.86f)
                .testTag("${tagPrefix}_def")
        )
    }
}
