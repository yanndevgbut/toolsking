package com.toolsking.id.ui.home

import androidx.compose.ui.graphics.vector.ImageVector
import com.toolsking.id.ui.i18n.Strings
import com.toolsking.id.ui.icons.IconDocument
import com.toolsking.id.ui.icons.IconInstagram
import com.toolsking.id.ui.icons.IconNotes
import com.toolsking.id.ui.icons.IconPhoto
import com.toolsking.id.ui.icons.IconCalculator
import com.toolsking.id.ui.icons.IconTimer
import com.toolsking.id.ui.icons.IconMic
import com.toolsking.id.ui.icons.IconTikTok
import com.toolsking.id.ui.icons.IconUpscale
import com.toolsking.id.ui.icons.IconWhatsappDeleted
import com.toolsking.id.ui.icons.IconYoutube

/** One tool = one entry. Adding a tool means adding an entry and a feature package. */
data class ToolSpec(
    val id: String,
    val title: (Strings) -> String,
    val subtitle: (Strings) -> String,
    val icon: ImageVector,
    val available: Boolean = true,
    /** True when the tool sends data off the device. Drives the ONLINE badge on the card. */
    val online: Boolean = false,
    /** Extra search terms so "split", "pecah", "jpg" all find the right card. */
    val keywords: List<String> = emptyList()
)

val ToolCatalog: List<ToolSpec> = listOf(
    ToolSpec(
        id = "pdf_split",
        title = { it.pdfTitle },
        subtitle = { it.pdfSubtitle },
        icon = IconDocument,
        keywords = listOf("pdf", "split", "pecah", "pisah", "page", "halaman", "potong")
    ),
    ToolSpec(
        id = "image_convert",
        title = { it.imgTitle },
        subtitle = { it.imgSubtitle },
        icon = IconPhoto,
        keywords = listOf(
            "image", "gambar", "foto", "convert", "konversi", "jpg", "jpeg",
            "png", "webp", "bmp", "heic", "kompres", "compress"
        )
    ),
    ToolSpec(
        id = "tiktok",
        title = { it.tiktokTitle },
        subtitle = { it.tiktokSubtitle },
        icon = IconTikTok,
        online = true,
        keywords = listOf(
            "tiktok", "download", "downloader", "unduh", "video", "audio", "mp3",
            "watermark", "online", "musik", "music"
        )
    ),
    ToolSpec(
        id = "instagram",
        title = { it.igTitle },
        subtitle = { it.igSubtitle },
        icon = IconInstagram,
        online = true,
        keywords = listOf(
            "instagram", "ig", "download", "downloader", "unduh", "reel", "video",
            "foto", "photo", "carousel", "online", "story"
        )
    ),
    ToolSpec(
        id = "upscale",
        title = { it.hdTitle },
        subtitle = { it.hdSubtitle },
        icon = IconUpscale,
        keywords = listOf(
            "hd", "upscale", "perbesar", "enlarge", "resize", "kualitas",
            "quality", "lanczos", "2x", "4x", "offline", "foto", "photo"
        )
    ),
    ToolSpec(
        id = "youtube",
        title = { it.ytTitle },
        subtitle = { it.ytSubtitle },
        icon = IconYoutube,
        online = true,
        keywords = listOf(
            "youtube", "yt", "download", "downloader", "unduh", "video", "shorts",
            "audio", "m4a", "mp3", "online", "musik", "music"
        )
    ),
    ToolSpec(
        id = "wa_deleted",
        title = { it.waTitle },
        subtitle = { it.waSubtitle },
        icon = IconWhatsappDeleted,
        keywords = listOf(
            "whatsapp", "wa", "hapus", "deleted", "edit", "diedit", "notifikasi",
            "notification", "chat", "pesan", "message", "offline"
        )
    ),
    ToolSpec(
        id = "notes",
        title = { it.notesTitle },
        subtitle = { it.notesSubtitle },
        icon = IconNotes,
        keywords = listOf(
            "catatan", "note", "notes", "tulis", "write", "memo", "font",
            "latar", "background", "crud", "offline"
        )
    ),
    ToolSpec(
        id = "calculator",
        title = { it.calcTitle },
        subtitle = { it.calcSubtitle },
        icon = IconCalculator,
        keywords = listOf(
            "kalkulator", "calculator", "hitung", "calc", "persen", "percent",
            "kurung", "parenthesis", "offline"
        )
    ),
    ToolSpec(
        id = "timer",
        title = { it.timerTitle },
        subtitle = { it.timerSubtitle },
        icon = IconTimer,
        keywords = listOf(
            "timer", "hitung mundur", "countdown", "alarm", "waktu", "stopwatch",
            "preset", "offline"
        )
    ),
    ToolSpec(
        id = "speech",
        title = { it.speechTitle },
        subtitle = { it.speechSubtitle },
        icon = IconMic,
        keywords = listOf(
            "speech", "text", "teks", "suara", "voice", "mic", "rekam", "record",
            "dictate", "transcribe", "offline"
        )
    )
)

/**
 * Live filter shared by the grid and the search popup, so both agree on what
 * counts as a match. Empty query returns the whole catalog.
 */
fun filterTools(strings: Strings, query: String): List<ToolSpec> {
    val q = query.trim()
    if (q.isEmpty()) return ToolCatalog
    return ToolCatalog.filter { spec ->
        spec.title(strings).contains(q, ignoreCase = true) ||
            spec.subtitle(strings).contains(q, ignoreCase = true) ||
            spec.keywords.any { it.contains(q, ignoreCase = true) }
    }
}
