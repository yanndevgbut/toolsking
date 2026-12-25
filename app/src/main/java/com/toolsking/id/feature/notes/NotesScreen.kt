package com.toolsking.id.feature.notes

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.toolsking.id.ui.components.BasicField
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.GhostButton
import com.toolsking.id.ui.components.GoldButton
import com.toolsking.id.ui.components.ScreenColumn
import com.toolsking.id.ui.components.ScreenHeader
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBack
import com.toolsking.id.ui.icons.IconClose
import com.toolsking.id.ui.icons.IconNotes
import com.toolsking.id.ui.icons.IconPlus
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/** Per-theme editor colours: background + primary text + muted text. */
private data class NoteTheme(val bg: Color, val fg: Color, val muted: Color)

private fun themeFor(bg: NoteBg) = when (bg) {
    NoteBg.DARK -> NoteTheme(Color(0xFF14161A), Color(0xFFF4F2ED), Color(0xFF9A9AA4))
    NoteBg.LIGHT -> NoteTheme(Color(0xFFECE9E2), Color(0xFF1C1C1E), Color(0xFF6B6B70))
    NoteBg.SEPIA -> NoteTheme(Color(0xFFE8DDC8), Color(0xFF3B2F1E), Color(0xFF7A6A4F))
    NoteBg.OCEAN -> NoteTheme(Color(0xFF12232E), Color(0xFFDCEAF2), Color(0xFF7C9BAB))
}

private fun fontFamilyFor(font: NoteFont) = when (font) {
    NoteFont.DEFAULT -> FontFamily.SansSerif
    NoteFont.SERIF -> FontFamily.Serif
    NoteFont.MONO -> FontFamily.Monospace
    NoteFont.CURSIVE -> FontFamily.Cursive
}

@Composable
fun NotesScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val notes by NoteStore.notes.collectAsState()
    // null = list view, non-null = editor for that id (or a new note when id == null)
    var editing by remember { mutableStateOf<Long?>(null) }
    var editorOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(
                title = s.notesTitle,
                eyebrow = s.toolsLabel,
                onBack = {
                    if (editorOpen) {
                        editorOpen = false
                    } else {
                        onBack()
                    }
                },
                backIcon = if (editorOpen) IconBack else IconBack
            )

            if (editorOpen) {
                NoteEditor(
                    noteId = editing,
                    onClose = { editorOpen = false }
                )
            } else {
                ScreenColumn(modifier = Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(20.dp))

                    GoldButton(
                        text = s.notesNew,
                        icon = IconPlus,
                        onClick = {
                            editing = null
                            editorOpen = true
                        }
                    )

                    Spacer(Modifier.height(20.dp))

                    SectionLabel(s.notesTitle)
                    if (notes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(InkSoft)
                                .border(1.dp, Hairline, RoundedCornerShape(16.dp))
                                .padding(vertical = 30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = s.notesEmpty,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(notes, key = { it.id }) { note ->
                                NoteCard(
                                    note = note,
                                    onClick = {
                                        editing = note.id
                                        editorOpen = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit) {
    val s = LocalStrings.current
    val theme = themeFor(note.bg)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.bg)
            .border(1.dp, HairlineStrong, RoundedCornerShape(14.dp))
            .clickableNoIndication(onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = note.title.ifBlank { s.notesUntitled },
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = fontFamilyFor(note.font)
            ),
            color = theme.fg,
            maxLines = 1
        )
        if (note.body.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = note.body,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = fontFamilyFor(note.font)
                ),
                color = theme.muted,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun NoteEditor(noteId: Long?, onClose: () -> Unit) {
    val s = LocalStrings.current
    val existing = noteId?.let { id -> NoteStore.notes.value.firstOrNull { it.id == id } }

    var title by remember(noteId) {
        mutableStateOf(TextFieldValue(existing?.title ?: ""))
    }
    var body by remember(noteId) {
        mutableStateOf(TextFieldValue(existing?.body ?: ""))
    }
    var font by remember(noteId) { mutableStateOf(existing?.font ?: NoteFont.DEFAULT) }
    var bg by remember(noteId) { mutableStateOf(existing?.bg ?: NoteBg.DARK) }

    val theme = themeFor(bg)
    val family = fontFamilyFor(font)

    ScreenColumn(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(theme.bg)
                .border(1.dp, HairlineStrong, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            BasicField(
                value = title,
                onValueChange = { title = it },
                hint = s.notesTitleHint,
                textStyle = TextStyle(
                    fontFamily = family,
                    fontSize = 18.sp,
                    color = theme.fg
                ),
                hintColor = theme.muted,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Divider()
            Spacer(Modifier.height(10.dp))
            BasicField(
                value = body,
                onValueChange = { body = it },
                hint = s.notesBodyHint,
                textStyle = TextStyle(
                    fontFamily = family,
                    fontSize = 15.sp,
                    color = theme.fg
                ),
                hintColor = theme.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        SectionLabel(s.notesFont)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteFont.entries.forEach { f ->
                Chip(
                    text = when (f) {
                        NoteFont.DEFAULT -> s.fontDefault
                        NoteFont.SERIF -> s.fontSerif
                        NoteFont.MONO -> s.fontMono
                        NoteFont.CURSIVE -> s.fontCursive
                    },
                    selected = font == f,
                    fontFamily = fontFamilyFor(f),
                    onClick = { font = f }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionLabel(s.notesBg)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteBg.entries.forEach { b ->
                val t = themeFor(b)
                Chip(
                    text = when (b) {
                        NoteBg.DARK -> s.bgDark
                        NoteBg.LIGHT -> s.bgLight
                        NoteBg.SEPIA -> s.bgSepia
                        NoteBg.OCEAN -> s.bgOcean
                    },
                    selected = bg == b,
                    swatch = t.bg,
                    onClick = { bg = b }
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            GhostButton(
                text = s.notesCancel,
                onClick = onClose,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            GoldButton(
                text = s.notesSave,
                onClick = {
                    NoteStore.upsert(noteId, title.text, body.text, font, bg)
                    onClose()
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (noteId != null) {
            Spacer(Modifier.height(10.dp))
            GhostButton(
                text = s.notesDelete,
                icon = IconClose,
                onClick = {
                    NoteStore.remove(noteId)
                    onClose()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    fontFamily: FontFamily? = null,
    swatch: Color? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Gold else InkSoft)
            .border(
                1.dp,
                if (selected) Gold else HairlineStrong,
                RoundedCornerShape(10.dp)
            )
            .clickableNoIndication(onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(swatch)
                    .border(1.dp, HairlineStrong, RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = fontFamily ?: FontFamily.SansSerif
            ),
            color = if (selected) Ink else TextPrimary
        )
    }
}
