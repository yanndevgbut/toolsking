package com.toolsking.id.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/** Side of the square pick target. Compact on purpose: the file list and controls are the page. */
private val ZoneSide = 196.dp

/**
 * Compact square pick target for a tool's input, drawn as a liquid-glass slab:
 * frosted translucent body, gradient rim that catches light, a top specular edge
 * and a soft sheen in the upper-left corner. One shape for both tools.
 */
@Composable
fun DropZone(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loaded: Boolean = false,
    /** When set, the pick target shows this image instead of the empty glass slab. */
    preview: ImageBitmap? = null,
    /** Fit whole page inside the square (documents) instead of cropping (photos). */
    previewFit: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(24.dp)
    val rim = Brush.linearGradient(
        colors = listOf(
            Color(0x70FFFFFF),
            Color(0x1AFFFFFF),
            if (loaded) Gold.copy(alpha = 0.42f) else Color(0x18FFFFFF),
            Color(0x0AFFFFFF)
        )
    )

    Box(
        modifier = modifier
            .width(ZoneSide)
            .aspectRatio(1f)
            .clip(shape)
            .background(InkSoft.copy(alpha = 0.62f))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0x24FFFFFF),
                        Color(0x0CFFFFFF),
                        Color(0x0A000000)
                    )
                )
            )
            .border(1.dp, rim, shape)
            .clickableNoIndication(onClick)
    ) {
        if (preview != null) {
            Image(
                bitmap = preview,
                contentDescription = null,
                contentScale = if (previewFit) ContentScale.Fit else ContentScale.Crop,
                // Documents leave the bottom strip to the caption so page text never sits under it.
                modifier = if (previewFit) {
                    Modifier.matchParentSize().padding(bottom = 74.dp)
                } else {
                    Modifier.matchParentSize()
                }
            )
            // Scrim keeps the title and swap pill readable over bright photos and white pages.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        if (previewFit) {
                            Brush.verticalGradient(
                                0.5f to Color(0x00000000),
                                0.66f to Color(0xE608090B),
                                1f to Color(0xFF08090B)
                            )
                        } else {
                            Brush.verticalGradient(
                                0.28f to Color(0x00000000),
                                0.52f to Color(0x8C000000),
                                0.72f to Color(0xCC000000),
                                1f to Color(0xF2000000)
                            )
                        }
                    )
            )
        } else {
            // Sheen: one soft light pool, upper-left like a reflection on curved glass.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x2EFFFFFF), Color(0x00FFFFFF)),
                            center = Offset(48f, 0f),
                            radius = 260f
                        )
                    )
            )
        }
        // Specular edge: bright hairline that fades out toward the corners.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.72f)
                .padding(top = 1.dp)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0x00FFFFFF),
                            Color(0x99FFFFFF),
                            Color(0x00FFFFFF)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

            if (preview == null) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Gold.copy(alpha = 0.22f),
                                    Gold.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(
                                listOf(Color(0x66FFFFFF), Gold.copy(alpha = 0.30f))
                            ),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Gold, modifier = Modifier.size(22.dp))
                }

                Spacer(Modifier.height(12.dp))
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (preview != null) Color(0xCCFFFFFF) else TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 168.dp)
            )

            if (trailing != null) {
                Spacer(Modifier.height(10.dp))
                trailing()
            }

            Spacer(Modifier.weight(1f))
        }
    }
}

/** Tiny hairline pill used inside a drop zone to signal the file can be swapped. */
@Composable
fun SwapHint(label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x26FFFFFF))
            .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            com.toolsking.id.ui.icons.IconChevron,
            contentDescription = null,
            tint = TextPrimary,
            modifier = Modifier.size(11.dp)
        )
    }
}

/** Divider-coloured box used as the empty slot inside a square zone. */
@Composable
fun ZoneEdge() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(HairlineStrong)
    )
}
