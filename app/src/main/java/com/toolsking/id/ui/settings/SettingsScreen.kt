package com.toolsking.id.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.toolsking.id.core.prefs.AppSettings
import com.toolsking.id.ui.components.BottomGlassPill
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.DropdownField
import com.toolsking.id.ui.components.GroupSurface
import com.toolsking.id.ui.components.PillTab
import com.toolsking.id.ui.components.SectionLabel
import com.toolsking.id.ui.components.SettingRow
import com.toolsking.id.ui.components.VSpace
import com.toolsking.id.ui.i18n.Lang
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.home.ToolCatalog
import com.toolsking.id.ui.icons.IconHome
import com.toolsking.id.ui.icons.IconSearch
import com.toolsking.id.ui.icons.IconSettings
import com.toolsking.id.ui.nav.LocalOpenSearch
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val openSearch = LocalOpenSearch.current
    val tabs = listOf(
        PillTab(s.tabHome, IconHome),
        PillTab(s.searchHint, IconSearch, action = true),
        PillTab(s.tabSettings, IconSettings)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 104.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = s.settingsTitle,
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )

                Spacer(Modifier.height(32.dp))

                SectionLabel(s.general)
                GroupSurface {
                    SettingRow(label = s.language) {
                        DropdownField(
                            value = settings.lang,
                            options = Lang.entries,
                            label = { it.native },
                            onSelect = { settings.applyLang(it) }
                        )
                    }
                    Divider()
                    SettingRow(label = s.totalTools) {
                        Text(
                            text = ToolCatalog.size.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))

                SectionLabel(s.about)
                GroupSurface {
                    SettingRow(label = s.version) {
                        Text(
                            text = "1.0.0",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                    Divider()
                    SettingRow(label = s.appId) {
                        Text(
                            text = "com.toolsking.id",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }

                VSpace(32)
            }
        }

        BottomGlassPill(
            tabs = tabs,
            selectedIndex = 2,
            onSelect = { index ->
                when (index) {
                    0 -> onBack()
                    1 -> openSearch()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        )
    }
}
