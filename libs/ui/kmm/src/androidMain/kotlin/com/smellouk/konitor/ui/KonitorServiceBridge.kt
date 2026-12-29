package com.smellouk.konitor.ui

import kotlinx.coroutines.flow.StateFlow

/**
 * Hands the active overlay's flows to [KonitorMonitorService] without going through Intents.
 * Null whenever the overlay is detached.
 */
internal object KonitorServiceBridge {
    @Volatile var state: StateFlow<KonitorUiState>? = null
    @Volatile var settings: StateFlow<KonitorUiSettings>? = null
}
