package com.toolsking.id.ui.nav

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Search is a root-level overlay, not a route. Screens only need to ask for it,
 * so the same pill works on Home and Settings without either owning the dialog.
 */
val LocalOpenSearch = staticCompositionLocalOf<() -> Unit> { {} }
