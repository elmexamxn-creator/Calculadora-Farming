package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UnitKey
import com.example.ui.theme.CalcColors
import com.example.ui.theme.DmSansFontFamily

@Composable
fun UnitDropdown(
    value: UnitKey,
    onChange: (UnitKey) -> Unit,
    contentDescriptionText: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onExternalPickerClick: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)

    Box(modifier = modifier.padding(end = 2.dp)) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
                .semantics { contentDescription = "$contentDescriptionText: ${value.code}" }
                .clip(shape)
                .clickable {
                    if (onExternalPickerClick != null) {
                        onExternalPickerClick()
                    } else {
                        expanded = true
                    }
                }
                .padding(horizontal = 4.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .widthIn(min = 50.dp)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CalcColors.DropdownTop, CalcColors.DropdownBottom)
                        )
                    )
                    .border(1.dp, CalcColors.BorderAmberDropdown, shape)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = value.code,
                    color = CalcColors.AmberMid,
                    fontFamily = DmSansFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = CalcColors.TextZinc300,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (onExternalPickerClick == null) {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = CalcColors.DropdownMenuBg,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = CalcColors.BorderAmberDropdown,
                    shape = RoundedCornerShape(8.dp)
                )
            ) {
                UnitKey.entries.forEach { unit ->
                    val isSelected = unit == value
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = unit.code,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) CalcColors.AmberGold else CalcColors.TextZinc100
                            )
                        },
                        onClick = {
                            onChange(unit)
                            expanded = false
                        },
                        modifier = Modifier.testTag("${testTag}_option_${unit.code}")
                    )
                }
            }
        }
    }
}
