package com.toolsking.id.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Hand-rolled icon set. Keeping the paths here avoids pulling material-icons-extended
 * (~2 MB) for half a dozen glyphs. Path data goes through Compose's own
 * [addPathNodes] parser instead of a bespoke one, so a bad string fails loudly at build
 * time rather than crashing while a screen composes.
 */
private fun icon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.White)
        )
    }.build()

/** Stroke variant for outline glyphs (YouTube play button, chat bubbles). */
private fun outline(name: String, pathData: String, stroke: Float = 1.8f): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.White),
            strokeLineWidth = stroke,
            pathFillType = PathFillType.NonZero
        )
    }.build()

val IconDocument: ImageVector by lazy {
    icon(
        "Document",
        "M14 2 H6 C4.9 2 4 2.9 4 4 L4 20 C4 21.1 4.9 22 6 22 H18 C19.1 22 20 21.1 20 20 " +
            "V8 Z M13 9 V3.5 L18.5 9 Z"
    )
}

val IconPhoto: ImageVector by lazy {
    icon(
        "Photo",
        "M21 19 V5 C21 3.9 20.1 3 19 3 H5 C3.9 3 3 3.9 3 5 V19 C3 20.1 3.9 21 5 21 H19 " +
            "C20.1 21 21 20.1 21 19 Z M8.5 13.5 L11 16.5 L14.5 12 L19 18 H5 Z"
    )
}

val IconHome: ImageVector by lazy {
    icon("Home", "M10 20 V14 H14 V20 H19 V12 H22 L12 3 L2 12 H5 V20 Z")
}

val IconSettings: ImageVector by lazy {
    icon(
        "Settings",
        "M12 15.5 C10.07 15.5 8.5 13.93 8.5 12 C8.5 10.07 10.07 8.5 12 8.5 " +
            "C13.93 8.5 15.5 10.07 15.5 12 C15.5 13.93 13.93 15.5 12 15.5 Z " +
            "M19.4 13 C19.44 12.67 19.46 12.34 19.46 12 C19.46 11.66 19.44 11.33 19.4 11 " +
            "L21.3 9.5 L19.4 6.5 L17.2 7.4 C16.7 7.02 16.14 6.72 15.53 6.5 L15.2 4 L12.8 4 " +
            "L12.47 6.5 C11.86 6.72 11.3 7.02 10.8 7.4 L8.6 6.5 L6.7 9.5 L8.6 11 " +
            "C8.56 11.33 8.54 11.66 8.54 12 C8.54 12.34 8.56 12.67 8.6 13 L6.7 14.5 L8.6 17.5 " +
            "L10.8 16.6 C11.3 16.98 11.86 17.28 12.47 17.5 L12.8 20 L15.2 20 L15.53 17.5 " +
            "C16.14 17.28 16.7 16.98 17.2 16.6 L19.4 17.5 L21.3 14.5 Z"
    )
}

val IconBack: ImageVector by lazy {
    icon("Back", "M20 11 H7.83 L13.42 5.41 L12 4 L4 12 L12 20 L13.41 18.59 L7.83 13 H20 Z")
}

val IconClose: ImageVector by lazy {
    icon(
        "Close",
        "M19 6.41 L17.59 5 L12 10.59 L6.41 5 L5 6.41 L10.59 12 L5 17.59 L6.41 19 " +
            "L12 13.41 L17.59 19 L19 17.59 L13.41 12 Z"
    )
}

val IconShare: ImageVector by lazy {
    icon(
        "Share",
        "M18 16.08 C17.24 16.08 16.56 16.38 16.04 16.85 L8.91 12.7 C8.96 12.47 9 12.24 9 12 " +
            "C9 11.76 8.96 11.53 8.91 11.3 L15.96 7.19 C16.5 7.69 17.21 8 18 8 " +
            "C19.66 8 21 6.66 21 5 C21 3.34 19.66 2 18 2 C16.34 2 15 3.34 15 5 " +
            "C15 5.24 15.04 5.47 15.09 5.7 L8.04 9.81 C7.5 9.31 6.79 9 6 9 " +
            "C4.34 9 3 10.34 3 12 C3 13.66 4.34 15 6 15 C6.79 15 7.5 14.69 8.04 14.19 " +
            "L15.16 18.35 C15.11 18.56 15.08 18.78 15.08 19 C15.08 20.61 16.39 21.92 18 21.92 " +
            "C19.61 21.92 20.92 20.61 20.92 19 C20.92 17.39 19.61 16.08 18 16.08 Z"
    )
}

val IconFolder: ImageVector by lazy {
    icon(
        "Folder",
        "M10 4 H4 C2.9 4 2.01 4.9 2.01 6 L2 18 C2 19.1 2.9 20 4 20 H20 C21.1 20 22 19.1 22 18 " +
            "V8 C22 6.9 21.1 6 20 6 H12 Z"
    )
}

val IconCheck: ImageVector by lazy {
    icon("Check", "M9 16.17 L4.83 12 L3.41 13.41 L9 19 L21 7 L19.59 5.59 Z")
}

val IconChevron: ImageVector by lazy {
    icon("Chevron", "M9 6 L15 12 L9 18 L9 15.6 L12.6 12 L9 8.4 Z")
}

val IconShield: ImageVector by lazy {
    icon(
        "Shield",
        "M12 2 L4 5.5 V11 C4 16.2 7.4 20.9 12 22 C16.6 20.9 20 16.2 20 11 V5.5 Z " +
            "M10.6 15.6 L7.8 12.8 L9.2 11.4 L10.6 12.8 L14.8 8.6 L16.2 10 Z"
    )
}

val IconBolt: ImageVector by lazy {
    icon("Bolt", "M13 2 L4 14 H10.5 L9.5 22 L20 9 H13.2 Z")
}

val IconTikTok: ImageVector by lazy {
    icon(
        "TikTok",
        "M12.5 2 H15.6 C15.9 4.6 17.5 6.6 20.2 7.1 V10.1 C18.4 10.05 16.8 9.5 15.5 8.6 V15.6 " +
            "C15.5 18.85 12.95 21.5 9.7 21.5 C6.45 21.5 3.9 18.85 3.9 15.6 C3.9 12.35 6.45 9.8 9.7 9.8 " +
            "C10.15 9.8 10.6 9.85 11 9.95 V13.1 C10.6 12.95 10.15 12.9 9.7 12.9 " +
            "C8.2 12.9 7 14.1 7 15.6 C7 17.1 8.2 18.3 9.7 18.3 C11.2 18.3 12.5 17.1 12.5 15.6 Z"
    )
}

val IconDownload: ImageVector by lazy {
    icon("Download", "M11 3 H13 V11 H16 L12 15 L8 11 H11 Z M5 18 H19 V20 H5 Z")
}

val IconSearch: ImageVector by lazy {
    icon(
        "Search",
        "M15.5 14 H14.71 L14.43 13.73 C15.41 12.59 16 11.11 16 9.5 " +
            "C16 5.91 13.09 3 9.5 3 C5.91 3 3 5.91 3 9.5 C3 13.09 5.91 16 9.5 16 " +
            "C11.11 16 12.59 15.41 13.73 14.43 L14 14.71 V15.5 L19 20.49 L20.49 19 Z " +
            "M9.5 14 C7.01 14 5 11.99 5 9.5 C5 7.01 7.01 5 9.5 5 C11.99 5 14 7.01 14 9.5 " +
            "C14 11.99 11.99 14 9.5 14 Z"
    )
}

val IconInstagram: ImageVector by lazy {
    icon(
        "Instagram",
        "M12 2.2 C14.7 2.2 15.0 2.2 16.0 2.3 C19.0 2.4 21.6 4.9 21.7 8.0 " +
            "C21.8 9.0 21.8 9.3 21.8 12 C21.8 14.7 21.8 15.0 21.7 16.0 " +
            "C21.6 19.0 19.0 21.6 16.0 21.7 C15.0 21.8 14.7 21.8 12 21.8 " +
            "C9.3 21.8 9.0 21.8 8.0 21.7 C4.9 21.6 2.4 19.0 2.3 16.0 " +
            "C2.2 15.0 2.2 14.7 2.2 12 C2.2 9.3 2.2 9.0 2.3 8.0 " +
            "C2.4 4.9 4.9 2.4 8.0 2.3 C9.0 2.2 9.3 2.2 12 2.2 Z " +
            "M12 4.2 C9.4 4.2 9.1 4.2 8.1 4.3 C6.1 4.4 4.4 6.1 4.3 8.1 " +
            "C4.2 9.1 4.2 9.4 4.2 12 C4.2 14.6 4.2 14.9 4.3 15.9 " +
            "C4.4 17.9 6.1 19.6 8.1 19.7 C9.1 19.8 9.4 19.8 12 19.8 " +
            "C14.6 19.8 14.9 19.8 15.9 19.7 C17.9 19.6 19.6 17.9 19.7 15.9 " +
            "C19.8 14.9 19.8 14.6 19.8 12 C19.8 9.4 19.8 9.1 19.7 8.1 " +
            "C19.6 6.1 17.9 4.4 15.9 4.3 C14.9 4.2 14.6 4.2 12 4.2 Z " +
            "M12 8.4 A3.6 3.6 0 1 1 8.4 12 A3.6 3.6 0 0 1 12 8.4 Z " +
            "M12 10.2 A1.8 1.8 0 1 0 13.8 12 A1.8 1.8 0 0 0 12 10.2 Z " +
            "M16.4 6.6 A1.0 1.0 0 1 1 15.4 7.6 A1.0 1.0 0 0 1 16.4 6.6 Z"
    )
}

val IconUpscale: ImageVector by lazy {
    icon(
        "Upscale",
        "M4 4 H11 V6 H6 V11 H4 V4 Z M13 4 H20 V11 H18 V6 H13 V4 Z " +
            "M4 13 H6 V18 H11 V20 H4 V13 Z M18 13 H20 V20 H13 V18 H18 V13 Z " +
            "M12 8 L16 12 H13.5 V16 H10.5 V12 H8 Z"
    )
}

val IconYoutube: ImageVector by lazy {
    ImageVector.Builder(
        name = "Youtube",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes(
                "M6 5 H18 A3 3 0 0 1 21 8 V16 A3 3 0 0 1 18 19 H6 " +
                    "A3 3 0 0 1 3 16 V8 A3 3 0 0 1 6 5 Z"
            ),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
        addPath(
            pathData = addPathNodes("M10 8.8 L16 12 L10 15.2 Z"),
            fill = SolidColor(Color.White)
        )
    }.build()
}

/** Chat bubble with an X: a message that was deleted or edited. */
val IconWhatsappDeleted: ImageVector by lazy {
    ImageVector.Builder(
        name = "WhatsappDeleted",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes(
                "M12 3 C6.9 3 3 6.6 3 11 C3 13.2 3.9 15.2 5.5 16.7 L5 21 L9.3 19.4 " +
                    "C10.2 19.6 11.1 19.7 12 19.7 C17.1 19.7 21 16.1 21 11.3 " +
                    "C21 6.6 17.1 3 12 3 Z"
            ),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
        addPath(
            pathData = addPathNodes("M9.3 8.3 L14.7 13.7 M14.7 8.3 L9.3 13.7"),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
    }.build()
}

/** Note page with folded corner and a couple of text lines. */
val IconNotes: ImageVector by lazy {
    ImageVector.Builder(
        name = "Notes",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes(
                "M14 3 H6 C4.9 3 4 3.9 4 5 V19 C4 20.1 4.9 21 6 21 H18 " +
                    "C19.1 21 20 20.1 20 19 V9 Z M14 3 V9 H20"
            ),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
        addPath(
            pathData = addPathNodes("M8 13 H16 M8 16.5 H13"),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
    }.build()
}

/** Calculator: body, screen and a grid of keys. */
val IconCalculator: ImageVector by lazy {
    ImageVector.Builder(
        name = "Calculator",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes(
                "M6 3 H18 A1.5 1.5 0 0 1 19.5 4.5 V19.5 A1.5 1.5 0 0 1 18 21 H6 " +
                    "A1.5 1.5 0 0 1 4.5 19.5 V4.5 A1.5 1.5 0 0 1 6 3 Z"
            ),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
        addPath(
            pathData = addPathNodes("M7.5 6.5 H16.5 V9.5 H7.5 Z"),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.6f
        )
        addPath(
            pathData = addPathNodes(
                "M8 13 H8.01 M12 13 H12.01 M16 13 H16.01 " +
                    "M8 16.5 H8.01 M12 16.5 H12.01 M16 16.5 H16.01"
            ),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.4f
        )
    }.build()
}

/** Timer: circle with a top button and a hand. */
val IconTimer: ImageVector by lazy {
    ImageVector.Builder(
        name = "Timer",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = addPathNodes("M12 8 V13 L15 15"),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
        addPath(
            pathData = addPathNodes(
                "M12 21 A8 8 0 1 1 12 5 A8 8 0 0 1 12 21 Z"
            ),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
        addPath(
            pathData = addPathNodes("M9.5 2.5 H14.5"),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f
        )
    }.build()
}

/** Hamburger: three lines, used for the corner menu. */
val IconMenu: ImageVector by lazy {
    outline(
        "Menu",
        "M4 6 H20 M4 12 H20 M4 18 H20",
        stroke = 2.2f
    )
}

/** Plus, for the new-note action. */
val IconPlus: ImageVector by lazy {
    icon(
        "Plus",
        "M12 5 V19 M5 12 H19"
    )
}

/** Microphone, for speech-to-text. */
val IconMic: ImageVector by lazy {
    outline(
        "Mic",
        "M12 3 A3 3 0 0 1 15 6 L15 11 A3 3 0 0 1 9 11 L9 6 A3 3 0 0 1 12 3 Z " +
            "M6 11 A6 6 0 0 0 18 11 M12 17 L12 21 M9 21 L15 21",
        stroke = 1.8f
    )
}
