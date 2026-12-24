package com.toolsking.id.ui.donate

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconCheck
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

private const val SAWERIA_URL = "https://saweria.co/yannsehat"

/**
 * Donation prompt shown on launch. The checkbox controls whether the prompt
 * comes back next launch: checked = never again, unchecked = every launch.
 */
@Composable
fun DonateDialog(
    onClose: (dontShowAgain: Boolean) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var dontShow by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { onClose(dontShow) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(InkSoft)
                .border(1.dp, Hairline, RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            Text(
                text = s.donateTitle,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = s.donateBody,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(Modifier.height(22.dp))

            GoldButton(
                text = s.donateAction,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SAWERIA_URL)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                    onClose(dontShow)
                }
            )
            Spacer(Modifier.height(10.dp))
            GhostButton(
                text = s.donateLater,
                onClick = { onClose(dontShow) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickableNoIndication { dontShow = !dontShow },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (dontShow) Gold else Ink)
                        .border(
                            1.dp,
                            if (dontShow) Gold else HairlineStrong,
                            RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (dontShow) {
                        androidx.compose.material3.Icon(
                            IconCheck,
                            contentDescription = null,
                            tint = Ink,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = s.donateDontShow,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}
