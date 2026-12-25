package com.toolsking.id.ui.menu

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconWhatsappDeleted
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

private const val SAWERIA_URL = "https://saweria.co/yannsehat"
private const val WA_NUMBER = "08813458783"

/**
 * Corner hamburger menu as a right-side drawer. Slides in from the right edge
 * with a fade scrim behind it; both entries leave the app via ACTION_VIEW.
 */
@Composable
fun CornerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Ink.copy(alpha = 0.6f))
                .clickableNoIndication(onDismiss)
        )
    }

    AnimatedVisibility(
        visible = expanded,
        modifier = Modifier.fillMaxSize(),
        enter = slideInHorizontally(
            animationSpec = tween(260),
            initialOffsetX = { it }
        ) + fadeIn(animationSpec = tween(260)),
        exit = slideOutHorizontally(
            animationSpec = tween(220),
            targetOffsetX = { it }
        ) + fadeOut(animationSpec = tween(220))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickableNoIndication(onDismiss)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.72f)
                    .statusBarsPadding()
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                    .background(InkSoft)
                    .border(1.dp, HairlineStrong, RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp))
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = s.menuTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = Gold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                )
                Text(
                    text = s.menuContactTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
                MenuRow(
                    label = s.menuContact,
                    icon = { tint ->
                        Icon(
                            IconWhatsappDeleted,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        val number = "62" + WA_NUMBER.removePrefix("0")
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$number"))
                            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        runCatching { context.startActivity(intent) }
                        onDismiss()
                    }
                )
                Text(
                    text = s.menuDonateTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
                MenuRow(
                    label = s.menuDonate,
                    icon = { tint ->
                        Text(
                            text = "♥",
                            style = MaterialTheme.typography.titleMedium,
                            color = tint
                        )
                    },
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SAWERIA_URL))
                            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        runCatching { context.startActivity(intent) }
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    icon: @Composable (androidx.compose.ui.graphics.Color) -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoIndication(onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon(Gold)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
    }
}
