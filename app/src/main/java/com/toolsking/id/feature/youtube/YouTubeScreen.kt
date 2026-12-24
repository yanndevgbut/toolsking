package com.toolsking.id.feature.youtube

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolsking.id.core.file.ShareUtil
import com.toolsking.id.ui.components.ActionBar
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.Notice
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.i18n.Strings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconBolt
import com.toolsking.id.ui.icons.IconFolder
import com.toolsking.id.ui.icons.IconShare
import com.toolsking.id.ui.icons.IconYoutube
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

@Composable
fun YouTubeScreen(
    onBack: () -> Unit,
    vm: YouTubeViewModel = viewModel()
) {
    val s = LocalStrings.current
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    val pickFolder = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            vm.setTree(uri)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = s.ytTitle,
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

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        IconBolt,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(13.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.ytOnlineNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Spacer(Modifier.height(14.dp))

                YtUrlField(
                    value = state.url,
                    hint = s.ytHint,
                    onValueChange = vm::setUrl,
                    onGo = vm::fetch
                )

                if (state.fetching) {
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = Gold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = s.ytFetching,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }

                state.errorKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = if (key == "URL") s.ytErrUrl else s.ytErrFetch,
                        danger = true
                    )
                }

                state.result?.let { result ->
                    Spacer(Modifier.height(24.dp))
                    SectionLabel(s.results)
                    GroupSurface {
                        state.cover?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                            )
                            Divider()
                        }
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = result.title.ifBlank { s.ytTitle },
                                style = MaterialTheme.typography.titleMedium,
                                color = Gold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (result.author.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = result.author,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = buildString {
                                    if (result.durationSec > 0) {
                                        append(fmtDuration(result.durationSec))
                                    }
                                    if (result.viewCount > 0) {
                                        if (isNotEmpty()) append(" · ")
                                        append(s.ytViews.format(fmtCount(result.viewCount)))
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        result.formats.forEach { format ->
                            Divider()
                            YtFormatRow(
                                label = formatLabel(format, s),
                                detail = buildString {
                                    append(format.ext.uppercase())
                                    format.sizeBytes?.let { append(" · ${fmtSize(it)}") }
                                },
                                busy = state.downloadingItag == format.itag,
                                enabled = state.downloadingItag == null,
                                actionLabel = if (state.downloadingItag == format.itag) {
                                    s.ytDownloading
                                } else {
                                    s.ytDownload
                                },
                                onClick = { vm.download(format) }
                            )
                        }
                    }
                }

                state.infoKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = if (key == "DONE") {
                            s.ytDone.format(state.savedName.orEmpty())
                        } else {
                            s.ytFail
                        },
                        danger = key != "DONE"
                    )
                }

                val shareFile = state.shareFile
                if (shareFile != null && state.downloadingItag == null) {
                    Spacer(Modifier.height(22.dp))
                    SectionLabel(s.preview)
                    val isAudio = shareFile.extension.equals("m4a", true)
                    if (!isAudio) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black)
                                .border(1.dp, Hairline, RoundedCornerShape(14.dp))
                        ) {
                            key(shareFile.absolutePath) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            val controller = MediaController(ctx)
                                            controller.setAnchorView(this)
                                            setMediaController(controller)
                                            setVideoPath(shareFile.absolutePath)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(
                            text = s.share,
                            icon = IconShare,
                            onClick = {
                                val mime = if (isAudio) "audio/mp4" else "video/mp4"
                                ShareUtil.shareTempFiles(
                                    context,
                                    listOf(shareFile),
                                    mime,
                                    s.share
                                )
                            }
                        )
                        GhostButton(text = s.clear, onClick = vm::clear)
                    }
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(s.saveTo)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(InkSoft)
                        .border(1.dp, Hairline, RoundedCornerShape(12.dp))
                        .clickableNoIndication { pickFolder.launch(null) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        IconFolder,
                        contentDescription = null,
                        tint = if (state.treeUri != null) Gold else TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = state.treeUri?.lastPathSegment?.substringAfterLast(':')
                            ?: s.chooseFolder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.treeUri != null) TextPrimary else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = s.change,
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold
                    )
                }

                Spacer(Modifier.height(110.dp))
            }
        }

        ActionBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            GoldButton(
                text = if (state.fetching) s.ytFetching else s.ytFetch,
                onClick = vm::fetch,
                enabled = state.url.isNotBlank() && !state.fetching,
                icon = IconYoutube
            )
        }
    }
}

@Composable
private fun YtUrlField(
    value: String,
    hint: String,
    onValueChange: (String) -> Unit,
    onGo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Ink)
            .border(
                1.dp,
                if (value.isBlank()) Hairline else Gold.copy(alpha = 0.4f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            IconYoutube,
            contentDescription = null,
            tint = if (value.isBlank()) TextMuted else Gold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
            cursorBrush = SolidColor(Gold),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go
            ),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            modifier = Modifier.weight(1f)
        ) { inner ->
            if (value.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted
                )
            }
            inner()
        }
    }
}

@Composable
private fun YtFormatRow(
    label: String,
    detail: String,
    busy: Boolean,
    enabled: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (enabled) Modifier.clickableNoIndication(onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        Spacer(Modifier.width(12.dp))
        if (busy) {
            CircularProgressIndicator(
                color = Gold,
                strokeWidth = 2.dp,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled || busy) Gold else TextMuted
        )
    }
}

private fun formatLabel(format: YtFormat, s: Strings): String = when (format.kind) {
    "muxed" -> "${s.ytKindMuxed} · ${format.detail}"
    "video" -> "${s.ytKindVideo} · ${format.detail}"
    else -> s.ytKindAudio
}

private fun fmtDuration(sec: Int): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val r = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, r) else "%d:%02d".format(m, r)
}

private fun fmtCount(n: Long): String = when {
    n >= 1_000_000_000 -> "%.1fB".format(n / 1_000_000_000.0)
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000.0)
    n >= 1_000 -> "%.1fK".format(n / 1_000.0)
    else -> n.toString()
}

private fun fmtSize(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.2f GB".format(bytes / 1_000_000_000.0)
    bytes >= 1_000_000 -> "%.1f MB".format(bytes / 1_000_000.0)
    bytes >= 1_000 -> "%.0f KB".format(bytes / 1_000.0)
    else -> "$bytes B"
}
