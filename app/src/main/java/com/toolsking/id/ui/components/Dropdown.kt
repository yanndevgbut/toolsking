package com.toolsking.id.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.icons.IconCheck
import com.toolsking.id.ui.icons.IconChevron
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.InkElevated
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/**
 * Compact selector for a settings row. A value with two options never deserves
 * two buttons — that's what made the old settings screen read as a widget dump.
 */
@Composable
fun <T> DropdownField(
    value: T,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(InkSoft)
                .border(1.dp, Hairline, RoundedCornerShape(10.dp))
                .clickableNoIndication { open = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label(value),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Spacer(Modifier.width(8.dp))
            Icon(IconChevron, null, tint = TextMuted, modifier = Modifier.size(14.dp))
        }

        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = InkElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HairlineStrong)
        ) {
            options.forEach { option ->
                val active = option == value
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) Gold else TextPrimary
                        )
                    },
                    trailingIcon = {
                        if (active) {
                            Icon(IconCheck, null, tint = Gold, modifier = Modifier.size(15.dp))
                        }
                    },
                    onClick = {
                        onSelect(option)
                        open = false
                    }
                )
            }
        }
    }
}

/** The form control: unselected state, selected state, tap anywhere to change. */
@Composable
fun <T> SelectField(
    selected: T?,
    options: List<T>,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(InkSoft)
                .border(1.dp, Hairline, RoundedCornerShape(12.dp))
                .clickableNoIndication { open = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected?.let(label) ?: placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected != null) TextPrimary else TextMuted,
                modifier = Modifier.weight(1f)
            )
            Icon(IconChevron, null, tint = TextMuted, modifier = Modifier.size(15.dp))
        }

        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = InkElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HairlineStrong)
        ) {
            options.forEach { option ->
                val active = option == selected
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (active) Gold else TextPrimary
                        )
                    },
                    trailingIcon = {
                        if (active) {
                            Icon(IconCheck, null, tint = Gold, modifier = Modifier.size(15.dp))
                        }
                    },
                    onClick = {
                        onSelect(option)
                        open = false
                    }
                )
            }
        }
    }
}
