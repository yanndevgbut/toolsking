package com.toolsking.id.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.GoldDeep
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/** The single primary action in the app. Gold fill, dark label, 52dp tall. */
@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    // A disabled gold button must not stay gold: on a dark surface that reads as
    // "still tappable" and the label disappears. It drops to a neutral fill instead.
    val bg = if (enabled) {
        Brush.verticalGradient(listOf(Gold, GoldDeep))
    } else {
        Brush.verticalGradient(listOf(InkSoft, InkSoft))
    }
    val fg = if (enabled) Ink else TextMuted
    val border = if (enabled) null else Hairline

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(12.dp)) else Modifier)
            .then(if (enabled) Modifier.clickableNoIndication(onClick) else Modifier),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

/** Secondary action: outlined, never gold. Two gold buttons on one screen is noise. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(InkSoft)
            .border(1.dp, HairlineStrong, RoundedCornerShape(12.dp))
            .clickableNoIndication(onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
    }
}

/**
 * Tool screen header. Back control, title, optional trailing action.
 * Centred and width-capped so it lines up with the body column below it.
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    backIcon: ImageVector,
    eyebrow: String? = null,
    actions: @Composable (() -> Unit)? = null
) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, HairlineStrong, RoundedCornerShape(10.dp))
                    .clickableNoIndication(onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(backIcon, null, tint = TextPrimary, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(14.dp))
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                if (eyebrow != null) {
                    Text(
                        eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(3.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
            }
            actions?.invoke()
        }
    }
}

/** Segmented option. Filled gold when active, hairline when not. */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) Gold else Color.Transparent
    val fg = if (selected) Ink else TextMuted
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                1.dp,
                if (selected) Gold else HairlineStrong,
                RoundedCornerShape(10.dp)
            )
            .clickableNoIndication(onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            textAlign = TextAlign.Center
        )
    }
}
