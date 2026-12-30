package com.example.overlay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CombatCalculationReport
import com.example.domain.ReportInputEntry
import com.example.domain.ReportResultEntry
import com.example.domain.ReportStep
import com.example.domain.ReportSurvivalEntry
import com.example.domain.ResultAccentRole
import com.example.model.FightWinner
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily

private object ReportPalette {
    val Scrim = Color(0xEB04070E)
    val CardBgTop = Color(0xFF0B1427)
    val CardBgBottom = Color(0xFF060B16)
    val HeaderBg = Color(0xFF101D38)
    val GoldBorder = Color(0xFFEAB308)
    val SectionBg = Color(0xFF0D172B)
    val SectionBorder = Color(0xFF223456)
    val Divider = Color(0xFF1B2B49)
    val AtkRed = Color(0xFFEF4444)
    val AtkBg = Color(0xFF240B10)
    val DefBlue = Color(0xFF60A5FA)
    val DefBg = Color(0xFF0A1D40)
    val Amber = Color(0xFFFBBF24)
    val Green = Color(0xFF22C55E)
    val Muted = Color(0xFF94A3B8)
    val NoteBg = Color(0xFF13203A)
    val NoteText = Color(0xFFCBD5E1)
    val FormulaText = Color(0xFF93C5FD)
}

/**
 * In-window scrollable modal rendering the complete step-by-step calculation report.
 * Uses matchParentSize() inside the overlay's root Box so it never creates a child
 * Popup/Dialog window and never resizes or deforms the main Combate window.
 */
@Composable
fun CombatReportDialogOverlay(
    report: CombatCalculationReport,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(9.dp)
    val closeCd = stringResource(R.string.combat_report_cd_close)
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .background(ReportPalette.Scrim)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {}
            )
            .padding(6.dp)
            .testTag("combat_report_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(listOf(ReportPalette.CardBgTop, ReportPalette.CardBgBottom))
                )
                .border(1.2.dp, ReportPalette.GoldBorder, cardShape)
        ) {
            // Fixed header: title + close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(25.dp)
                    .background(ReportPalette.HeaderBg)
                    .padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Assessment,
                        contentDescription = null,
                        tint = ReportPalette.Amber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.combat_report_title),
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.8.sp,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF1F2D4A))
                        .border(0.9.dp, ReportPalette.GoldBorder.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                        .semantics { contentDescription = closeCd }
                        .testTag("combat_report_close_button")
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            HorizontalDivider(color = ReportPalette.GoldBorder.copy(alpha = 0.65f), thickness = 0.8.dp)

            // Scrollable report content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 7.dp, vertical = 6.dp)
                    .testTag("combat_report_scroll_body"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. DATOS DE ENTRADA
                ReportSectionCard(title = "1. DATOS DE ENTRADA") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        InputColumnBlock(
                            title = stringResource(R.string.combat_attacker),
                            titleColor = ReportPalette.AtkRed,
                            bgColor = ReportPalette.AtkBg,
                            entries = report.attackerInputs,
                            modifier = Modifier.weight(1f)
                        )
                        InputColumnBlock(
                            title = stringResource(R.string.combat_defender),
                            titleColor = ReportPalette.DefBlue,
                            bgColor = ReportPalette.DefBg,
                            entries = report.defenderInputs,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF121E36))
                            .border(0.6.dp, ReportPalette.SectionBorder, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = report.cityLevelInput.label,
                            color = CalcColors.TextZinc200,
                            fontFamily = DmSansFontFamily,
                            fontSize = 7.4.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = report.cityLevelInput.value,
                            color = ReportPalette.Amber,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 7.8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 2. CÁLCULO PASO A PASO
                ReportSectionCard(title = "2. CÁLCULO PASO A PASO") {
                    report.steps.forEachIndexed { index, step ->
                        StepCard(index = index + 1, step = step)
                        if (index < report.steps.lastIndex) {
                            HorizontalDivider(color = ReportPalette.Divider, thickness = 0.5.dp)
                        }
                    }
                }

                // 3. COMPARACIÓN Y GANADOR
                val isAtkWin = report.winner == FightWinner.ATTACKER
                val winAccent = if (isAtkWin) ReportPalette.AtkRed else ReportPalette.DefBlue
                val winBg = if (isAtkWin) ReportPalette.AtkBg else ReportPalette.DefBg
                val winName = stringResource(
                    if (isAtkWin) R.string.combat_attacker else R.string.combat_defender
                )
                ReportSectionCard(title = "3. COMPARACIÓN Y GANADOR") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(winBg)
                            .border(0.9.dp, winAccent, RoundedCornerShape(5.dp))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.5.dp)
                    ) {
                        Text(
                            text = report.attackerFinalLabel,
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 7.2.sp
                        )
                        Text(
                            text = report.defenderFinalLabel,
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 7.2.sp
                        )
                        HorizontalDivider(
                            color = winAccent.copy(alpha = 0.35f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                        Text(
                            text = "Comparación: ${report.comparisonExpression}",
                            color = ReportPalette.FormulaText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 7.1.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gana $winName",
                            color = winAccent,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp
                        )
                        Text(
                            text = report.winnerReason,
                            color = CalcColors.TextZinc200,
                            fontFamily = DmSansFontFamily,
                            fontSize = 7.sp,
                            lineHeight = 9.2.sp
                        )
                    }
                }

                // 4. RESULTADOS DE DETALLES DE BATALLA
                ReportSectionCard(title = "4. RESULTADOS DE DETALLES DE BATALLA") {
                    ResultGroupHeader(
                        label = stringResource(R.string.combat_attacker),
                        color = ReportPalette.AtkRed,
                        bgColor = ReportPalette.AtkBg
                    )
                    report.attackerResults.forEach { entry ->
                        ResultDetailBlock(entry = entry)
                    }
                    Box(modifier = Modifier.height(2.dp))
                    ResultGroupHeader(
                        label = stringResource(R.string.combat_defender),
                        color = ReportPalette.DefBlue,
                        bgColor = ReportPalette.DefBg
                    )
                    report.defenderResults.forEach { entry ->
                        ResultDetailBlock(entry = entry)
                    }
                }

                // 5. TROPAS QUE SOBREVIVEN
                ReportSectionCard(title = "5. TROPAS QUE SOBREVIVEN (solo informe)") {
                    report.survivalEntries.forEachIndexed { idx, entry ->
                        SurvivalBlock(entry = entry)
                        if (idx < report.survivalEntries.lastIndex) {
                            HorizontalDivider(color = ReportPalette.Divider, thickness = 0.5.dp)
                        }
                    }
                }

                // Bottom close button after scrolling through the full report
                Surface(
                    onClick = onClose,
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1A2844),
                    border = BorderStroke(1.dp, ReportPalette.GoldBorder.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .testTag("combat_report_footer_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.combat_report_close),
                            color = Color.White,
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ReportPalette.SectionBg)
            .border(0.8.dp, ReportPalette.SectionBorder, shape)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.5.dp)
    ) {
        Text(
            text = title,
            color = ReportPalette.Amber,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.9.sp,
            letterSpacing = 0.3.sp
        )
        HorizontalDivider(color = ReportPalette.GoldBorder.copy(alpha = 0.35f), thickness = 0.6.dp)
        content()
    }
}

@Composable
private fun InputColumnBlock(
    title: String,
    titleColor: Color,
    bgColor: Color,
    entries: List<ReportInputEntry>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .border(0.6.dp, titleColor.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 3.5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            color = titleColor,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 7.3.sp
        )
        entries.forEach { entry ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.label,
                    color = CalcColors.TextZinc200,
                    fontFamily = DmSansFontFamily,
                    fontSize = 6.7.sp
                )
                Box(modifier = Modifier.width(4.dp))
                Text(
                    text = entry.value,
                    color = Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 6.6.sp
                )
            }
        }
    }
}

@Composable
private fun StepCard(
    index: Int,
    step: ReportStep
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$index) ${step.term}",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.5.sp
            )
            Text(
                text = step.result,
                color = ReportPalette.Amber,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp
            )
        }
        Text(
            text = step.meaning,
            color = ReportPalette.Muted,
            fontFamily = DmSansFontFamily,
            fontSize = 6.7.sp,
            lineHeight = 8.8.sp
        )
        Text(
            text = "Fórmula: ${step.formula}",
            color = ReportPalette.FormulaText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 6.5.sp,
            lineHeight = 8.6.sp
        )
        Text(
            text = "${step.term} = ${step.substituted} = ${step.result}",
            color = CalcColors.TextZinc100,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 6.5.sp,
            lineHeight = 8.6.sp
        )
        if (!step.note.isNullOrBlank()) {
            Text(
                text = step.note,
                color = ReportPalette.NoteText,
                fontFamily = DmSansFontFamily,
                fontSize = 6.4.sp,
                lineHeight = 8.2.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(3.dp))
                    .background(ReportPalette.NoteBg)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ResultGroupHeader(
    label: String,
    color: Color,
    bgColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(0.6.dp, color.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 7.3.sp
        )
    }
}

@Composable
private fun ResultDetailBlock(entry: ReportResultEntry) {
    val accent = when (entry.accentRole) {
        ResultAccentRole.NEUTRAL -> Color.White
        ResultAccentRole.PERMANENT -> ReportPalette.AtkRed
        ResultAccentRole.ATK_GOLD -> ReportPalette.Amber
        ResultAccentRole.DEF_GREEN -> ReportPalette.Green
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF0A1222))
            .border(0.5.dp, ReportPalette.Divider, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${entry.label} (${entry.internalName})",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.3.sp
            )
            Text(
                text = entry.result,
                color = accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.sp
            )
        }
        Text(
            text = "Fórmula: ${entry.formula}",
            color = ReportPalette.FormulaText,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 6.4.sp,
            lineHeight = 8.4.sp
        )
        Text(
            text = "= ${entry.substituted} = ${entry.result}",
            color = CalcColors.TextZinc100,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 6.4.sp,
            lineHeight = 8.4.sp
        )
        if (!entry.note.isNullOrBlank()) {
            Text(
                text = entry.note,
                color = ReportPalette.NoteText,
                fontFamily = DmSansFontFamily,
                fontSize = 6.3.sp,
                lineHeight = 8.1.sp
            )
        }
    }
}

@Composable
private fun SurvivalBlock(entry: ReportSurvivalEntry) {
    val sideColor = if (entry.side == "Atacante") ReportPalette.AtkRed else ReportPalette.DefBlue
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = entry.side,
                color = sideColor,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.6.sp
            )
            Text(
                text = entry.result,
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 7.1.sp
            )
        }
        Text(
            text = "${entry.formula} = ${entry.substituted} = ${entry.result}",
            color = CalcColors.TextZinc100,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 6.5.sp,
            lineHeight = 8.5.sp
        )
        Text(
            text = entry.capNote,
            color = ReportPalette.Muted,
            fontFamily = DmSansFontFamily,
            fontSize = 6.3.sp,
            lineHeight = 8.1.sp
        )
    }
}
