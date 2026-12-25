package com.toolsking.id.feature.timer

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary
import kotlinx.coroutines.delay

private val PRESETS = listOf(60L, 180L, 300L, 600L, 900L, 1800L)

private fun format(ms: Long): String {
    val total = (ms + 999) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%02d:%02d".format(m, s)
    }
}

@Composable
fun TimerScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current

    var inputMin by remember { mutableStateOf("5") }
    var inputSec by remember { mutableStateOf("0") }
    var remaining by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }

    // POST_NOTIFICATIONS is a runtime permission on 33+; ask once when the
    // timer screen is first opened so the done-notification can show.
    val view = LocalView.current
    LaunchedEffect(Unit) {
        val activity = view.context as? android.app.Activity
        if (activity != null &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                activity, android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifPermission(activity)
        }
    }

    // Ticks once per second while running; stops at zero and fires the alarm.
    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            if (remaining <= 1000) {
                remaining = 0
                running = false
                done = true
                cancelTimerNotification(context)
                runCatching {
                    val tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                    tone.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 2500)
                }
                runCatching {
                    val vib = context.getSystemService(Vibrator::class.java)
                    vib?.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 400, 200, 400, 200, 600), -1)
                    )
                }
            } else {
                remaining -= 1000
                // Live countdown in the notification shade while the timer runs.
                notifyTimerRunning(context, s.timerTitle, format(remaining))
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            running = false
            cancelTimerNotification(context)
        }
    }

    fun startFromInput() {
        val min = inputMin.toLongOrNull()?.coerceIn(0, 999) ?: 0
        val sec = inputSec.toLongOrNull()?.coerceIn(0, 59) ?: 0
        val total = (min * 60 + sec) * 1000
        if (total > 0) {
            remaining = total
            running = true
            done = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = s.timerTitle,
            eyebrow = s.toolsLabel,
            onBack = onBack,
            backIcon = IconBack
        )

        ScreenColumn(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(24.dp))

            // Big readout. Gold when running, muted when idle, red-ish when done.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(InkSoft)
                    .border(
                        1.dp,
                        when {
                            done -> Gold
                            running -> Gold.copy(alpha = 0.5f)
                            else -> Hairline
                        },
                        RoundedCornerShape(22.dp)
                    )
                    .padding(vertical = 34.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        done -> s.timerDone
                        remaining > 0 -> format(remaining)
                        else -> format(
                            ((inputMin.toLongOrNull() ?: 0) * 60 +
                                (inputSec.toLongOrNull() ?: 0)) * 1000
                        )
                    },
                    style = if (done) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.displayMedium
                    },
                    color = if (done) Gold else TextPrimary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(24.dp))

            if (!running && remaining == 0L) {
                SectionLabel(s.timerPreset)
                // Two rows of three presets.
                PRESETS.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { p ->
                            val label = if (p < 60) {
                                "${p}s"
                            } else {
                                "${p / 60}m"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(InkSoft)
                                    .border(1.dp, HairlineStrong, RoundedCornerShape(12.dp))
                                    .clickableNoIndication {
                                        inputMin = (p / 60).toString()
                                        inputSec = (p % 60).toString()
                                        remaining = p * 1000
                                        done = false
                                    }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                        // Pad the last row to three slots.
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                Spacer(Modifier.height(20.dp))

                SectionLabel(s.timerTitle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeInput(
                        value = inputMin,
                        onValueChange = { inputMin = it },
                        label = s.timerMinutes,
                        modifier = Modifier.weight(1f)
                    )
                    Text(":", style = MaterialTheme.typography.displaySmall, color = TextMuted)
                    TimeInput(
                        value = inputSec,
                        onValueChange = { inputSec = it },
                        label = s.timerSeconds,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(24.dp))

                GoldButton(
                    text = s.timerStart,
                    onClick = { startFromInput() },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Running or paused: show controls only.
                Row(modifier = Modifier.fillMaxWidth()) {
                    GhostButton(
                        text = s.timerReset,
                        onClick = {
                            running = false
                            remaining = 0
                            done = false
                            cancelTimerNotification(context)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    GoldButton(
                        text = if (running) s.timerPause else s.timerStart,
                        onClick = {
                            if (running) {
                                running = false
                            } else {
                                done = false
                                if (remaining > 0) running = true else startFromInput()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Ink)
                .border(1.dp, Hairline, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = value,
                onValueChange = { v -> onValueChange(v.filter { it.isDigit() }.take(3)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(Gold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}
