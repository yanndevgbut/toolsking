package com.toolsking.id.feature.speech

import android.Manifest
import android.content.pm.PackageManager
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.Notice
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconMic
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

@Composable
fun SpeechScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current

    var permissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionGranted = granted }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }
    val stt = remember(recognizer) { recognizer?.let { SpeechToText(it) } }
    val state by stt?.state?.collectAsState() ?: remember {
        mutableStateOf(SpeechUiState(error = "unavailable"))
    }

    DisposableEffect(Unit) {
        onDispose {
            stt?.destroy()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = s.speechTitle,
                eyebrow = s.toolsLabel,
                onBack = onBack,
                backIcon = IconBack
            )

            ScreenColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(20.dp))

                Text(
                    text = s.speechNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )

                Spacer(Modifier.height(18.dp))

                if (!permissionGranted) {
                    Notice(text = s.speechNeedMic, danger = false)
                    Spacer(Modifier.height(14.dp))
                    GoldButton(
                        text = s.speechGrantMic,
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                    )
                } else if (stt == null) {
                    Notice(text = s.speechUnavailable, danger = true)
                } else {
                    // Mic button: big, gold ring when listening.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(55.dp))
                                .background(if (state.listening) Gold.copy(alpha = 0.18f) else InkSoft)
                                .border(
                                    2.dp,
                                    if (state.listening) Gold else Hairline,
                                    RoundedCornerShape(55.dp)
                                )
                                .clickableNoIndication {
                                    if (state.listening) stt.stop() else stt.start()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.listening) {
                                CircularProgressIndicator(
                                    color = Gold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(34.dp)
                                )
                            } else {
                                Icon(
                                    IconMic,
                                    contentDescription = null,
                                    tint = if (state.listening) Gold else TextPrimary,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (state.listening) s.speechListening else s.speechTapToTalk,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.listening) Gold else TextMuted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(Modifier.height(20.dp))

                    val transcript = state.final.ifBlank { state.partial }
                    SectionLabel(s.speechResult)
                    GroupSurface {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            if (transcript.isBlank()) {
                                Text(
                                    text = s.speechEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            } else {
                                Text(
                                    text = transcript,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    if (state.final.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                            GhostButton(
                                text = s.copy,
                                onClick = {
                                    val cm = context.getSystemService(
                                        android.content.Context.CLIPBOARD_SERVICE
                                    ) as android.content.ClipboardManager
                                    cm.setPrimaryClip(
                                        android.content.ClipData.newPlainText("text", state.final)
                                    )
                                }
                            )
                            GhostButton(text = s.clear, onClick = { stt.start() })
                        }
                    }
                }

                state.error?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = when (key) {
                            "no_match" -> s.speechNoMatch
                            "permission" -> s.speechNeedMic
                            "unavailable" -> s.speechUnavailable
                            else -> s.speechError
                        },
                        danger = true
                    )
                }

                Spacer(Modifier.height(110.dp))
            }
        }
    }
}
