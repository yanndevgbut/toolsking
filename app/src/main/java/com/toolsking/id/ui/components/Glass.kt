package com.toolsking.id.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.theme.Danger
import com.toolsking.id.ui.theme.DangerFaint
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.Success
import com.toolsking.id.ui.theme.SuccessFaint
import com.toolsking.id.ui.theme.TextDisabled
import com.toolsking.id.ui.theme.TextMuted

/** Max content width. Keeps phones comfortable and tablets from stretching edge to edge. */
private const val CONTENT_MAX = 520

/** Micro eyebrow label. Uppercase, wide tracking, used once per group. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        modifier = modifier.padding(bottom = 10.dp)
    )
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Hairline)
    )
}

/** Label left, control right. The only row pattern settings needs. */
@Composable
fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}

/** Minimal pill switch: gold track when on, muted track when off. Animated. */
@Composable
fun ToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val track by animateColorAsState(
        targetValue = if (checked) Gold.copy(alpha = 0.85f) else Hairline,
        animationSpec = tween(180),
        label = "toggleTrack"
    )
    val knob by animateColorAsState(
        targetValue = if (checked) Ink else TextMuted,
        animationSpec = tween(180),
        label = "toggleKnob"
    )
    val offset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "toggleKnobOffset"
    )
    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .clickableNoIndication { onCheckedChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .offset(x = offset, y = 3.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(50))
                .background(knob)
        )
    }
}

/** A group of rows on one surface, separated by hairlines. */
@Composable
fun GroupSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(InkSoft)
            .border(1.dp, Hairline, RoundedCornerShape(14.dp)),
        content = content
    )
}

/**
 * Caps content width and centres it horizontally.
 * Every screen body goes through this so nothing hugs the left edge on wide screens.
 */
@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = CONTENT_MAX.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            content = content
        )
    }
}

/** Same cap, but for a bar pinned to the bottom of a screen. */
@Composable
fun BottomBarSlot(content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = CONTENT_MAX.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            content = content
        )
    }
}

@Composable
fun VSpace(amount: Int) {
    Spacer(Modifier.height(amount.dp))
}

@Composable
fun HSpace(amount: Int) {
    Spacer(Modifier.width(amount.dp))
}

val FieldShape = RoundedCornerShape(12.dp)

/** Square accent tile holding a tool glyph. One size, one radius, everywhere. */
@Composable
fun IconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    size: Int = 42,
    tint: androidx.compose.ui.graphics.Color = Gold
) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(if (size >= 42) 12.dp else 10.dp))
            .background(Gold.copy(alpha = 0.10f))
            .border(1.dp, Gold.copy(alpha = 0.16f), RoundedCornerShape(if (size >= 42) 12.dp else 10.dp)),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Icon(
            icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size * 0.46f).dp)
        )
    }
}

/** Muted one-line hint that is not an error. */
@Composable
fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = TextDisabled
    )
}

/**
 * Plain text field with a placeholder. Used where the app needs full control over
 * the text style (the note editor swaps font family per note).
 */
@Composable
fun BasicField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    hint: String,
    textStyle: TextStyle,
    hintColor: Color,
    modifier: Modifier = Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = textStyle,
        cursorBrush = SolidColor(Gold),
        modifier = modifier
    ) { inner ->
        if (value.text.isEmpty()) {
            Text(
                text = hint,
                style = textStyle.copy(color = hintColor)
            )
        }
        inner()
    }
}

/**
 * Inline status line. One shape for success and failure so the two screens
 * report results the same way; colour carries the meaning, not the layout.
 */
@Composable
fun Notice(text: String, danger: Boolean, modifier: Modifier = Modifier) {
    val tint = if (danger) Danger else Success
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (danger) DangerFaint else SuccessFaint)
            .border(1.dp, tint.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(RoundedCornerShape(50))
                .background(tint)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = tint
        )
    }
}
