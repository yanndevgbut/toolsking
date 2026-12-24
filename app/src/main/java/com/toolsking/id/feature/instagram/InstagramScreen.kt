package com.toolsking.id.feature.instagram

import android.graphics.BitmapFactory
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconBolt
import com.toolsking.id.ui.icons.IconFolder
import com.toolsking.id.ui.icons.IconInstagram
import com.toolsking.id.ui.icons.IconShare
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

@Composable
fun InstagramScreen(
    onBack: () -> Unit,
    vm: InstagramViewModel = viewModel()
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
                title = s.igTitle,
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
                        text = s.igOnlineNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Spacer(Modifier.height(14.dp))

                UrlField(
                    value = state.url,
                    hint = s.igHint,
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
                            text = s.igFetching,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }

                state.errorKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = if (key == "URL") s.igErrUrl else s.igErrFetch,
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
                                text = if (result.author.isNotBlank()) {
                                    "@${result.author}"
                                } else {
                                    s.igTitle
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = Gold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (result.caption.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = result.caption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        result.downloads.forEach { media ->
                            Divider()
                            MediaRow(
                                label = if (media.type == "video") s.igVideo else s.igPhoto,
                                index = media.index,
                                carousel = result.downloads.size > 1,
                                ext = if (media.type == "video") "MP4" else "JPG",
                                busy = state.downloadingIndex == media.index,
                                enabled = state.downloadingIndex == null,
                                actionLabel = if (state.downloadingIndex == media.index) {
                                    s.igDownloading
                                } else {
                                    s.igDownload
                                },
                                onClick = { vm.download(media) }
                            )
                        }
                    }
                }

                state.infoKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = if (key == "DONE") {
                            s.igDone.format(state.savedName.orEmpty())
                        } else {
                            s.igFail
                        },
                        danger = key != "DONE"
                    )
                }

                val shareFile = state.shareFile
                if (shareFile != null && state.downloadingIndex == null) {
                    Spacer(Modifier.height(22.dp))
                    SectionLabel(s.preview)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black)
                            .border(1.dp, Hairline, RoundedCornerShape(14.dp))
                    ) {
                        if (shareFile.extension.equals("mp4", true)) {
                            val path = shareFile.absolutePath
                            androidx.compose.runtime.key(path) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            val controller = MediaController(ctx)
                                            controller.setAnchorView(this)
                                            setMediaController(controller)
                                            setVideoPath(path)
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            val bmp = BitmapFactory.decodeFile(shareFile.absolutePath)
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(
                            text = s.share,
                            icon = IconShare,
                            onClick = {
                                val mime = if (shareFile.extension.equals("mp4", true)) {
                                    "video/mp4"
                                } else {
                                    "image/jpeg"
                                }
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
                text = if (state.fetching) s.igFetching else s.igFetch,
                onClick = vm::fetch,
                enabled = state.url.isNotBlank() && !state.fetching,
                icon = IconInstagram
            )
        }
    }
}

@Composable
private fun UrlField(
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
            IconInstagram,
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
private fun MediaRow(
    label: String,
    index: Int,
    carousel: Boolean,
    ext: String,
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
                text = if (carousel) "$label ${index + 1}" else label,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = ext,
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
