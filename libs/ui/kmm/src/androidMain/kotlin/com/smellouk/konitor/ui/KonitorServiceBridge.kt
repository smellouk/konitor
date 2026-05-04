package com.smellouk.konitor.ui

import kotlinx.coroutines.flow.StateFlow

internal object KonitorServiceBridge {
    @Volatile var state: StateFlow<KonitorUiState>? = null
    @Volatile var settings: StateFlow<KonitorUiSettings>? = null
}
