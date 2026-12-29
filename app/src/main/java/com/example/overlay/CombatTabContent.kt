package com.example.overlay

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CombatUiState
import com.example.model.FightWinner
import com.example.model.MAX_COMBAT_CITY_LEVEL
import com.example.model.MIN_COMBAT_CITY_LEVEL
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
    DEF_GOLD,
    CITY_LEVEL
}

private enum class CombatUnitTarget {
    NONE,
    ATTACKER,
    DEFENDER
}

// Palette tuned directly to the Combate reference layout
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

    val PanelBg = Color(0xFF09101E)
    val PanelBorder = Color(0xFF253756)

    val CityInputBg = Color(0xFF050A14)
    val CityInputBorder = Color(0xFF3B5175)
    val CityInputFocus = Color(0xFF60A5FA)

    val UpdateBg = Color(0xFF121B2E)
    val UpdateBorder = Color(0xFF94A3B8)

    val ReportTopBg = Color(0xFF0E1D39)
    val ReportBodyTop = Color(0xFF0B162C)
    val ReportBodyBottom = Color(0xFF060D1C)
    val ReportBorder = Color(0xFF253A5E)
    val ReportGoldLine = Color(0xFFEAB308)
    val ReportDivider = Color(0xFF1E3254)
    val ReportAtkHeaderBgTop = Color(0xFF250B11)
    val ReportAtkHeaderBgBottom = Color(0xFF18080D)
    val ReportDefHeaderBgTop = Color(0xFF0C2046)
    val ReportDefHeaderBgBottom = Color(0xFF081632)

    val ReportAtkTitle = Color(0xFFEF4444)
    val ReportDefTitle = Color(0xFF60A5FA)
    val ReportPermText = Color(0xFFEF4444)
    val ReportAtkGoldText = Color(0xFFFBBF24)
    val ReportDefGreenText = Color(0xFF22C55E)
}

data class CombatFocusRequesters(
    val atkTroops: FocusRequester = FocusRequester(),
    val atkSurv: FocusRequester = FocusRequester(),
    val atkPct: FocusRequester = FocusRequester(),
    val atkGold: FocusRequester = FocusRequester(),
    val defTroops: FocusRequester = FocusRequester(),
    val defSurv: FocusRequester = FocusRequester(),
    val defPct: FocusRequester = FocusRequester(),
    val defGold: FocusRequester = FocusRequester(),
    val cityLevel: FocusRequester = FocusRequester()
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
        CombatFieldId.CITY_LEVEL -> cityLevel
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
    onUpdateFromResult: () -> Unit,
    onToggleSend: () -> Unit,
    onClear: () -> Unit
) {
    var activeUnitPicker by remember { mutableStateOf(CombatUnitTarget.NONE) }

    val inputs = state.inputs
    val output = state.output
    val horizontalPadding = 6.dp

    // Editable Nivel ciudad local field state (supports empty while typing & select-all on focus)
    var cityFieldValue by remember {
        mutableStateOf(
            TextFieldValue(
                text = inputs.targetCityLevel.toString(),
                selection = TextRange(inputs.targetCityLevel.toString().length)
            )
        )
    }
    var cityFocused by remember { mutableStateOf(false) }
    var selectAllCityOnFocus by remember { mutableStateOf(false) }

    // Keep local text synced with external state updates (- / + / Limpiar) when not actively editing
    LaunchedEffect(inputs.targetCityLevel, cityFocused) {
        if (!cityFocused) {
            val expected = inputs.targetCityLevel.toString()
            if (cityFieldValue.text != expected) {
                cityFieldValue = TextFieldValue(
                    text = expected,
                    selection = TextRange(expected.length)
                )
            }
        }
    }

    // Defer select-all slightly so the initial pointer-up inside BasicTextField does not clear selection
    LaunchedEffect(selectAllCityOnFocus) {
        if (selectAllCityOnFocus) {
            delay(35)
            val currentText = cityFieldValue.text
            cityFieldValue = cityFieldValue.copy(selection = TextRange(0, currentText.length))
            selectAllCityOnFocus = false
        }
    }

    fun commitCityLevel() {
        val trimmed = cityFieldValue.text.trim()
        val parsed = trimmed.toIntOrNull()
        val resolved = if (parsed != null) {
            val clamped = parsed.coerceIn(MIN_COMBAT_CITY_LEVEL, MAX_COMBAT_CITY_LEVEL)
            OverlayStateStore.setCombatCityLevel(clamped)
            clamped
        } else {
            inputs.targetCityLevel.coerceIn(MIN_COMBAT_CITY_LEVEL, MAX_COMBAT_CITY_LEVEL)
        }
        val resolvedText = resolved.toString()
        cityFieldValue = TextFieldValue(
            text = resolvedText,
            selection = TextRange(resolvedText.length)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 5.dp, bottom = 5.dp)
            .testTag("combat_tab_content"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // 1. Side-by-side ATACANTE (crimson) & DEFENSOR (royal blue) cards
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
                    iconRes = R.drawable.ic_tropas,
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
                        commitCityLevel()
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
                    iconRes = R.drawable.ic_temerario,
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
                    iconRes = R.drawable.ic_delantero,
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
                    iconRes = R.drawable.ic_carronero,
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
                    iconRes = R.drawable.ic_tropas,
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
                        commitCityLevel()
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
                    iconRes = R.drawable.ic_valiente,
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
                    iconRes = R.drawable.ic_guardian,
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
                    iconRes = R.drawable.ic_salvador,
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

        // 2. Single full-width action row:
        //    Nivel ciudad (- [input] +) | Actualizar | Enviar | Limpiar | Gana DEFENSOR/ATACANTE
        val currentOnRequestCityFocus by rememberUpdatedState {
            activeUnitPicker = CombatUnitTarget.NONE
            onRequestFieldFocus(CombatFieldId.CITY_LEVEL)
        }
        val isAtkWin = output.winner == FightWinner.ATTACKER
        val winBorder = if (isAtkWin) CombatPalette.AtkBorder else CombatPalette.DefBorder
        val winBgStart = if (isAtkWin) Color(0xFF3A0E12) else Color(0xFF0E2554)
        val winBgEnd = if (isAtkWin) Color(0xFF1A0608) else Color(0xFF071128)
        val winText = stringResource(
            if (isAtkWin) R.string.combat_attacker else R.string.combat_defender
        )
        val winnerLabel = stringResource(R.string.combat_winner_label)
        val cityInputCd = stringResource(R.string.combat_cd_city_input)
        val canUpdate = output.valid && output.hasCalculation

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            // (a) Nivel ciudad pill with −, editable input, and +
            Row(
                modifier = Modifier
                    .weight(1.30f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(CombatPalette.PanelBg)
                    .border(1.dp, CombatPalette.PanelBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_ciudad),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.combat_city_level),
                        color = CalcColors.TextZinc200,
                        fontFamily = DmSansFontFamily,
                        fontSize = 6.6.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    CityStepButton(
                        icon = Icons.Rounded.Remove,
                        enabled = inputs.targetCityLevel > MIN_COMBAT_CITY_LEVEL,
                        contentDescription = stringResource(R.string.combat_cd_city_minus),
                        testTag = "combat_city_minus",
                        onClick = {
                            if (cityFocused) commitCityLevel()
                            onReleaseFocus()
                            OverlayStateStore.stepCombatCityLevel(-1)
                        }
                    )
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(CombatPalette.CityInputBg)
                            .border(
                                1.dp,
                                if (cityFocused) CombatPalette.CityInputFocus else CombatPalette.CityInputBorder,
                                RoundedCornerShape(4.dp)
                            )
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial
                                    )
                                    currentOnRequestCityFocus()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicTextField(
                            value = cityFieldValue,
                            onValueChange = { incoming ->
                                val digits = incoming.text.filter(Char::isDigit).take(4)
                                cityFieldValue = incoming.copy(
                                    text = digits,
                                    selection = TextRange(
                                        incoming.selection.start.coerceIn(0, digits.length),
                                        incoming.selection.end.coerceIn(0, digits.length)
                                    )
                                )
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = CalcColors.TextWhite,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(CombatPalette.CityInputFocus),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    commitCityLevel()
                                    onReleaseFocus()
                                },
                                onGo = {
                                    commitCityLevel()
                                    onReleaseFocus()
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequesters.cityLevel)
                                .semantics { contentDescription = cityInputCd }
                                .testTag("combat_city_level_value")
                                .onFocusChanged { stateFocus ->
                                    val gained = stateFocus.isFocused && !cityFocused
                                    val lost = !stateFocus.isFocused && cityFocused
                                    cityFocused = stateFocus.isFocused
                                    if (gained) {
                                        selectAllCityOnFocus = true
                                    } else if (lost) {
                                        selectAllCityOnFocus = false
                                        commitCityLevel()
                                    }
                                }
                        )
                    }
                    CityStepButton(
                        icon = Icons.Rounded.Add,
                        enabled = inputs.targetCityLevel < MAX_COMBAT_CITY_LEVEL,
                        contentDescription = stringResource(R.string.combat_cd_city_plus),
                        testTag = "combat_city_plus",
                        onClick = {
                            if (cityFocused) commitCityLevel()
                            onReleaseFocus()
                            OverlayStateStore.stepCombatCityLevel(1)
                        }
                    )
                }
            }

            // (b) Actualizar (replaces Copiar)
            CombatActionPill(
                label = stringResource(R.string.combat_action_update),
                icon = Icons.Rounded.Refresh,
                bgColor = CombatPalette.UpdateBg,
                borderColor = if (canUpdate) CombatPalette.UpdateBorder else CombatPalette.PanelBorder,
                iconTint = if (canUpdate) Color.White else CalcColors.TextZinc500,
                textColor = if (canUpdate) Color.White else CalcColors.TextZinc500,
                enabled = canUpdate,
                fontSize = 6.5f,
                iconSize = 10f,
                testTag = "combat_update_button",
                modifier = Modifier.weight(0.61f),
                onClick = {
                    if (cityFocused) commitCityLevel()
                    onReleaseFocus()
                    activeUnitPicker = CombatUnitTarget.NONE
                    onUpdateFromResult()
                }
            )

            // (c) Enviar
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
                fontSize = 6.8f,
                iconSize = 9.5f,
                testTag = "combat_send_button",
                modifier = Modifier.weight(0.49f),
                onClick = {
                    if (cityFocused) commitCityLevel()
                    onReleaseFocus()
                    activeUnitPicker = CombatUnitTarget.NONE
                    onToggleSend()
                }
            )

            // (d) Limpiar
            CombatActionPill(
                label = stringResource(R.string.action_clear),
                icon = Icons.Rounded.CleaningServices,
                bgColor = CalcColors.ClearButtonBg,
                borderColor = CalcColors.BorderClear,
                iconTint = CalcColors.ClearIcon,
                textColor = CalcColors.ClearText,
                enabled = true,
                fontSize = 6.6f,
                iconSize = 9.5f,
                testTag = "combat_clear_button",
                modifier = Modifier.weight(0.51f),
                onClick = {
                    onReleaseFocus()
                    activeUnitPicker = CombatUnitTarget.NONE
                    onClear()
                }
            )

            // (e) Gana DEFENSOR / ATACANTE card with full unclipped label and trophy
            Row(
                modifier = Modifier
                    .weight(0.98f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(winBgStart, winBgEnd)))
                    .border(1.3.dp, winBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 4.dp)
                    .semantics { contentDescription = "$winnerLabel $winText" }
                    .testTag("combat_winner_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Image(
                    painter = painterResource(
                        if (isAtkWin) R.drawable.ic_combate_tab else R.drawable.ic_guardian
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(18.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = winnerLabel,
                        color = CalcColors.TextZinc200,
                        fontFamily = DmSansFontFamily,
                        fontSize = 6.8.sp,
                        lineHeight = 7.5.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = winText,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.4.sp,
                        lineHeight = 9.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.testTag("combat_winner_text")
                    )
                }

                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = CalcColors.AmberGold,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        // 3. Full-width Detalles de batalla report card
        //    Right value column keeps 18.dp end padding so the bottom-right ↘ resize handle never overlaps numbers.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(CombatPalette.ReportBodyTop, CombatPalette.ReportBodyBottom)
                    )
                )
                .border(1.dp, CombatPalette.ReportBorder, RoundedCornerShape(8.dp))
                .testTag("combat_battle_details_card")
        ) {
            // Navy header strip with thin golden lines flanking bold white title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(17.dp)
                    .background(CombatPalette.ReportTopBg)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    CombatPalette.ReportGoldLine.copy(alpha = 0.25f),
                                    CombatPalette.ReportGoldLine
                                )
                            )
                        )
                )
                Text(
                    text = stringResource(R.string.combat_details_title),
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.2.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    CombatPalette.ReportGoldLine,
                                    CombatPalette.ReportGoldLine.copy(alpha = 0.25f)
                                )
                            )
                        )
                )
            }

            HorizontalDivider(color = CombatPalette.ReportDivider, thickness = 0.6.dp)

            // Two equal columns separated by a vertical divider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Left column: ATACANTE
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(17.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        CombatPalette.ReportAtkHeaderBgTop,
                                        CombatPalette.ReportAtkHeaderBgBottom
                                    )
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = CrossedSwordsIcon,
                            contentDescription = null,
                            tint = CombatPalette.ReportAtkTitle,
                            modifier = Modifier.size(10.dp)
                        )
                        Box(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.combat_attacker),
                            color = CombatPalette.ReportAtkTitle,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.4.sp,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    HorizontalDivider(color = CombatPalette.ReportDivider, thickness = 0.6.dp)
                    BattleDetailRow(
                        iconRes = R.drawable.ic_temerario,
                        label = stringResource(R.string.combat_temerario),
                        value = output.attackerTroopLostText,
                        valueColor = Color.White,
                        endPaddingDp = 8f,
                        valueTestTag = "combat_loss_atk"
                    )
                    HorizontalDivider(
                        color = CombatPalette.ReportDivider.copy(alpha = 0.6f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    BattleDetailRow(
                        iconRes = R.drawable.ic_skull_perm,
                        label = stringResource(R.string.combat_permanent),
                        value = output.attackerPermanentLostText,
                        valueColor = CombatPalette.ReportPermText,
                        endPaddingDp = 8f,
                        valueTestTag = "combat_perm_atk"
                    )
                    HorizontalDivider(
                        color = CombatPalette.ReportDivider.copy(alpha = 0.6f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    BattleDetailRow(
                        iconRes = R.drawable.ic_carronero,
                        label = stringResource(R.string.combat_carronero),
                        value = output.attackerGoldGainText,
                        valueColor = CombatPalette.ReportAtkGoldText,
                        endPaddingDp = 8f,
                        valueTestTag = "combat_gold_atk"
                    )
                }

                // Vertical divider between ATACANTE and DEFENSOR
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(CombatPalette.ReportDivider)
                )

                // Right column: DEFENSOR (extra end padding clears the bottom-right ↘ handle)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(17.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        CombatPalette.ReportDefHeaderBgTop,
                                        CombatPalette.ReportDefHeaderBgBottom
                                    )
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_guardian),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(12.dp)
                        )
                        Box(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.combat_defender),
                            color = CombatPalette.ReportDefTitle,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.4.sp,
                            letterSpacing = 0.4.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    HorizontalDivider(color = CombatPalette.ReportDivider, thickness = 0.6.dp)
                    BattleDetailRow(
                        iconRes = R.drawable.ic_valiente,
                        label = stringResource(R.string.combat_valiente),
                        value = output.defenderTroopLostText,
                        valueColor = Color.White,
                        endPaddingDp = 18f,
                        valueTestTag = "combat_loss_def"
                    )
                    HorizontalDivider(
                        color = CombatPalette.ReportDivider.copy(alpha = 0.6f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 6.dp, end = 16.dp)
                    )
                    BattleDetailRow(
                        iconRes = R.drawable.ic_skull_perm,
                        label = stringResource(R.string.combat_permanent),
                        value = output.defenderPermanentLostText,
                        valueColor = CombatPalette.ReportPermText,
                        endPaddingDp = 18f,
                        valueTestTag = "combat_perm_def"
                    )
                    HorizontalDivider(
                        color = CombatPalette.ReportDivider.copy(alpha = 0.6f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 6.dp, end = 16.dp)
                    )
                    BattleDetailRow(
                        iconRes = R.drawable.ic_salvador,
                        label = stringResource(R.string.combat_salvador),
                        value = output.defenderGoldGainText,
                        valueColor = CombatPalette.ReportDefGreenText,
                        endPaddingDp = 18f,
                        valueTestTag = "combat_gold_def"
                    )
                }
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
    @DrawableRes iconRes: Int,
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
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp)
            )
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
                        onDone = {
                            if (value.isBlank()) onValueChange("0")
                            onDone()
                        },
                        onGo = {
                            if (value.isBlank()) onValueChange("0")
                            onDone()
                        }
                    ),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.Center) {
                            if (value.isEmpty()) {
                                Text(
                                    text = "0",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag(testTag)
                        .onFocusChanged { focusState ->
                            val lostFocus = focused && !focusState.isFocused
                            focused = focusState.isFocused
                            if (lostFocus && value.isBlank()) {
                                onValueChange("0")
                            }
                        }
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
            .size(14.dp)
            .clip(shape)
            .background(if (enabled) Color(0xFF1A263D) else Color(0xFF0E131E))
            .border(
                1.dp,
                if (enabled) CombatPalette.CityInputBorder else Color(0xFF182032),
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
            modifier = Modifier.size(9.5.dp)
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
    fontSize: Float,
    iconSize: Float,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(7.dp),
        color = if (enabled) bgColor else bgColor.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(27.dp)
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
                modifier = Modifier.size(iconSize.dp)
            )
            Box(modifier = Modifier.width(2.dp))
            Text(
                text = label,
                color = textColor,
                fontFamily = DmSansFontFamily,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun BattleDetailRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    valueColor: Color,
    endPaddingDp: Float,
    valueTestTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .padding(start = 7.dp, end = endPaddingDp.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = CalcColors.TextZinc100,
                fontFamily = DmSansFontFamily,
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        }
        Text(
            text = value,
            color = valueColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag(valueTestTag)
        )
    }
}
