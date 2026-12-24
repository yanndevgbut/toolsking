package com.toolsking.id.feature.upscale

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolsking.id.core.file.FileMeta
import com.toolsking.id.core.file.ShareUtil
import com.toolsking.id.ui.components.ActionBar
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.DropZone
import com.toolsking.id.ui.components.DropdownField
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.Notice
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.SettingRow
import com.toolsking.id.ui.components.SwapHint
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconFolder
import com.toolsking.id.ui.icons.IconPhoto
import com.toolsking.id.ui.icons.IconShare
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

private val PICK_TYPES = arrayOf("image/png", "image/jpeg", "image/webp", "image/bmp", "image/heic")

@Composable
fun UpscaleScreen(
    onBack: () -> Unit,
    vm: UpscaleViewModel = viewModel()
) {
    val s = LocalStrings.current
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val meta = FileMeta.read(context, uri)
            vm.pick(uri, meta.name, meta.size)
        }
    }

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
                title = s.hdTitle,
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

                val src = state.source
                DropZone(
                    icon = IconPhoto,
                    title = if (state.sourceName.isBlank()) s.hdPick else state.sourceName,
                    subtitle = if (src != null) {
                        "${src.width}×${src.height} · ${formatSize(state.sourceBytes)}"
                    } else {
                        s.hdSubtitle
                    },
                    loaded = src != null,
                    preview = if (state.result == null) src?.asImageBitmap() else null,
                    onClick = { pickImage.launch(PICK_TYPES) },
                    trailing = if (src != null) ({ SwapHint(s.change) }) else null,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                state.errorKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(text = s.hdErrDecode, danger = true)
                }

                Spacer(Modifier.height(26.dp))

                GroupSurface {
                    SettingRow(label = s.hdFactor) {
                        DropdownField(
                            value = state.factor,
                            options = ScaleFactor.entries,
                            label = { it.label },
                            onSelect = { vm.setFactor(it) }
                        )
                    }
                    Divider()
                    SettingRow(label = s.hdFilter) {
                        DropdownField(
                            value = state.filter,
                            options = UpscaleFilter.entries,
                            label = { it.label },
                            onSelect = { vm.setFilter(it) }
                        )
                    }
                }

                val src2 = state.source
                if (src2 != null) {
                    Spacer(Modifier.height(10.dp))
                    val (ow, oh) = ImageUpscaler.outputSize(src2.width, src2.height, state.factor)
                    Text(
                        text = s.hdOutputSize.format("$ow×$oh"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }

                state.infoKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = if (key == "DONE") {
                            s.hdDone.format(state.resultName)
                        } else {
                            s.hdFail
                        },
                        danger = key != "DONE"
                    )
                }

                state.result?.let { result ->
                    Spacer(Modifier.height(22.dp))
                    SectionLabel(s.preview)
                    val srcBmp = state.source
                    if (srcBmp != null) {
                        CompareSlider(
                            after = result,
                            beforeLabel = s.hdBefore,
                            afterLabel = s.hdAfter,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(
                            text = s.share,
                            icon = IconShare,
                            onClick = {
                                ShareUtil.shareTempFiles(
                                    context,
                                    listOf(java.io.File(context.cacheDir, "upscaled/${state.resultName}")),
                                    "image/jpeg",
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
                text = if (state.running) s.hdRunning else s.hdAction,
                onClick = vm::run,
                enabled = state.sourceUri != null && !state.running
            )
        }
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> "%.1f MB".format(bytes / 1_048_576f)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024f)
    else -> "$bytes B"
}

@Composable
private fun CompareSlider(
    after: android.graphics.Bitmap,
    beforeLabel: String,
    afterLabel: String,
    modifier: Modifier = Modifier
) {
    var fraction by remember { mutableStateOf(0.5f) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(240.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(InkSoft)
            .border(1.dp, Hairline, RoundedCornerShape(14.dp))
    ) {
        val w = maxWidth
        val h = maxHeight
        val wPx = with(density) { w.toPx() }

        // After image fills the whole frame.
        Image(
            bitmap = after.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
        // Same photo, same pixel size, blurred to simulate the "before" quality.
        val beforeBmp = remember(after) {
            val small = android.graphics.Bitmap.createScaledBitmap(
                after,
                (after.width / 4).coerceAtLeast(1),
                (after.height / 4).coerceAtLeast(1),
                true
            )
            android.graphics.Bitmap.createScaledBitmap(small, after.width, after.height, true)
        }
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(w * fraction)
                .clipToBounds()
        ) {
            Image(
                bitmap = beforeBmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .requiredWidth(w)
                    .requiredHeight(h)
                    .padding(8.dp)
            )
        }

        // Divider + handle.
        Box(
            modifier = Modifier
                .offset(x = w * fraction - 1.dp)
                .fillMaxHeight()
                .width(2.dp)
                .background(Gold)
        )
        Box(
            modifier = Modifier
                .offset(x = w * fraction - 15.dp, y = h / 2 - 15.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(Gold),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "⇄",
                style = MaterialTheme.typography.labelMedium,
                color = androidx.compose.ui.graphics.Color.Black
            )
        }

        // Labels.
        Text(
            text = beforeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Text(
            text = afterLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )

        // Drag anywhere horizontally to move the divider.
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(wPx) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        fraction = (fraction + dragAmount / wPx).coerceIn(0f, 1f)
                    }
                }
        )
    }
}
