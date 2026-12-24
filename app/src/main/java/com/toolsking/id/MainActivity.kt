package com.toolsking.id

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.toolsking.id.core.update.UpdateChecker
import com.toolsking.id.ui.donate.DonateDialog
import com.toolsking.id.ui.i18n.Lang
import com.toolsking.id.ui.i18n.LocalLang
import com.toolsking.id.ui.i18n.LocalStrings
import com.toolsking.id.ui.i18n.StringsEn
import com.toolsking.id.ui.i18n.StringsId
import com.toolsking.id.ui.nav.AppRoot
import com.toolsking.id.ui.theme.Ink
import com.toolsking.id.ui.theme.ToolsKingTheme
import com.toolsking.id.ui.update.UpdateController
import com.toolsking.id.ui.update.UpdateDialog

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as ToolsKingApp).settings
        UpdateChecker.installedVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) { "1.0" }

        // Check GitHub Releases once per launch; show the popup for all users
        // when a newer tag is published.
        UpdateController.checkOnLaunch()

        setContent {
            ToolsKingTheme {
                val lang = settings.lang
                // Donation prompt: shown on every launch unless the user
                // ticked "don't show again" in the popup.
                var showDonate by remember { mutableStateOf(!settings.donationDismissed) }

                CompositionLocalProvider(
                    LocalLang provides lang,
                    LocalStrings provides if (lang == Lang.EN) StringsEn else StringsId
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppRoot(settings = settings)
                            if (UpdateController.visible) {
                                UpdateDialog(
                                    version = UpdateController.version,
                                    notes = UpdateController.notes,
                                    onDismiss = { UpdateController.dismiss() }
                                )
                            }
                            if (showDonate) {
                                DonateDialog(
                                    onClose = { dontShowAgain ->
                                        if (dontShowAgain) settings.applyDonationDismissed(true)
                                        showDonate = false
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
