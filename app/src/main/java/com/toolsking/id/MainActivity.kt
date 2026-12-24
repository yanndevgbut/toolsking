package com.toolsking.id

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.toolsking.id.ui.i18n.LocalLang
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.i18n.StringsEn
import com.toolsking.id.ui.i18n.StringsId
import com.toolsking.id.ui.i18n.Lang
import com.toolsking.id.ui.nav.AppRoot
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.ToolsKingTheme
import com.toolsking.id.core.update.UpdateChecker
import com.toolsking.id.core.update.UpdateState
import com.toolsking.id.ui.update.UpdateDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as ToolsKingApp).settings
        UpdateChecker.installedVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) { "1.0" }

        var showUpdate by mutableStateOf(false)
        var updateVersion by mutableStateOf("")
        var updateNotes by mutableStateOf("")

        // Check GitHub Releases once per launch; show the popup for all users
        // when a newer tag is published.
        scope.launch {
            val result = UpdateChecker.check()
            if (result is UpdateState.Available) {
                updateVersion = result.version
                updateNotes = result.notes
                showUpdate = true
            }
        }

        setContent {
            ToolsKingTheme {
                val lang = settings.lang
                CompositionLocalProvider(
                    LocalLang provides lang,
                    LocalStrings provides if (lang == Lang.EN) StringsEn else StringsId
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
                        AppRoot(settings = settings)
                        if (showUpdate) {
                            UpdateDialog(
                                version = updateVersion,
                                notes = updateNotes,
                                onDismiss = { showUpdate = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
