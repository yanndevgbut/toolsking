package com.toolsking.id.feature.wa

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One captured WhatsApp notification line. */
data class WaMessage(
    val id: Long,
    val chat: String,
    /** Text shown in the notification (for edited: the new text). */
    val text: String,
    /** Recovered original: previous text for edited, or the last normal text for deleted. */
    val original: String?,
    /** "deleted", "edited" or "normal". */
    val kind: String,
    val time: Long
)

/**
 * In-memory + on-disk store for captured WhatsApp notifications.
 * The listener writes from a binder thread, the screen observes the flow.
 */
object WaStore {

    private const val MAX_ITEMS = 300
    private const val FILE_NAME = "wa_messages.json"

    private val _messages = MutableStateFlow<List<WaMessage>>(emptyList())
    val messages: StateFlow<List<WaMessage>> = _messages.asStateFlow()

    private var file: File? = null
    private var nextId = 1L

    fun init(context: Context) {
        val f = File(context.applicationContext.filesDir, FILE_NAME)
        file = f
        val loaded = runCatching { read(f) }.getOrDefault(emptyList())
        nextId = (loaded.maxOfOrNull { it.id } ?: 0L) + 1L
        _messages.value = loaded
    }

    /**
     * Records a notification line. Returns true when it was stored (not a duplicate).
     * Duplicate = same chat, same text, same kind as the newest entry.
     */
    @Synchronized
    fun add(chat: String, text: String, kind: String, original: String?): Boolean {
        val cleanChat = chat.trim().ifBlank { "WhatsApp" }
        val cleanText = text.trim()
        if (cleanText.isBlank()) return false
        val current = _messages.value
        val last = current.firstOrNull()
        if (last != null && last.chat == cleanChat && last.text == cleanText && last.kind == kind) {
            return false
        }
        val item = WaMessage(
            id = nextId++,
            chat = cleanChat,
            text = cleanText,
            original = original?.trim()?.ifBlank { null },
            kind = kind,
            time = System.currentTimeMillis()
        )
        val next = (listOf(item) + current).take(MAX_ITEMS)
        _messages.value = next
        persist(next)
        return true
    }

    /** Last non-marker text in this chat, used to recover deleted/edited content. */
    @Synchronized
    fun lastTextFor(chat: String, excludeText: String? = null): String? {
        val cleanChat = chat.trim().ifBlank { "WhatsApp" }
        return _messages.value.firstOrNull {
            it.chat == cleanChat &&
                it.kind != "deleted" &&
                (excludeText == null || it.text != excludeText)
        }?.text
    }

    @Synchronized
    fun clear() {
        _messages.value = emptyList()
        persist(emptyList())
    }

    private fun persist(list: List<WaMessage>) {
        val f = file ?: return
        runCatching {
            val arr = JSONArray()
            list.forEach { m ->
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("chat", m.chat)
                        .put("text", m.text)
                        .put("original", m.original ?: JSONObject.NULL)
                        .put("kind", m.kind)
                        .put("time", m.time)
                )
            }
            f.writeText(arr.toString())
        }
    }

    private fun read(f: File): List<WaMessage> {
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        val out = ArrayList<WaMessage>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                WaMessage(
                    id = o.optLong("id"),
                    chat = o.optString("chat"),
                    text = o.optString("text"),
                    original = if (o.isNull("original")) null else o.optString("original"),
                    kind = o.optString("kind"),
                    time = o.optLong("time")
                )
            )
        }
        return out
    }
}
