package com.toolsking.id.ui.home

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconBolt
import com.toolsking.id.ui.icons.IconDocument
import com.toolsking.id.ui.icons.IconInstagram
import com.toolsking.id.ui.icons.IconPhoto
import com.toolsking.id.ui.icons.IconShield
import com.toolsking.id.ui.icons.IconTikTok
import com.toolsking.id.ui.icons.IconUpscale
import com.toolsking.id.ui.icons.IconWhatsappDeleted
import com.toolsking.id.ui.icons.IconYoutube
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.Success
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary
import kotlinx.coroutines.delay

private const val AUTO_ADVANCE_MS = 3_500L

private data class Slide(
    val tag: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
    val toolId: String? = null
)

/**
 * Auto-advancing banner. One message per slide, 3.5s apart, and the timer only
 * moves on when the user is not dragging, so a manual swipe is never yanked away.
 */
@Composable
fun HomeBanner(onOpenTool: (String) -> Unit, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val slides = listOf(
        Slide(s.bannerTagOffline, s.bannerOfflineTitle, s.bannerOfflineBody, IconShield, Success),
        Slide(s.bannerTagPdf, s.bannerSplitTitle, s.bannerSplitBody, IconDocument, Gold, "pdf_split"),
        Slide(s.bannerTagImage, s.bannerImageTitle, s.bannerImageBody, IconPhoto, Gold, "image_convert"),
        Slide(s.bannerTagTiktok, s.bannerTiktokTitle, s.bannerTiktokBody, IconTikTok, Gold, "tiktok"),
        Slide(s.bannerTagIg, s.bannerIgTitle, s.bannerIgBody, IconInstagram, Gold, "instagram"),
        Slide(s.bannerTagHd, s.bannerHdTitle, s.bannerHdBody, IconUpscale, Success, "upscale"),
        Slide(s.bannerTagYt, s.bannerYtTitle, s.bannerYtBody, IconYoutube, Gold, "youtube"),
        Slide(s.bannerTagWa, s.bannerWaTitle, s.bannerWaBody, IconWhatsappDeleted, Success, "wa_deleted")
    )

    val pager = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(pager, slides.size) {
        while (true) {
            delay(AUTO_ADVANCE_MS)
            if (!pager.isScrollInProgress) {
                pager.animateScrollToPage((pager.currentPage + 1) % slides.size)
            }
        }
    }

    Column(modifier = modifier) {
        HorizontalPager(
            state = pager,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
        ) { page ->
            BannerCard(
                slide = slides[page],
                onClick = { slides[page].toolId?.let(onOpenTool) }
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            slides.indices.forEach { index ->
                val active = pager.currentPage == index
                val width by animateDpAsState(
                    targetValue = if (active) 18.dp else 6.dp,
                    animationSpec = tween(240),
                    label = "dotWidth"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(width)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) Gold else TextMuted.copy(alpha = 0.35f))
                )
            }
        }
    }
}

@Composable
private fun BannerCard(slide: Slide, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        slide.accent.copy(alpha = 0.16f),
                        Color(0xFF101216),
                        Ink
                    )
                )
            )
            .border(1.dp, Hairline, RoundedCornerShape(18.dp))
            .clickableNoIndication(onClick)
    ) {
        // Oversized ghost glyph bleeding out of the bottom-right corner.
        Icon(
            slide.icon,
            contentDescription = null,
            tint = slide.accent.copy(alpha = 0.10f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 6.dp, bottom = 6.dp)
                .size(112.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(slide.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(slide.icon, null, tint = slide.accent, modifier = Modifier.size(13.dp))
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = slide.tag.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = slide.accent
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = slide.title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = slide.body,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.82f)
            )
        }
    }
}

/** Small corner mark used by the home footer line. */
@Composable
fun FootMark(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(IconBolt, null, tint = TextMuted, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}
