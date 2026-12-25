package com.toolsking.id.ui.home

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.BottomGlassPill
import com.toolsking.id.ui.components.IconTile
import com.toolsking.id.ui.components.PillTab
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconHome
import com.toolsking.id.ui.icons.IconMenu
import com.toolsking.id.ui.icons.IconSearch
import com.toolsking.id.ui.icons.IconSettings
import com.toolsking.id.ui.menu.CornerMenu
import com.toolsking.id.ui.nav.LocalOpenSearch
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

@Composable
fun HomeScreen(
    onOpenTool: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = LocalStrings.current
    val openSearch = LocalOpenSearch.current
    var menuOpen by remember { mutableStateOf(false) }

    val tabs = listOf(
        PillTab(s.tabHome, IconHome),
        PillTab(s.searchHint, IconSearch, action = true),
        PillTab(s.tabSettings, IconSettings)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 92.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 24.dp, bottom = 24.dp)
                .align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                }
                Spacer(Modifier.width(12.dp))
                // Hamburger: donate + developer contact.
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(InkSoft)
                        .border(1.dp, HairlineStrong, RoundedCornerShape(12.dp))
                        .clickableNoIndication { menuOpen = !menuOpen },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        IconMenu,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            HomeBanner(onOpenTool = onOpenTool)
            Spacer(Modifier.height(26.dp))

            ToolGrid(
                title = s.toolsLabel,
                tools = remember(s) { filterTools(s, "") },
                emptyText = s.searchEmpty,
                onOpenTool = onOpenTool
            )

            Spacer(Modifier.height(20.dp))

            FootMark(s.homeFoot)
        }

        BottomGlassPill(
            tabs = tabs,
            selectedIndex = 0,
            onSelect = { index ->
                when (index) {
                    1 -> openSearch()
                    2 -> onOpenSettings()
                    else -> Unit
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        )

        CornerMenu(
            expanded = menuOpen,
            onDismiss = { menuOpen = false }
        )
    }
}

@Composable
private fun ToolGrid(
    title: String,
    tools: List<ToolSpec>,
    emptyText: String,
    onOpenTool: (String) -> Unit
) {
    Column {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
        )

        if (tools.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(InkSoft)
                    .border(1.dp, Hairline, RoundedCornerShape(16.dp))
                    .padding(vertical = 26.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
            return@Column
        }

        tools.chunked(2).forEachIndexed { rowIndex, rowTools ->
            if (rowIndex > 0) Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowTools.forEach { tool ->
                    ToolCard(
                        spec = tool,
                        onClick = { if (tool.available) onOpenTool(tool.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowTools.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Corner label that separates on-device tools from the ones that use the network. */
@Composable
private fun KindBadge(online: Boolean) {
    val s = LocalStrings.current
    val tint = if (online) Gold else TextMuted
    val fill = if (online) Gold.copy(alpha = 0.14f) else Color(0x14FFFFFF)
    val edge = if (online) Gold.copy(alpha = 0.34f) else HairlineStrong
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(fill)
            .border(1.dp, edge, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = (if (online) s.onlineBadge else s.offlineBadge).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
private fun ToolCard(
    spec: ToolSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    Column(
        modifier = modifier
            .height(156.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(InkSoft)
            .border(1.dp, Hairline, RoundedCornerShape(16.dp))
            .clickableNoIndication(onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            IconTile(spec.icon)
            Spacer(Modifier.weight(1f))
            KindBadge(online = spec.online)
        }

        Spacer(Modifier.weight(1f))

        Text(
            text = spec.title(s),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = spec.subtitle(s),
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
