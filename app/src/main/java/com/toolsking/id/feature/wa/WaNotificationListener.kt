package com.toolsking.id.feature.wa

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.toolsking.id.core.prefs.AppSettings

/**
 * Captures WhatsApp notifications and records deleted / edited messages.
 *
 * WhatsApp replaces the notification text with "This message was deleted" or
 * "You edited this message" (ID: "Pesan ini telah dihapus" / "Anda mengedit pesan ini").
 * When that arrives we look up the last normal text for the same chat in [WaStore]
 * and keep it as the recovered original.
 */
class WaNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        val pkg = n.packageName ?: return
        // Only WhatsApp (messenger + Business). Everything else is ignored.
        if (pkg != WA_PKG && pkg != WA_BUSINESS_PKG) return
        // Master switch in the WA Terhapus screen: off means ignore everything.
        if (!AppSettings.isWaEnabled(this)) return
        val extras = n.notification?.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return

        val chat = if (title.isNotEmpty()) title else "WhatsApp"
        val lower = text.lowercase()

        val isDeleted = DELETED_PATTERNS.any { lower.contains(it) }
        val isEdited = !isDeleted && EDITED_PATTERNS.any { lower.contains(it) }

        when {
            isDeleted -> {
                val original = WaStore.lastTextFor(chat, excludeText = text)
                WaStore.add(chat = chat, text = text, kind = "deleted", original = original)
            }
            isEdited -> {
                // Notification text IS the new text; recover the previous one.
                val original = WaStore.lastTextFor(chat, excludeText = text)
                WaStore.add(chat = chat, text = text, kind = "edited", original = original)
            }
            else -> {
                // Normal message: remember it so a later delete/edit can be recovered.
                WaStore.add(chat = chat, text = text, kind = "normal", original = null)
            }
        }
    }

    private companion object {
        const val WA_PKG = "com.whatsapp"
        const val WA_BUSINESS_PKG = "com.whatsapp.w4b"
        val DELETED_PATTERNS = listOf(
            "this message was deleted",
            "pesan ini telah dihapus",
            "pesan ini telah di hapus",
            "message was deleted",
            "pesan dihapus"
        )
        val EDITED_PATTERNS = listOf(
            "you edited this message",
            "this message was edited",
            "anda mengedit pesan ini",
            "pesan ini telah diedit",
            "pesan ini diedit"
        )
    }
}

object WaAccess {

    fun isEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return flat.split(':').any { it.contains(context.packageName, ignoreCase = true) }
    }
}
