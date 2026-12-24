package com.toolsking.id.ui.update

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.toolsking.id.core.update.UpdateChecker
import com.toolsking.id.core.update.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Shared update UI state. MainActivity triggers the launch check; Settings
 * can trigger a manual check at any time (for users who tapped "Later").
 */
object UpdateController {

    var visible by mutableStateOf(false)
        private set
    var version by mutableStateOf("")
        private set
    var notes by mutableStateOf("")
        private set

    /** Result of a manual check from Settings, for the status line there. */
    var manualStatus by mutableStateOf<UpdateState>(UpdateState.Idle)
        private set

    private val scope = CoroutineScope(Dispatchers.Main)

    fun checkOnLaunch() {
        scope.launch {
            val result = UpdateChecker.check()
            if (result is UpdateState.Available) {
                version = result.version
                notes = result.notes
                visible = true
            }
        }
    }

    fun checkManually() {
        scope.launch {
            manualStatus = UpdateState.Checking
            val result = UpdateChecker.check()
            manualStatus = result
            if (result is UpdateState.Available) {
                version = result.version
                notes = result.notes
                visible = true
            }
        }
    }

    fun dismiss() {
        visible = false
    }

    fun resetManualStatus() {
        manualStatus = UpdateState.Idle
    }
}
