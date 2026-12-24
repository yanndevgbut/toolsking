package com.toolsking.id.core.prefs

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.toolsking.id.ui.i18n.Lang

/**
 * Tiny observable settings store. Single preference for now: UI language.
 * Kept in SharedPreferences so it survives process death without extra deps.
 */
class AppSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var lang by mutableStateOf(readLang())
        private set

    /** Master switch for the WA Terhapus notification listener. */
    var waEnabled by mutableStateOf(readWaEnabled())
        private set

    /** True when the user checked "don't show again" on the donation popup. */
    var donationDismissed by mutableStateOf(readDonationDismissed())
        private set

    fun applyLang(value: Lang) {
        lang = value
        prefs.edit().putString(KEY_LANG, value.name).apply()
    }

    fun applyWaEnabled(value: Boolean) {
        waEnabled = value
        prefs.edit().putBoolean(KEY_WA_ENABLED, value).apply()
    }

    fun applyDonationDismissed(value: Boolean) {
        donationDismissed = value
        prefs.edit().putBoolean(KEY_DONATION_DISMISSED, value).apply()
    }

    private fun readLang(): Lang {
        val raw = prefs.getString(KEY_LANG, null)
        return Lang.entries.firstOrNull { it.name == raw } ?: Lang.ID
    }

    private fun readWaEnabled(): Boolean = prefs.getBoolean(KEY_WA_ENABLED, false)

    private fun readDonationDismissed(): Boolean = prefs.getBoolean(KEY_DONATION_DISMISSED, false)

    companion object {
        const val KEY_LANG = "lang"
        const val KEY_WA_ENABLED = "wa_enabled"
        const val KEY_DONATION_DISMISSED = "donation_dismissed"
        const val PREFS_NAME = "toolsking.settings"

        /** Read by the notification listener service, which has no AppSettings handle. */
        fun isWaEnabled(context: Context): Boolean = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_WA_ENABLED, false)
    }
}
