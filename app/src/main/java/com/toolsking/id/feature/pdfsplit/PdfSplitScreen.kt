package com.toolsking.id.feature.pdfsplit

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.toolsking.id.core.file.FileInfo
import com.toolsking.id.core.file.ShareUtil
import com.toolsking.id.ui.components.ActionBar
import com.toolsking.id.ui.components.DropZone
import com.toolsking.id.ui.components.DropdownField
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.Notice
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.SelectField
import com.toolsking.id.ui.components.SettingRow
import com.toolsking.id.ui.components.SwapHint
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.i18n.Strings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconDocument
import com.toolsking.id.ui.icons.IconFolder
import com.toolsking.id.ui.icons.IconShare
import com.toolsking.id.ui.theme.Danger
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.Success
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/** Flat list of the three split strategies, so a dropdown can enumerate them. */
private enum class SplitKind {
    EACH, RANGE, EVERY_N;

    fun label(s: Strings): String = when (this) {
        EACH -> s.modeEachPage
        RANGE -> s.modeRange
        EVERY_N -> s.modeEveryN
    }
}

private val SplitMode.kind: SplitKind
    get() = when (this) {
        is SplitMode.Range -> SplitKind.RANGE
        is SplitMode.EveryN -> SplitKind.EVERY_N
        else -> SplitKind.EACH
    }

@Composable
fun PdfSplitScreen(
    onBack: () -> Unit,
    vm: PdfSplitViewModel = viewModel()
) {
    val s = LocalStrings.current
    val state by vm.state.collectAsState()
    val context = LocalContext.current

    val pickPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            vm.selectFile(uri)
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
                title = s.pdfTitle,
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
                    icon = IconDocument,
                    title = state.file?.name ?: s.pickPdf,
                    subtitle = state.file?.let { "${it.readableSize} · ${state.pageCount} ${s.pages}" }
                        ?: s.pdfSubtitle,
                    loaded = state.file != null,
                    preview = state.preview?.asImageBitmap(),
                    previewFit = true,
                    onClick = { pickPdf.launch(arrayOf("application/pdf")) },
                    trailing = if (state.file != null) ({ SwapHint(s.change) }) else null,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(Modifier.height(26.dp))

                SectionLabel(s.splitMode)
                GroupSurface {
                    Box(modifier = Modifier.padding(14.dp)) {
                        SelectField(
                            selected = state.mode.kind,
                            options = SplitKind.entries,
                            label = { it.label(s) },
                            onSelect = { kind ->
                                vm.setMode(
                                    when (kind) {
                                        SplitKind.EACH -> SplitMode.EachPage
                                        SplitKind.RANGE -> SplitMode.Range(state.rangeSpec)
                                        SplitKind.EVERY_N -> SplitMode.EveryN
                                    }
                                )
                            },
                            placeholder = s.splitMode
                        )
                    }

                    when (state.mode) {
                        is SplitMode.Range -> {
                            androidx.compose.material3.HorizontalDivider(color = Hairline)
                            Box(modifier = Modifier.padding(14.dp)) {
                                DarkField(
                                    value = state.rangeSpec,
                                    onValueChange = {
                                        vm.setRange(it)
                                        vm.setMode(SplitMode.Range(it))
                                    },
                                    label = s.modeRangeHint
                                )
                            }
                        }

                        is SplitMode.EveryN -> {
                            androidx.compose.material3.HorizontalDivider(color = Hairline)
                            Box(modifier = Modifier.padding(14.dp)) {
                                DarkField(
                                    value = state.everyN,
                                    onValueChange = vm::setEveryN,
                                    label = s.everyNLabel,
                                    numeric = true
                                )
                            }
                        }

                        else -> Unit
                    }
                }

                Spacer(Modifier.height(26.dp))

                SectionLabel(s.saveTo)
                FolderRow(
                    label = state.treeUri?.lastPathSegment?.substringAfterLast(':')
                        ?: s.chooseFolder,
                    picked = state.treeUri != null,
                    onChange = s.change,
                    onPick = { pickFolder.launch(null) }
                )

                state.errorKey?.let { key ->
                    Spacer(Modifier.height(16.dp))
                    Notice(
                        text = when (key) {
                            "ENCRYPTED" -> s.errEncrypted
                            "RANGE" -> s.errRange
                            else -> s.errCorrupt
                        },
                        danger = true
                    )
                }

                if (state.outputs.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    SectionLabel(s.results)
                    GroupSurface {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.splitDone.format(state.outputs.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = state.outputs.take(2)
                                        .joinToString(", ") { it.displayName },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GhostButton(
                                text = s.share,
                                icon = IconShare,
                                onClick = {
                                    val dir = java.io.File(context.cacheDir, "split")
                                        .apply { mkdirs() }
                                    val files = state.outputs.map { out ->
                                        java.io.File(dir, out.displayName)
                                            .apply { writeBytes(out.bytes) }
                                    }
                                    ShareUtil.shareTempFiles(
                                        context,
                                        files,
                                        "application/pdf",
                                        s.share
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(110.dp))
            }
        }

        ActionBar(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            GoldButton(
                text = if (state.running) {
                    "${s.splitting} ${state.progress}/${state.progressTotal}"
                } else {
                    s.splitAction
                },
                onClick = vm::split,
                enabled = state.file != null && !state.running
            )
        }
    }
}

@Composable
private fun FolderRow(
    label: String,
    picked: Boolean,
    onChange: String,
    onPick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(InkSoft)
            .border(1.dp, Hairline, RoundedCornerShape(12.dp))
            .clickableNoIndication(onPick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            IconFolder,
            contentDescription = null,
            tint = if (picked) Gold else TextMuted,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (picked) TextPrimary else TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = onChange,
            style = MaterialTheme.typography.labelMedium,
            color = Gold
        )
    }
}

@Composable
private fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    numeric: Boolean = false
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold,
                unfocusedBorderColor = HairlineStrong,
                cursorColor = Gold,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = Ink.copy(alpha = 0.4f),
                unfocusedContainerColor = Ink.copy(alpha = 0.4f)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
