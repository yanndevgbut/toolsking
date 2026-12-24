package com.toolsking.id.feature.imageconvert

import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolsking.id.core.file.ShareUtil
import com.toolsking.id.ui.components.ActionBar
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.DropZone
import com.toolsking.id.ui.components.DropdownField
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.SettingRow
import com.toolsking.id.ui.components.SwapHint
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconCheck
import com.toolsking.id.ui.icons.IconClose
import com.toolsking.id.ui.icons.IconFolder
import com.toolsking.id.ui.icons.IconPhoto
import com.toolsking.id.ui.icons.IconShare
import com.toolsking.id.ui.theme.Danger
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.Success
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

private val MIME_TYPES = arrayOf(
    "image/png",
    "image/jpeg",
    "image/webp",
    "image/bmp",
    "image/heic",
    "image/heif"
)

private val MAX_SIZES = listOf(0, 4096, 2048, 1024)

@Composable
fun ImageConvertScreen(
    onBack: () -> Unit,
    vm: ImageConvertViewModel = viewModel()
) {
    val s = LocalStrings.current
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    val pickImages = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        uris.forEach {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        vm.addUris(uris)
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
                title = s.imgTitle,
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

                DropZone(
                    icon = IconPhoto,
                    title = if (state.items.isEmpty()) {
                        s.pickImages
                    } else {
                        "${state.items.size} ${s.imagesSelected}"
                    },
                    subtitle = s.imgSubtitle,
                    loaded = state.items.isNotEmpty(),
                    preview = state.preview?.asImageBitmap(),
                    onClick = { pickImages.launch(MIME_TYPES) },
                    trailing = if (state.items.isNotEmpty()) ({ SwapHint(s.change) }) else null,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                if (state.items.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    GroupSurface {
                        state.items.forEachIndexed { index, item ->
                            if (index > 0) Divider(modifier = Modifier.padding(start = 14.dp))
                            ItemRow(
                                name = item.info.name,
                                done = item.done,
                                failed = item.failed,
                                onRemove = { vm.remove(index) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(26.dp))

                GroupSurface {
                    SettingRow(label = s.outputFormat) {
                        DropdownField(
                            value = state.format,
                            options = OutFormat.entries,
                            label = { it.label },
                            onSelect = { vm.setFormat(it) }
                        )
                    }

                    if (state.format != OutFormat.PNG) {
                        Divider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    s.quality,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    "${state.quality}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Gold
                                )
                            }
                            Slider(
                                value = state.quality.toFloat(),
                                onValueChange = { vm.setQuality(it.toInt()) },
                                valueRange = 40f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Gold,
                                    activeTrackColor = Gold,
                                    inactiveTrackColor = HairlineStrong
                                )
                            )
                        }
                    }

                    if (state.format == OutFormat.JPG) {
                        Divider()
                        SettingRow(label = s.jpgBackground) {
                            DropdownField(
                                value = state.background,
                                options = listOf(AndroidColor.WHITE, AndroidColor.BLACK),
                                label = { if (it == AndroidColor.WHITE) s.bgWhite else s.bgBlack },
                                onSelect = { vm.setBackground(it) }
                            )
                        }
                    }

                    Divider()
                    SettingRow(label = s.maxSize) {
                        DropdownField(
                            value = state.maxDimension,
                            options = MAX_SIZES,
                            label = { if (it == 0) s.maxSizeOriginal else "$it px" },
                            onSelect = { vm.setMaxDimension(it) }
                        )
                    }
                }

                if (state.format == OutFormat.JPG) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        s.transparencyNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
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

                state.infoKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (key == "DONE") {
                            s.convertDone.format(state.items.count { it.done })
                        } else {
                            s.convertFailed
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (key == "DONE") Success else Danger
                    )
                }

                if (state.produced.isNotEmpty() && !state.running) {
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(
                            text = s.share,
                            icon = IconShare,
                            onClick = {
                                ShareUtil.shareTempFiles(
                                    context,
                                    state.produced,
                                    state.format.mime,
                                    s.share
                                )
                            }
                        )
                        GhostButton(text = s.clear, onClick = vm::clear)
                    }
                }

                Spacer(Modifier.height(110.dp))
            }
        }

        ActionBar(modifier = Modifier.align(Alignment.BottomCenter)) {
            GoldButton(
                text = if (state.running) {
                    "${s.converting} ${state.processed}/${state.total}"
                } else {
                    s.convertAction
                },
                onClick = vm::convert,
                enabled = state.items.isNotEmpty() && !state.running
            )
        }
    }
}

@Composable
private fun ItemRow(
    name: String,
    done: Boolean,
    failed: Boolean,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = if (failed) Danger else TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        when {
            failed -> Text(
                text = "!",
                style = MaterialTheme.typography.labelLarge,
                color = Danger
            )
            done -> Icon(
                IconCheck,
                contentDescription = null,
                tint = Success,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            IconClose,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier
                .size(15.dp)
                .clickableNoIndication(onRemove)
        )
    }
}
