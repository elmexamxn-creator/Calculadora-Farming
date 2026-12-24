package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CompanionEntry
import com.example.model.MAX_GAME_NAME_LENGTH
import com.example.model.SocialUiState
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun SocialShareCard(
    socialState: SocialUiState,
    onRetryAuth: () -> Unit,
    onRegisterName: (String) -> Unit,
    onAddCompanion: (String) -> Unit,
    onRemoveCompanion: (String) -> Unit,
    onClearCompanionMessages: () -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onDismissIncoming: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    val shape = RoundedCornerShape(16.dp)

    var nameInput by remember { mutableStateOf("") }
    var companionCodeInput by remember { mutableStateOf("") }
    var showAddCompanion by remember { mutableStateOf(false) }
    var showMyCodeExpanded by remember { mutableStateOf(false) }
    var codeCopied by remember { mutableStateOf(false) }
    var incomingCopied by remember { mutableStateOf(false) }

    LaunchedEffect(codeCopied) {
        if (codeCopied) {
            delay(1600)
            codeCopied = false
        }
    }
    LaunchedEffect(incomingCopied) {
        if (incomingCopied) {
            delay(1200)
            incomingCopied = false
        }
    }
    LaunchedEffect(socialState.companionAddedMessage) {
        if (socialState.companionAddedMessage != null) {
            companionCodeInput = ""
        }
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(CalcColors.CardBg)
            .border(1.dp, CalcColors.BorderOrangeSubtle, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = CalcColors.AmberPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.social_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = CalcColors.AmberPrimary
                )
            }

            if (socialState.myProfile != null) {
                Surface(
                    onClick = { showMyCodeExpanded = !showMyCodeExpanded },
                    shape = RoundedCornerShape(8.dp),
                    color = CalcColors.ControlSecondaryBg,
                    border = BorderStroke(1.dp, CalcColors.BorderAmberDropdown),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("social_my_code_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = CalcColors.AmberGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.social_my_code_btn),
                            color = CalcColors.AmberLight,
                            fontFamily = DmSansFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Pending incoming message banner inside main app too (e.g. opened from closed state)
        socialState.activeIncomingMessage?.let { incoming ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CalcColors.IconBoxTop)
                    .border(1.dp, CalcColors.AmberGold, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkEmailUnread,
                        contentDescription = null,
                        tint = CalcColors.AmberGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.social_incoming_format,
                            incoming.de,
                            incoming.resultado
                        ),
                        color = CalcColors.TextWhite,
                        fontFamily = DmSansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            val clip = ClipData.newPlainText(
                                context.getString(R.string.clipboard_label),
                                incoming.resultado
                            )
                            clipboard.setPrimaryClip(clip)
                            incomingCopied = true
                            onDismissIncoming(incoming.id)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = CalcColors.AmberPrimary,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("main_incoming_copy_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (incomingCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = CalcColors.TextDark,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (incomingCopied) R.string.action_copied else R.string.action_copy
                                ),
                                color = CalcColors.TextDark,
                                fontFamily = DmSansFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        onClick = { onDismissIncoming(incoming.id) },
                        shape = RoundedCornerShape(8.dp),
                        color = CalcColors.CopyButtonBg,
                        border = BorderStroke(1.dp, CalcColors.BorderCopy),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("main_incoming_close_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = CalcColors.TextZinc200,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.calc_cd_close).replace(" calculadora", ""),
                                color = CalcColors.TextZinc200,
                                fontFamily = DmSansFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Auth / missing google-services.json error banner
        socialState.authError?.let { errorMsg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CalcColors.ClearButtonBg)
                    .border(1.dp, CalcColors.BorderClear, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = CalcColors.ClearIcon,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = errorMsg,
                    color = CalcColors.ClearText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    onClick = onRetryAuth,
                    shape = RoundedCornerShape(6.dp),
                    color = CalcColors.ControlSecondaryBg,
                    border = BorderStroke(1.dp, CalcColors.BorderZinc)
                ) {
                    Text(
                        text = stringResource(R.string.social_retry_auth),
                        color = CalcColors.TextZinc100,
                        fontFamily = DmSansFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        val profile = socialState.myProfile
        if (profile == null) {
            // First-time game name setup
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CalcColors.InputBg)
                    .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.social_setup_title),
                    color = CalcColors.TextZinc100,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = stringResource(R.string.social_setup_subtitle),
                    color = CalcColors.TextZinc400,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= MAX_GAME_NAME_LENGTH) nameInput = it },
                    placeholder = { Text(stringResource(R.string.social_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onRegisterName(nameInput) }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CalcColors.OrangeFocus,
                        unfocusedBorderColor = CalcColors.BorderInput,
                        focusedTextColor = CalcColors.TextWhite,
                        unfocusedTextColor = CalcColors.TextWhite,
                        cursorColor = CalcColors.AmberGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("social_name_input")
                )

                socialState.profileError?.let { err ->
                    Text(
                        text = err,
                        color = CalcColors.ClearText,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Surface(
                    onClick = { onRegisterName(nameInput) },
                    enabled = !socialState.isRegisteringProfile && !socialState.isAuthenticating,
                    shape = RoundedCornerShape(10.dp),
                    color = CalcColors.AmberPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("social_create_code_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (socialState.isRegisteringProfile || socialState.isAuthenticating) {
                            CircularProgressIndicator(
                                color = CalcColors.TextDark,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.social_create_code_btn),
                            color = CalcColors.TextDark,
                            fontFamily = DmSansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Discreet expandable "Mi código" card
            AnimatedVisibility(
                visible = showMyCodeExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CalcColors.InputBg)
                        .border(1.dp, CalcColors.BorderAmberDropdown, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.nombre,
                                color = CalcColors.TextZinc400,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = profile.codigo,
                                color = CalcColors.AmberGold,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    val clip = ClipData.newPlainText(
                                        context.getString(R.string.social_my_code_btn),
                                        profile.codigo
                                    )
                                    clipboard.setPrimaryClip(clip)
                                    codeCopied = true
                                },
                                modifier = Modifier.testTag("social_copy_my_code_button")
                            ) {
                                Icon(
                                    imageVector = if (codeCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.social_cd_copy_code),
                                    tint = if (codeCopied) CalcColors.AmberGold else CalcColors.TextZinc200
                                )
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            context.getString(
                                                R.string.social_share_code_text,
                                                profile.codigo
                                            )
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, null))
                                    }
                                },
                                modifier = Modifier.testTag("social_share_my_code_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.social_cd_share_code),
                                    tint = CalcColors.AmberPrimary
                                )
                            }
                        }
                    }

                    if (codeCopied) {
                        Text(
                            text = stringResource(R.string.social_code_copied),
                            color = CalcColors.AmberLight,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        text = stringResource(R.string.social_uninstall_warning),
                        color = CalcColors.TextZinc500,
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    )
                }
            }

            // Always show compact uninstall reminder even when collapsed
            if (!showMyCodeExpanded) {
                Text(
                    text = stringResource(R.string.social_uninstall_warning),
                    color = CalcColors.TextZinc500,
                    fontSize = 10.sp,
                    lineHeight = 13.sp
                )
            }

            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

            // Add companion row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Compañeros (${socialState.companions.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CalcColors.TextZinc200
                )
                Surface(
                    onClick = {
                        showAddCompanion = !showAddCompanion
                        onClearCompanionMessages()
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = CalcColors.ControlSecondaryBg,
                    border = BorderStroke(1.dp, CalcColors.BorderOrangePreset),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("social_toggle_add_companion_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = CalcColors.AmberGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.social_add_companion_btn),
                            color = CalcColors.AmberLight,
                            fontFamily = DmSansFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showAddCompanion,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = companionCodeInput,
                            onValueChange = { companionCodeInput = it.uppercase() },
                            placeholder = { Text(stringResource(R.string.social_companion_code_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { onAddCompanion(companionCodeInput) }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CalcColors.OrangeFocus,
                                unfocusedBorderColor = CalcColors.BorderInput,
                                focusedTextColor = CalcColors.TextWhite,
                                unfocusedTextColor = CalcColors.TextWhite,
                                cursorColor = CalcColors.AmberGold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("social_companion_code_input")
                        )
                        Surface(
                            onClick = { onAddCompanion(companionCodeInput) },
                            enabled = !socialState.isAddingCompanion,
                            shape = RoundedCornerShape(10.dp),
                            color = CalcColors.AmberPrimary,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("social_confirm_add_companion_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (socialState.isAddingCompanion) {
                                    CircularProgressIndicator(
                                        color = CalcColors.TextDark,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = CalcColors.TextDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.social_add_btn),
                                            color = CalcColors.TextDark,
                                            fontFamily = DmSansFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    socialState.companionError?.let { err ->
                        Text(
                            text = err,
                            color = CalcColors.ClearText,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    socialState.companionAddedMessage?.let { ok ->
                        Text(
                            text = ok,
                            color = CalcColors.AmberLight,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (socialState.companions.isEmpty()) {
                Text(
                    text = stringResource(R.string.social_companions_empty),
                    color = CalcColors.TextZinc500,
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    socialState.companions.forEach { companion ->
                        CompanionRow(
                            entry = companion,
                            isLastUsed = companion.codigo == socialState.lastCompanionCode,
                            onDelete = { onRemoveCompanion(companion.codigo) }
                        )
                    }
                }
            }

            HorizontalDivider(color = CalcColors.DividerSubtle, thickness = 1.dp)

            // Short vibration toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onVibrationChange(!socialState.vibrationEnabled) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = CalcColors.AmberPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.social_vibration_label),
                        color = CalcColors.TextZinc200,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = socialState.vibrationEnabled,
                    onCheckedChange = onVibrationChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CalcColors.TextDark,
                        checkedTrackColor = CalcColors.AmberPrimary,
                        uncheckedThumbColor = CalcColors.TextZinc400,
                        uncheckedTrackColor = CalcColors.InputBg
                    ),
                    modifier = Modifier.testTag("social_vibration_switch")
                )
            }
        }
    }
}

@Composable
private fun CompanionRow(
    entry: CompanionEntry,
    isLastUsed: Boolean,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CalcColors.InputBg)
            .border(
                1.dp,
                if (isLastUsed) CalcColors.BorderAmberDropdown else CalcColors.BorderZinc,
                RoundedCornerShape(10.dp)
            )
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.nombre,
                    color = CalcColors.TextZinc100,
                    fontFamily = DmSansFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isLastUsed) {
                    Text(
                        text = stringResource(R.string.social_last_used_badge),
                        color = CalcColors.TextDark,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CalcColors.AmberPrimary)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = entry.codigo,
                color = CalcColors.TextZinc400,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("social_delete_companion_${entry.codigo}")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.social_cd_delete_companion),
                tint = CalcColors.ClearIcon
            )
        }
    }
}
