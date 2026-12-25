package com.toolsking.id

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.toolsking.id.core.prefs.AppSettings
import com.toolsking.id.feature.notes.NoteStore
import com.toolsking.id.feature.wa.WaStore

class ToolsKingApp : Application() {

    lateinit var settings: AppSettings
        private set

    override fun onCreate() {
        super.onCreate()
        settings = AppSettings(this)
        // PDFBox needs its resources unpacked once before any font/encoding work.
        PDFBoxResourceLoader.init(this)
        // Loads previously captured WhatsApp notifications from disk.
        WaStore.init(this)
        // Loads saved notes from disk.
        NoteStore.init(this)
    }
}
