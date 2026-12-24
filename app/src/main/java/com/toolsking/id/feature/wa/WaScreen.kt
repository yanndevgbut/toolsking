package com.toolsking.id.feature.wa

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.toolsking.id.core.prefs.AppSettings
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.Notice
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.SettingRow
import com.toolsking.id.ui.components.ToggleSwitch
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconWhatsappDeleted
import com.toolsking.id.ui.theme.Danger
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.Success
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

@Composable
fun WaScreen(
    settings: AppSettings,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val messages by WaStore.messages.collectAsState()
    // Re-check on every resume: the user grants access in Settings and comes back.
    var enabled by remember { mutableStateOf(WaAccess.isEnabled(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = WaAccess.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = s.waTitle,
                eyebrow = s.toolsLabel,
                onBack = onBack,
                backIcon = IconBack
            )

            ScreenColumn(modifier = Modifier.fillMaxSize()) {
                Spacer(Modifier.height(20.dp))

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        IconWhatsappDeleted,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(13.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.waNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Spacer(Modifier.height(16.dp))

                GroupSurface {
                    SettingRow(label = s.waToggle) {
                        ToggleSwitch(
                            checked = settings.waEnabled,
                            onCheckedChange = { settings.applyWaEnabled(it) }
                        )
                    }
                    Divider()
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = s.waToggleHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (!settings.waEnabled) {
                    Notice(text = s.waOff, danger = true)
                } else if (!enabled) {
                    Notice(text = s.waNeedAccess, danger = true)
                    Spacer(Modifier.height(12.dp))
                    GoldButton(
                        text = s.waOpenSettings,
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            )
                        },
                        icon = IconWhatsappDeleted
                    )
                } else {
                    Notice(text = s.waListening, danger = false)
                }

                Spacer(Modifier.height(24.dp))

                SectionLabel(s.waCaught)
                if (messages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(InkSoft)
                            .border(1.dp, Hairline, RoundedCornerShape(16.dp))
                            .padding(vertical = 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = s.waEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(messages, key = { it.id }) { m ->
                            WaMessageCard(m)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    GhostButton(text = s.waClear, onClick = { WaStore.clear() })
                }

                Spacer(Modifier.height(24.dp))

                SectionLabel(s.waHowTitle)
                GroupSurface {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        HowStep("1", s.waHow1)
                        Spacer(Modifier.height(10.dp))
                        HowStep("2", s.waHow2)
                        Spacer(Modifier.height(10.dp))
                        HowStep("3", s.waHow3)
                    }
                }

                Spacer(Modifier.height(110.dp))
            }
        }
    }
}

@Composable
private fun WaMessageCard(m: WaMessage) {
    val s = LocalStrings.current
    val accent = when (m.kind) {
        "deleted" -> Danger
        "edited" -> Gold
        else -> Success
    }
    val kindLabel = when (m.kind) {
        "deleted" -> s.waKindDeleted
        "edited" -> s.waKindEdited
        else -> s.waKindNormal
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(InkSoft)
            .border(1.dp, Hairline, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = m.chat,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = kindLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = m.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (m.kind == "normal") TextPrimary else TextMuted,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (m.kind != "normal" && !m.original.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = s.waOriginal,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = m.original,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun HowStep(number: String, text: String) {
    Row {
        Text(
            text = number,
            style = MaterialTheme.typography.labelMedium,
            color = Gold
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
    }
}

/** Kept for tests that need a context-qualified component name. */
fun waListenerComponent(context: Context): ComponentName =
    ComponentName(context, WaNotificationListener::class.java)
