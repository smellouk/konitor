package com.smellouk.konitor.ui

import kotlinx.coroutines.flow.StateFlow

/** No-op (D-23): tvOS cannot display notification title, subtitle or body. */
internal actual class KonitorNotificationManager actual constructor() {
    actual fun start(
        state: StateFlow<KonitorUiState>,
        settings: StateFlow<KonitorUiSettings>
    ) = Unit

    actual fun clear() = Unit
}
