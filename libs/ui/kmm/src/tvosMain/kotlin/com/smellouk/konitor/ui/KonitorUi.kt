package com.smellouk.konitor.ui

import com.smellouk.konitor.ui.tv.OverlaySession

private const val MIN_RECORDING_SAMPLES = 100

/**
 * tvOS overlay, built with UIKit because Compose Multiplatform has no tvOS version.
 *
 * The chip only displays metrics and never takes focus from the app. Hold Play/Pause on the remote,
 * or call [openPanel], to open the panel; the Back button closes it.
 *
 * Call every function on the main thread.
 */
actual object KonitorUi {
    private var config = KonitorUiConfig()
    private var repository: KonitorUiRepository? = null
    private var session: OverlaySession? = null

    actual fun configure(block: KonitorUiConfig.() -> Unit) {
        config = KonitorUiConfig().apply(block)
    }

    actual fun attach() {
        if (!config.isEnabled || session != null) return
        val repo = KonitorUiRepository(
            maxRecordingSamples = config.maxRecordingSamples.coerceAtLeast(MIN_RECORDING_SAMPLES)
        )
        repository = repo
        session = OverlaySession(repo, config.position).also { it.start() }
    }

    actual fun detach() {
        session?.stop()
        session = null
        repository?.clear()
        repository = null
    }

    /** Same as [attach], for callers that show and hide the overlay. */
    fun show() = attach()

    actual fun hide() = detach()

    /** Opens the panel from code, for example from a debug menu. Does nothing while detached. */
    fun openPanel() {
        session?.openPanel()
    }
}
