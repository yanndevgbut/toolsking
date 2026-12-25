package com.toolsking.id.ui.menu

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconWhatsappDeleted
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextPrimary

private const val SAWERIA_URL = "https://saweria.co/yannsehat"
private const val WA_NUMBER = "08813458783"

/**
 * Corner hamburger menu. Two entries: donate (Saweria) and developer WhatsApp.
 * Both leave the app through an ACTION_VIEW intent.
 */
@Composable
fun CornerMenu(
    expanded: Boolean,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current

    if (!expanded) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickableNoIndication(onDismiss)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 20.dp)
                .widthIn(min = 220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(InkSoft)
                .border(1.dp, HairlineStrong, RoundedCornerShape(16.dp))
                .padding(vertical = 6.dp)
        ) {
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
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon(Gold)
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary
        )
    }
}
