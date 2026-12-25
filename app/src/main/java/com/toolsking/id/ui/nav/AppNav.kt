package com.toolsking.id.ui.nav

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.activity.compose.BackHandler
import com.toolsking.id.core.prefs.AppSettings
import com.toolsking.id.feature.imageconvert.ImageConvertScreen
import com.toolsking.id.feature.calculator.CalculatorScreen
import com.toolsking.id.feature.notes.NotesScreen
import com.toolsking.id.feature.timer.TimerScreen
import com.toolsking.id.feature.speech.SpeechScreen
import com.toolsking.id.feature.instagram.InstagramScreen
import com.toolsking.id.feature.pdfsplit.PdfSplitScreen
import com.toolsking.id.feature.tiktok.TikTokScreen
import com.toolsking.id.feature.upscale.UpscaleScreen
import com.toolsking.id.feature.wa.WaScreen
import com.toolsking.id.feature.youtube.YouTubeScreen
import com.toolsking.id.ui.home.HomeScreen
import com.toolsking.id.ui.search.SearchOverlay
import com.toolsking.id.ui.settings.SettingsScreen
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.InkSoft

sealed interface Route {
    data object Home : Route
    data object Settings : Route
    data class Tool(val id: String) : Route
}

@Composable
fun AppRoot(settings: AppSettings) {
    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    val current = stack.last()
    var searchOpen by remember { mutableStateOf(false) }

    fun push(route: Route) {
        if (stack.last() != route) stack.add(route)
    }

    fun pop() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun goTab(route: Route) {
        // Tabs replace the stack rather than piling up: back from a tab goes to Home.
        searchOpen = false
        stack.clear()
        stack.add(Route.Home)
        if (route != Route.Home) stack.add(route)
    }

    BackHandler(enabled = stack.size > 1 && !searchOpen) { pop() }

    CompositionLocalProvider(LocalOpenSearch provides { searchOpen = true }) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .background(
                    Brush.radialGradient(
                        colors = listOf(InkSoft, Ink),
                        radius = 1400f
                    )
                )
        ) {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val dir = if (targetState == Route.Home) -1 else 1
                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 12 * dir })
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "route"
            ) { route ->
                when (route) {
                    is Route.Home -> HomeScreen(
                        onOpenTool = { id -> push(Route.Tool(id)) },
                        onOpenSettings = { goTab(Route.Settings) }
                    )

                    is Route.Settings -> SettingsScreen(
                        settings = settings,
                        onBack = { goTab(Route.Home) }
                    )

                    is Route.Tool -> when (route.id) {
                        "pdf_split" -> PdfSplitScreen(onBack = { pop() })
                        "image_convert" -> ImageConvertScreen(onBack = { pop() })
                        "tiktok" -> TikTokScreen(onBack = { pop() })
                        "instagram" -> InstagramScreen(onBack = { pop() })
                        "upscale" -> UpscaleScreen(onBack = { pop() })
                        "youtube" -> YouTubeScreen(onBack = { pop() })
                        "wa_deleted" -> WaScreen(
                            settings = settings,
                            onBack = { pop() }
                        )
                        "notes" -> NotesScreen(onBack = { pop() })
                        "calculator" -> CalculatorScreen(onBack = { pop() })
                        "timer" -> TimerScreen(onBack = { pop() })
                        "speech" -> SpeechScreen(onBack = { pop() })
                        else -> PdfSplitScreen(onBack = { pop() })
                    }
                }
            }

            SearchOverlay(
                visible = searchOpen,
                onDismiss = { searchOpen = false },
                onOpenTool = { id ->
                    searchOpen = false
                    push(Route.Tool(id))
                }
            )
        }
    }
}
