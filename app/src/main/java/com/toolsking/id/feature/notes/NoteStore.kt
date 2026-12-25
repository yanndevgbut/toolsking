package com.toolsking.id.feature.notes

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Font choice for a note. Stored as a stable string key. */
enum class NoteFont(val key: String) {
    DEFAULT("default"), SERIF("serif"), MONO("mono"), CURSIVE("cursive");

    companion object {
        fun from(key: String) = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Background theme for a note. Dark is the default. */
enum class NoteBg(val key: String) {
    DARK("dark"), LIGHT("light"), SEPIA("sepia"), OCEAN("ocean");

    companion object {
        fun from(key: String) = entries.firstOrNull { it.key == key } ?: DARK
    }
}

data class Note(
    val id: Long,
    val title: String,
    val body: String,
    val font: NoteFont = NoteFont.DEFAULT,
    val bg: NoteBg = NoteBg.DARK,
    val time: Long
)

/**
 * In-memory + on-disk store for notes. Full CRUD: create via [upsert] with a new
 * title, read via [notes], update via [upsert] with an existing id, delete via [remove].
 */
object NoteStore {

    private const val MAX_ITEMS = 500
    private const val FILE_NAME = "notes.json"

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private var file: File? = null
    private var nextId = 1L

    fun init(context: Context) {
        val f = File(context.applicationContext.filesDir, FILE_NAME)
        file = f
        val loaded = runCatching { read(f) }.getOrDefault(emptyList())
        nextId = (loaded.maxOfOrNull { it.id } ?: 0L) + 1L
        _notes.value = loaded
    }

    /** Creates a new note or updates an existing one (id != null). */
    @Synchronized
    fun upsert(id: Long?, title: String, body: String, font: NoteFont, bg: NoteBg): Long {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val current = _notes.value
        return if (id == null) {
            val note = Note(
                id = nextId++,
                title = cleanTitle,
                body = cleanBody,
                font = font,
                bg = bg,
                time = System.currentTimeMillis()
            )
            _notes.value = (listOf(note) + current).take(MAX_ITEMS)
            persist(_notes.value)
            note.id
        } else {
            val updated = current.map {
                if (it.id == id) it.copy(
                    title = cleanTitle,
                    body = cleanBody,
                    font = font,
                    bg = bg,
                    time = System.currentTimeMillis()
                ) else it
            }
            _notes.value = updated
            persist(updated)
            id
        }
    }

    @Synchronized
    fun remove(id: Long) {
        _notes.value = _notes.value.filter { it.id != id }
        persist(_notes.value)
    }

    private fun persist(list: List<Note>) {
        val f = file ?: return
        runCatching {
            val arr = JSONArray()
            list.forEach { n ->
                arr.put(
                    JSONObject()
                        .put("id", n.id)
                        .put("title", n.title)
                        .put("body", n.body)
                        .put("font", n.font.key)
                        .put("bg", n.bg.key)
                        .put("time", n.time)
                )
            }
            f.writeText(arr.toString())
        }
    }

    private fun read(f: File): List<Note> {
        if (!f.exists()) return emptyList()
        val arr = JSONArray(f.readText())
        val out = ArrayList<Note>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                Note(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    font = NoteFont.from(o.optString("font")),
                    bg = NoteBg.from(o.optString("bg")),
                    time = o.optLong("time")
                )
            )
        }
        return out
    }
}
