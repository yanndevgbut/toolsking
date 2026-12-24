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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as ToolsKingApp).settings

        setContent {
            ToolsKingTheme {
                val lang = settings.lang
                CompositionLocalProvider(
                    LocalLang provides lang,
                    LocalStrings provides if (lang == Lang.EN) StringsEn else StringsId
                ) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
                        AppRoot(settings = settings)
                    }
                }
            }
        }
    }
}
