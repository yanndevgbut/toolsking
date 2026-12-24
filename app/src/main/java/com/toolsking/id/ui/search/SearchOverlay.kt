package com.toolsking.id.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.toolsking.id.ui.components.Divider
import com.toolsking.id.ui.components.IconTile
import com.toolsking.id.ui.components.clickableNoIndication
import com.toolsking.id.ui.home.ToolSpec
import com.toolsking.id.ui.home.filterTools
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.icons.IconChevron
import com.toolsking.id.ui.icons.IconClose
import com.toolsking.id.ui.icons.IconSearch
import com.toolsking.id.ui.theme.Gold
import com.toolsking.id.ui.theme.Hairline
import com.toolsking.id.ui.theme.HairlineStrong
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft
import com.toolsking.id.ui.theme.TextMuted
import com.toolsking.id.ui.theme.TextPrimary

/**
 * Floating search popup drawn above every route. Not a route of its own, so the screen
 * underneath keeps its state and closing it simply drops the overlay.
 */
@Composable
fun SearchOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    onOpenTool: (String) -> Unit
) {
    val s = LocalStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, s) { filterTools(s, query) }

    // Reopening always starts clean; dismissing by tapping outside must not keep old text.
    LaunchedEffect(visible) { if (!visible) query = "" }

    BackHandler(enabled = visible) { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (visible) Modifier.clickableNoIndication(onDismiss) else Modifier
            )
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { -it / 10 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 10 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(InkSoft)
                        .border(1.dp, HairlineStrong, RoundedCornerShape(22.dp))
                        .clickableNoIndication {}
                ) {
                    SearchInput(
                        query = query,
                        hint = s.searchHint,
                        onQueryChange = { query = it },
                        onClose = {
                            query = ""
                            onDismiss()
                        }
                    )

                    if (query.isNotBlank()) {
                        Divider()
                        if (results.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 26.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.searchEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 480.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                results.forEachIndexed { index, tool ->
                                    if (index > 0) Divider()
                                    SearchRow(
                                        spec = tool,
                                        onClick = {
                                            query = ""
                                            onOpenTool(tool.id)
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
}

@Composable
private fun SearchInput(
    query: String,
    hint: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            IconSearch,
            contentDescription = null,
            tint = if (query.isEmpty()) TextMuted else Gold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
            cursorBrush = SolidColor(Gold),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
        ) { inner ->
            if (query.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted
                )
            }
            inner()
        }
        Icon(
            IconClose,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier
                .size(18.dp)
                .clickableNoIndication {
                    keyboard?.hide()
                    onClose()
                }
        )
    }
}

@Composable
private fun SearchRow(
    spec: ToolSpec,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoIndication(onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(spec.icon, size = 40)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = spec.title(s),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = spec.subtitle(s),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            IconChevron,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(15.dp)
        )
    }
}
