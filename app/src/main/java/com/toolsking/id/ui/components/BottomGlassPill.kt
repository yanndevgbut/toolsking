package com.toolsking.id.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.GoldFaint
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.TextMuted

data class PillTab(
    val label: String,
    val icon: ImageVector,
    /** An action tab never takes the active fill; it fires something instead of navigating. */
    val action: Boolean = false
)

/**
 * Floating glass taskbar. No true backdrop blur (Compose cannot sample what is behind
 * a layer cheaply), so the pill fakes depth with a translucent gradient and a bright
 * hairline.
 *
 * The highlight is a single pill that slides between slots instead of a per-tab fade,
 * so switching tabs reads as one movement rather than two independent colour changes.
 */
@Composable
fun BottomGlassPill(
    tabs: List<PillTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val slots = remember(tabs.size) { mutableStateMapOf<Int, Pair<Dp, Dp>>() }

    val slot = slots[selectedIndex]
    val targetX = slot?.first ?: 0.dp
    val targetWidth = slot?.second ?: 0.dp

    val x by animateDpAsState(targetX, tween(260), label = "pillX")
    val width by animateDpAsState(targetWidth, tween(260), label = "pillWidth")

    Box(
        modifier = modifier
            .height(64.dp)
            .clip(PillShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF0131519),
                        Color(0xE60A0B0D)
                    )
                )
            )
            .border(1.dp, HairlineStrong, PillShape)
    ) {
        if (targetWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = x)
                    .height(50.dp)
                    .width(width)
                    .clip(RoundedCornerShape(25.dp))
                    .background(GoldFaint)
            )
        }

        Row(
            modifier = Modifier
                .height(64.dp)
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = !tab.action && index == selectedIndex
                val tint by animateColorAsState(
                    targetValue = if (active) Gold else TextMuted,
                    animationSpec = tween(200),
                    label = "pillTint"
                )
                Row(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            slots[index] = with(density) {
                                coords.positionInParent().x.toDp() to coords.size.width.toDp()
                            }
                        }
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .clickableNoIndication { onSelect(index) }
                        .padding(horizontal = if (active) 18.dp else 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(tab.icon, null, tint = tint, modifier = Modifier.size(20.dp))
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = tint
                        )
                    }
                }
            }
        }
    }
}

private val PillShape = RoundedCornerShape(32.dp)
