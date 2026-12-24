package com.toolsking.id.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.toolsking.id.core.update.UpdateChecker
import com.toolsking.id.core.update.UpdateState
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconDownload
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Full-screen dim + centred card. Shown on top of everything when a newer
 * GitHub release exists. Two actions: update now, or dismiss for this launch.
 */
@Composable
fun UpdateDialog(
    version: String,
    notes: String,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf<UpdateState>(UpdateState.Available(version, notes, "")) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(InkSoft)
                .border(1.dp, Hairline, RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            Text(
                text = s.updTitle,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = s.updBody.format(version),
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            Spacer(Modifier.height(22.dp))

            when (val p = phase) {
                is UpdateState.Downloading -> {
                    Text(
                        text = s.updDownloading,
                        style = MaterialTheme.typography.bodySmall,
                        color = Gold
                    )
                    Spacer(Modifier.height(12.dp))
                }
                is UpdateState.Downloaded -> {
                    GoldButton(
                        text = s.updInstall,
                        icon = IconDownload,
                        onClick = { UpdateChecker.install(context, p.apk) }
                    )
                    Spacer(Modifier.height(10.dp))
                }
                is UpdateState.Failed -> {
                    Text(
                        text = s.updFailed,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(12.dp))
                }
                else -> {}
            }

            if (phase !is UpdateState.Downloaded) {
                GoldButton(
                    text = s.updNow,
                    enabled = phase !is UpdateState.Downloading,
                    icon = IconDownload,
                    onClick = {
                        val url = (UpdateChecker.state as? UpdateState.Available)?.apkUrl
                        if (url != null) {
                            scope.launch {
                                val result = UpdateChecker.download(url)
                                phase = result
                            }
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    text = s.updLater,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
