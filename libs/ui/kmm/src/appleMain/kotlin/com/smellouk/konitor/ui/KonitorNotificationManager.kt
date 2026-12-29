package com.smellouk.konitor.ui

import kotlinx.coroutines.flow.StateFlow

/**
 * Persistent notification manager for KonitorUI (Phase 27). Implemented in iosMain with
 * UNUserNotificationCenter; a no-op in tvosMain (D-23), where notification content is
 * unavailable.
 */
internal expect class KonitorNotificationManager() {
    fun start(state: StateFlow<KonitorUiState>, settings: StateFlow<KonitorUiSettings>)
    fun clear()
}
